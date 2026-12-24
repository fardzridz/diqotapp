//! Host Rust untuk add-on Pengunduh Video (dimuat dinamis lewat `dlopen`).
//!
//! APK hanya membawa host kecil ini; add-on `addon-<abi>.so` diunduh terpisah oleh aplikasi
//! dan dimuat dengan `libloading`. Semua komunikasi memakai JSON string agar ABI stabil:
//! - [`downloader_addon_check`]
//! - [`downloader_probe`]
//! - [`downloader_start`]
//! - [`downloader_progress`]
//! - [`downloader_cancel`]

use std::ffi::{c_char, c_void, CStr, CString};
use std::path::Path;
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::{Arc, Mutex, OnceLock};
use std::thread;

use libloading::Library;
use serde_json::{json, Value};

type VersionFn = unsafe extern "C" fn() -> u32;
type ProbeFn = unsafe extern "C" fn(*const c_char) -> *mut c_char;
type FreeFn = unsafe extern "C" fn(*mut c_char);
type ProgressCallback = Option<unsafe extern "C" fn(u64, u64, *mut c_void) -> i32>;
type DownloadFn = unsafe extern "C" fn(*const c_char, *const c_char, ProgressCallback, *mut c_void) -> *mut c_char;

const EXPECTED_ABI_VERSION: u32 = 1;

struct LoadedAddon {
    path: String,
    _library: Arc<Library>,
    version: VersionFn,
    probe: ProbeFn,
    download: DownloadFn,
    free: FreeFn,
}

// Fungsi add-on adalah kode native murni tanpa state global yang tidak aman lintas thread;
// pemanggilan diserialisasi lewat kunci job/FFI pada level pemanggil.
unsafe impl Send for LoadedAddon {}
unsafe impl Sync for LoadedAddon {}

fn addon_slot() -> &'static Mutex<Option<Arc<LoadedAddon>>> {
    static SLOT: OnceLock<Mutex<Option<Arc<LoadedAddon>>>> = OnceLock::new();
    SLOT.get_or_init(|| Mutex::new(None))
}

fn load_addon(path: &str) -> Result<Arc<LoadedAddon>, String> {
    let trimmed = path.trim();
    if trimmed.is_empty() {
        return Err("Lokasi add-on kosong.".to_string());
    }
    if !Path::new(trimmed).is_file() {
        return Err("Berkas add-on tidak ditemukan.".to_string());
    }
    let mut slot = addon_slot()
        .lock()
        .map_err(|_| "Status add-on rusak.".to_string())?;
    if let Some(existing) = slot.as_ref() {
        if existing.path == trimmed {
            return Ok(existing.clone());
        }
    }
    // Muat library baru sebelum mengganti referensi lama; bila gagal, add-on lama tetap ada.
    let library = unsafe { Library::new(trimmed) }
        .map_err(|e| format!("Add-on tidak bisa dimuat untuk perangkat ini: {e}"))?;
    unsafe {
        let version = *library
            .get::<VersionFn>(b"diqot_addon_version\0")
            .map_err(|e| format!("Simbol versi add-on tidak ditemukan: {e}"))?;
        let probe = *library
            .get::<ProbeFn>(b"diqot_addon_probe\0")
            .map_err(|e| format!("Simbol probe add-on tidak ditemukan: {e}"))?;
        let download = *library
            .get::<DownloadFn>(b"diqot_addon_download\0")
            .map_err(|e| format!("Simbol unduh add-on tidak ditemukan: {e}"))?;
        let free = *library
            .get::<FreeFn>(b"diqot_addon_free\0")
            .map_err(|e| format!("Simbol pembersih add-on tidak ditemukan: {e}"))?;
        let version_number = version();
        if version_number != EXPECTED_ABI_VERSION {
            return Err(format!(
                "Versi add-on tidak didukung (ditemukan {version_number}, butuh {EXPECTED_ABI_VERSION}). Perbarui aplikasi/add-on."
            ));
        }
        let loaded = Arc::new(LoadedAddon {
            path: trimmed.to_string(),
            _library: Arc::new(library),
            version,
            probe,
            download,
            free,
        });
        *slot = Some(loaded.clone());
        Ok(loaded)
    }
}

fn json_ok() -> String {
    json!({ "ok": true }).to_string()
}

fn json_error(message: &str) -> String {
    json!({ "ok": false, "error": message }).to_string()
}

fn take_c_string(addon: &LoadedAddon, ptr: *mut c_char) -> Option<String> {
    if ptr.is_null() {
        return None;
    }
    let text = unsafe { CStr::from_ptr(ptr) }
        .to_string_lossy()
        .into_owned();
    unsafe { (addon.free)(ptr) };
    Some(text)
}

/// Periksa apakah berkas add-on bisa dimuat dan versi ABI-nya cocok.
#[uniffi::export]
pub fn downloader_addon_check(addon_path: String) -> String {
    match load_addon(&addon_path) {
        Ok(addon) => {
            let version = unsafe { (addon.version)() };
            json!({ "ok": true, "version": version }).to_string()
        }
        Err(message) => json_error(&message),
    }
}

/// Probe link lewat add-on (blocking; panggil dari thread IO).
#[uniffi::export]
pub fn downloader_probe(addon_path: String, url: String) -> String {
    let addon = match load_addon(&addon_path) {
        Ok(addon) => addon,
        Err(message) => return json_error(&message),
    };
    let Ok(c_url) = CString::new(url.replace('\0', " ")) else {
        return json_error("Link tidak valid.");
    };
    let ptr = unsafe { (addon.probe)(c_url.as_ptr()) };
    match take_c_string(&addon, ptr) {
        Some(result) => result,
        None => json_error("Add-on tidak mengembalikan jawaban."),
    }
}

#[derive(Clone)]
struct JobState {
    status: &'static str,
    done: u64,
    total: u64,
    result: Option<Value>,
    error: Option<String>,
}

impl Default for JobState {
    fn default() -> Self {
        Self {
            status: "idle",
            done: 0,
            total: 0,
            result: None,
            error: None,
        }
    }
}

fn job_slot() -> &'static Mutex<JobState> {
    static JOB: OnceLock<Mutex<JobState>> = OnceLock::new();
    JOB.get_or_init(|| Mutex::new(JobState::default()))
}

fn cancel_flag() -> &'static AtomicBool {
    static CANCEL: OnceLock<AtomicBool> = OnceLock::new();
    CANCEL.get_or_init(|| AtomicBool::new(false))
}

fn running_flag() -> &'static AtomicBool {
    static RUNNING: OnceLock<AtomicBool> = OnceLock::new();
    RUNNING.get_or_init(|| AtomicBool::new(false))
}

unsafe extern "C" fn host_progress(done: u64, total: u64, _user_data: *mut c_void) -> i32 {
    if let Ok(mut state) = job_slot().lock() {
        if state.status == "running" {
            state.done = done;
            state.total = total;
        }
    }
    if cancel_flag().load(Ordering::Relaxed) {
        1
    } else {
        0
    }
}

/// Mulai unduhan di thread latar; hasil dipantau lewat [`downloader_progress`].
#[uniffi::export]
pub fn downloader_start(addon_path: String, request_json: String, out_dir: String) -> String {
    if running_flag().swap(true, Ordering::SeqCst) {
        return json_error("Masih ada unduhan yang berjalan.");
    }
    let addon = match load_addon(&addon_path) {
        Ok(addon) => addon,
        Err(message) => {
            running_flag().store(false, Ordering::SeqCst);
            return json_error(&message);
        }
    };
    let Ok(c_request) = CString::new(request_json.replace('\0', " ")) else {
        running_flag().store(false, Ordering::SeqCst);
        return json_error("Permintaan unduhan tidak valid.");
    };
    let Ok(c_out_dir) = CString::new(out_dir.replace('\0', " ")) else {
        running_flag().store(false, Ordering::SeqCst);
        return json_error("Folder unduhan tidak valid.");
    };
    cancel_flag().store(false, Ordering::SeqCst);
    if let Ok(mut state) = job_slot().lock() {
        *state = JobState {
            status: "running",
            done: 0,
            total: 0,
            result: None,
            error: None,
        };
    }
    let spawn = thread::Builder::new()
        .name("diqot-video-download".to_string())
        .spawn(move || {
            let ptr = unsafe {
                (addon.download)(
                    c_request.as_ptr(),
                    c_out_dir.as_ptr(),
                    Some(host_progress),
                    std::ptr::null_mut(),
                )
            };
            let response = take_c_string(&addon, ptr);
            let final_state = match response {
                None => ("error", None, Some("Add-on tidak mengembalikan jawaban.".to_string())),
                Some(text) => {
                    let parsed: Value = serde_json::from_str(&text).unwrap_or(Value::Null);
                    let ok = parsed.get("ok").and_then(Value::as_bool).unwrap_or(false);
                    let cancelled = parsed
                        .get("cancelled")
                        .and_then(Value::as_bool)
                        .unwrap_or(false);
                    if ok {
                        ("done", Some(parsed), None)
                    } else if cancelled {
                        ("cancelled", None, None)
                    } else {
                        let message = parsed
                            .get("error")
                            .and_then(Value::as_str)
                            .unwrap_or("Unduhan gagal.")
                            .to_string();
                        ("error", None, Some(message))
                    }
                }
            };
            if let Ok(mut state) = job_slot().lock() {
                state.status = final_state.0;
                state.result = final_state.1;
                state.error = final_state.2;
            }
            running_flag().store(false, Ordering::SeqCst);
        });
    if let Err(e) = spawn {
        running_flag().store(false, Ordering::SeqCst);
        if let Ok(mut state) = job_slot().lock() {
            state.status = "error";
            state.error = Some(format!("Gagal memulai thread unduhan: {e}"));
        }
        return json_error("Gagal memulai unduhan.");
    }
    json_ok()
}

/// Status unduhan terkini dalam JSON.
#[uniffi::export]
pub fn downloader_progress() -> String {
    let state = job_slot()
        .lock()
        .map(|guard| guard.clone())
        .unwrap_or_default();
    json!({
        "state": state.status,
        "done": state.done,
        "total": state.total,
        "result": state.result,
        "error": state.error,
    })
    .to_string()
}

/// Minta unduhan yang sedang berjalan dibatalkan.
#[uniffi::export]
pub fn downloader_cancel() -> String {
    cancel_flag().store(true, Ordering::SeqCst);
    json!({ "ok": true }).to_string()
}
