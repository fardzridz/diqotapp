//! Paket konten Majmuk per kategori (Model B): manifest pusat, pembaruan gabung per-ID,
//! dan penghapusan eksplisit lewat `removedIds`.
//!
//! Prinsip pembaruan (Model B):
//! - bacaan baru (id belum ada) ditambahkan;
//! - bacaan dengan id sama diganti isinya dengan versi baru (id tetap → data pengguna aman);
//! - bacaan lama yang tidak ada di paket baru TETAP dipertahankan, kecuali id-nya tercantum
//!   di `removedIds` manifest untuk paket tersebut.

use crate::{invalid, parse_package, validate_package, SUPPORTED_SCHEMA_VERSION};
use diqot_domain::{
    CoreError, SholawatBait, SholawatJenis, SholawatKind, SholawatPackage, SholawatReading,
    SholawatSection, VerificationStatus,
};
use serde::{Deserialize, Serialize};
use std::collections::{HashMap, HashSet};

/// Format manifest Majmuk yang didukung.
pub const SUPPORTED_MANIFEST_FORMAT: u32 = 1;
const MANIFEST_MODULE: &str = "majmuk";
const MAX_MANIFEST_CHARS: usize = 65_536;
const MAX_MANIFEST_PACKS: usize = 16;
const MAX_PACK_BYTES: u64 = 8 * 1024 * 1024;
const MAX_URL_CHARS: usize = 2048;
const MAX_TITLE_CHARS: usize = 80;
const MAX_VERSION_CHARS: usize = 32;
const MAX_DATE_CHARS: usize = 32;
const MAX_REMOVED_IDS: usize = 256;

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct ManifestFile {
    format: u32,
    module: String,
    updated_at: String,
    packs: Vec<PackFile>,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct PackFile {
    id: String,
    title: String,
    kind: String,
    version: String,
    released_at: String,
    min_app_version: String,
    pack_url: String,
    sha256: String,
    size_bytes: u64,
    #[serde(default)]
    removed_ids: Vec<String>,
}

/// Satu paket konten Majmuk di manifest.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct MajmukPackManifest {
    pub id: String,
    pub title: String,
    pub kind: SholawatKind,
    pub version: String,
    pub released_at: String,
    pub min_app_version: String,
    pub pack_url: String,
    pub sha256: String,
    pub size_bytes: u64,
    pub removed_ids: Vec<String>,
}

/// Manifest pusat paket konten Majmuk (satu URL statis).
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct MajmukManifest {
    pub format: u32,
    pub updated_at: String,
    pub packs: Vec<MajmukPackManifest>,
}

fn require_text(raw: &str, label: &str, max_chars: usize) -> Result<String, CoreError> {
    let trimmed = raw.trim();
    if trimmed.is_empty() {
        return Err(invalid(format!("{label} wajib diisi")));
    }
    if trimmed.chars().count() > max_chars {
        return Err(invalid(format!("{label} maksimal {max_chars} karakter")));
    }
    if trimmed.chars().any(char::is_control) {
        return Err(invalid(format!("{label} mengandung karakter tidak valid")));
    }
    Ok(trimmed.to_string())
}

fn is_valid_slug(raw: &str) -> bool {
    !raw.is_empty()
        && raw.len() <= 64
        && raw
            .bytes()
            .all(|byte| byte.is_ascii_lowercase() || byte.is_ascii_digit() || byte == b'-')
        && !raw.starts_with('-')
        && !raw.ends_with('-')
}

fn validate_https_url(raw: &str, label: &str) -> Result<String, CoreError> {
    let trimmed = raw.trim();
    let host = trimmed
        .strip_prefix("https://")
        .and_then(|rest| rest.split('/').next())
        .unwrap_or("");
    if trimmed.len() > MAX_URL_CHARS
        || host.is_empty()
        || host.contains(char::is_whitespace)
        || trimmed.chars().any(char::is_control)
    {
        return Err(invalid(format!(
            "{label} harus berupa URL https:// yang valid"
        )));
    }
    Ok(trimmed.to_string())
}

/// Parse dan validasi manifest pusat paket konten Majmuk (format 1).
pub fn parse_manifest(json: &str) -> Result<MajmukManifest, CoreError> {
    if json.len() > MAX_MANIFEST_CHARS {
        return Err(invalid("manifest Majmuk terlalu besar"));
    }
    let file: ManifestFile = serde_json::from_str(json)
        .map_err(|err| invalid(format!("gagal membaca JSON manifest Majmuk: {err}")))?;
    if file.format != SUPPORTED_MANIFEST_FORMAT {
        return Err(invalid(format!(
            "format manifest Majmuk {} tidak didukung; versi yang didukung: {}",
            file.format, SUPPORTED_MANIFEST_FORMAT
        )));
    }
    if file.module.trim() != MANIFEST_MODULE {
        return Err(invalid("module manifest harus 'majmuk'"));
    }
    let updated_at = require_text(&file.updated_at, "updatedAt", MAX_DATE_CHARS)?;
    if file.packs.is_empty() {
        return Err(invalid("manifest Majmuk tidak memuat paket"));
    }
    if file.packs.len() > MAX_MANIFEST_PACKS {
        return Err(invalid(format!(
            "manifest Majmuk maksimal {MAX_MANIFEST_PACKS} paket"
        )));
    }

    let mut seen_ids: HashSet<String> = HashSet::new();
    let mut seen_kinds: HashSet<&'static str> = HashSet::new();
    let mut packs = Vec::with_capacity(file.packs.len());
    for pack in file.packs {
        let id = pack.id.trim().to_string();
        if !is_valid_slug(&id) {
            return Err(invalid(format!(
                "id paket '{}' tidak valid (huruf kecil, angka, tanda hubung)",
                pack.id
            )));
        }
        if !seen_ids.insert(id.clone()) {
            return Err(invalid(format!("id paket '{id}' duplikat")));
        }
        let title = require_text(&pack.title, &format!("packs[{id}].title"), MAX_TITLE_CHARS)?;
        let kind = SholawatKind::from_key(pack.kind.trim()).ok_or_else(|| {
            invalid(format!(
                "packs[{id}].kind '{}' tidak dikenal (pakai sholawat/kitab_maulid/mahallul_qiyam/rotib/yasin_tahlil)",
                pack.kind.trim()
            ))
        })?;
        if !seen_kinds.insert(kind.key()) {
            return Err(invalid(format!(
                "kind '{}' muncul lebih dari satu paket",
                kind.key()
            )));
        }
        let version = require_text(
            &pack.version,
            &format!("packs[{id}].version"),
            MAX_VERSION_CHARS,
        )?;
        let released_at = require_text(
            &pack.released_at,
            &format!("packs[{id}].releasedAt"),
            MAX_DATE_CHARS,
        )?;
        let min_app_version = require_text(
            &pack.min_app_version,
            &format!("packs[{id}].minAppVersion"),
            MAX_VERSION_CHARS,
        )?;
        let pack_url = validate_https_url(&pack.pack_url, &format!("packs[{id}].packUrl"))?;

        let sha256 = pack.sha256.trim().to_ascii_lowercase();
        if sha256.len() != 64 || !sha256.bytes().all(|byte| byte.is_ascii_hexdigit()) {
            return Err(invalid(format!(
                "packs[{id}].sha256 harus berupa 64 karakter heksadesimal"
            )));
        }
        if pack.size_bytes == 0 || pack.size_bytes > MAX_PACK_BYTES {
            return Err(invalid(format!(
                "packs[{id}].sizeBytes harus di antara 1 dan {MAX_PACK_BYTES} byte"
            )));
        }
        if pack.removed_ids.len() > MAX_REMOVED_IDS {
            return Err(invalid(format!(
                "packs[{id}].removedIds maksimal {MAX_REMOVED_IDS} id"
            )));
        }
        let mut removed_ids = Vec::with_capacity(pack.removed_ids.len());
        let mut seen_removed: HashSet<String> = HashSet::new();
        for raw in pack.removed_ids {
            let clean = raw.trim().to_string();
            if !is_valid_reading_id(&clean) {
                return Err(invalid(format!(
                    "packs[{id}].removedIds memuat id tidak valid: '{raw}'"
                )));
            }
            if seen_removed.insert(clean.clone()) {
                removed_ids.push(clean);
            }
        }

        packs.push(MajmukPackManifest {
            id,
            title,
            kind,
            version,
            released_at,
            min_app_version,
            pack_url,
            sha256,
            size_bytes: pack.size_bytes,
            removed_ids,
        });
    }

    Ok(MajmukManifest {
        format: file.format,
        updated_at,
        packs,
    })
}

fn is_valid_reading_id(id: &str) -> bool {
    !id.is_empty()
        && id.len() <= 80
        && id
            .bytes()
            .all(|byte| byte.is_ascii_lowercase() || byte.is_ascii_digit() || byte == b'-')
        && !id.starts_with('-')
        && !id.ends_with('-')
}

// ---------------------------------------------------------------------------
// Serialisasi paket hasil gabungan (skema v2, camelCase)
// ---------------------------------------------------------------------------

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct PackageOut<'a> {
    schema_version: u32,
    package_id: &'a str,
    package_version: &'a str,
    title: &'a str,
    locale: &'a str,
    updated_at: &'a str,
    notes: &'a str,
    readings: Vec<ReadingOut<'a>>,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct ReadingOut<'a> {
    id: &'a str,
    title: &'a str,
    arabic_title: &'a str,
    kind: &'static str,
    #[serde(skip_serializing_if = "Option::is_none")]
    jenis: Option<&'static str>,
    summary: &'a str,
    author: &'a str,
    source: &'a str,
    attribution: &'a str,
    license: &'a str,
    verification: &'static str,
    #[serde(skip_serializing_if = "Vec::is_empty")]
    tags: Vec<&'a str>,
    sections: Vec<SectionOut<'a>>,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct SectionOut<'a> {
    title: &'a str,
    bait: Vec<BaitOut<'a>>,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct BaitOut<'a> {
    number: u32,
    shadr: &'a str,
    #[serde(skip_serializing_if = "is_empty_str")]
    ajuz: &'a str,
    #[serde(skip_serializing_if = "is_empty_str")]
    latin: &'a str,
    #[serde(skip_serializing_if = "is_empty_str")]
    translation: &'a str,
}

fn is_empty_str(value: &str) -> bool {
    value.is_empty()
}

fn kind_key(kind: SholawatKind) -> &'static str {
    kind.key()
}

fn jenis_key(jenis: SholawatJenis) -> &'static str {
    jenis.key()
}

fn verification_key(verification: VerificationStatus) -> &'static str {
    verification.key()
}

fn reading_out(reading: &SholawatReading) -> ReadingOut<'_> {
    ReadingOut {
        id: &reading.id,
        title: &reading.title,
        arabic_title: &reading.arabic_title,
        kind: kind_key(reading.kind),
        jenis: reading.jenis.map(jenis_key),
        summary: &reading.summary,
        author: &reading.author,
        source: &reading.source,
        attribution: &reading.attribution,
        license: &reading.license,
        verification: verification_key(reading.verification),
        tags: reading.tags.iter().map(String::as_str).collect(),
        sections: reading
            .sections
            .iter()
            .map(|section: &SholawatSection| SectionOut {
                title: &section.title,
                bait: section
                    .bait
                    .iter()
                    .map(|bait: &SholawatBait| BaitOut {
                        number: bait.number,
                        shadr: &bait.shadr,
                        ajuz: &bait.ajuz,
                        latin: &bait.latin,
                        translation: &bait.translation,
                    })
                    .collect(),
            })
            .collect(),
    }
}

/// Serialisasi paket tervalidasi ke JSON skema v3 (camelCase).
pub fn package_to_json(package: &SholawatPackage) -> Result<String, CoreError> {
    let out = PackageOut {
        schema_version: SUPPORTED_SCHEMA_VERSION,
        package_id: &package.package_id,
        package_version: &package.package_version,
        title: &package.title,
        locale: &package.locale,
        updated_at: &package.updated_at,
        notes: &package.notes,
        readings: package.readings.iter().map(reading_out).collect(),
    };
    serde_json::to_string(&out).map_err(|err| invalid(format!("gagal menulis JSON paket: {err}")))
}

fn validate_kind(package: &SholawatPackage, kind: SholawatKind) -> Result<(), CoreError> {
    if package.readings.iter().any(|reading| reading.kind != kind) {
        return Err(invalid(format!(
            "paket '{}' berisi bacaan yang bukan bagian dari paket {}",
            package.package_id,
            kind.key()
        )));
    }
    Ok(())
}

/// Gabungkan paket lama dengan paket baru memakai aturan Model B:
/// - id baru → ditambahkan;
/// - id sama → isi diganti versi baru (posisi lama dipertahankan);
/// - id lama yang tidak ada di paket baru → dipertahankan, kecuali ada di `removed_ids`.
///
/// Metadata paket (packageId, packageVersion, title, locale, updatedAt, notes) diambil dari
/// paket baru; hasil gabungan selalu ditulis ulang dengan skema v3. Paket lama yang rusak/bukan untuk `kind` yang sama diabaikan
/// sehingga pembaruan tetap bisa memasang paket baru dengan bersih.
pub fn merge_package_json(
    old_package_json: Option<&str>,
    new_package_json: &str,
    kind: SholawatKind,
    removed_ids: &[String],
) -> Result<String, CoreError> {
    let new_pack = parse_package(new_package_json)?;
    validate_kind(&new_pack, kind)?;

    let old_pack = old_package_json
        .and_then(|json| parse_package(json).ok())
        .filter(|package| validate_kind(package, kind).is_ok());

    let mut merged: Vec<SholawatReading> = Vec::new();
    let mut index_by_id: HashMap<String, usize> = HashMap::new();
    if let Some(old) = old_pack {
        // packageId lama boleh berbeda (mis. aset bawaan "buku-sholawat-id" → paket manifest
        // "sholawat-lengkap"); yang penting paket lama valid dan kind-nya sama.
        for reading in old.readings {
            index_by_id.insert(reading.id.clone(), merged.len());
            merged.push(reading);
        }
    }
    for reading in new_pack.readings {
        if let Some(&index) = index_by_id.get(&reading.id) {
            merged[index] = reading;
        } else {
            index_by_id.insert(reading.id.clone(), merged.len());
            merged.push(reading);
        }
    }

    let removed: HashSet<&str> = removed_ids
        .iter()
        .map(|id| id.trim())
        .filter(|id| !id.is_empty())
        .collect();
    if !removed.is_empty() {
        merged.retain(|reading| !removed.contains(reading.id.as_str()));
    }

    let package = SholawatPackage {
        schema_version: new_pack.schema_version,
        package_id: new_pack.package_id,
        package_version: new_pack.package_version,
        title: new_pack.title,
        locale: new_pack.locale,
        updated_at: new_pack.updated_at,
        notes: new_pack.notes,
        readings: merged,
    };
    validate_package(&package)?;
    package_to_json(&package)
}

#[cfg(test)]
mod tests {
    use super::*;

    fn reading_json(id: &str, kind: &str, title: &str) -> String {
        let jenis = if kind == "sholawat" {
            r#","jenis":"arab""#
        } else {
            ""
        };
        format!(
            r#"{{
              "id":"{id}",
              "title":"{title}",
              "arabicTitle":"عنوان",
              "kind":"{kind}"{jenis},
              "summary":"Ringkasan {id}",
              "author":"Penulis",
              "source":"Sumber",
              "attribution":"Atribusi",
              "license":"CC0",
              "verification":"draft",
              "tags":["uji"],
              "sections":[{{"title":"Bagian 1","bait":[{{"number":1,"shadr":"نص","latin":"teks","translation":"arti"}}]}}]
            }}"#
        )
    }

    fn pack_json(package_id: &str, version: &str, kind: &str, readings: &[(&str, &str)]) -> String {
        let items = readings
            .iter()
            .map(|(id, title)| reading_json(id, kind, title))
            .collect::<Vec<_>>()
            .join(",");
        format!(
            r#"{{
              "schemaVersion":3,
              "packageId":"{package_id}",
              "packageVersion":"{version}",
              "title":"Paket Uji",
              "locale":"id-ID",
              "updatedAt":"2026-12-23",
              "notes":"catatan {version}",
              "readings":[{items}]
            }}"#
        )
    }

    #[test]
    fn merge_adds_only_new_reading_and_keeps_existing_ones() {
        let old = pack_json(
            "kitab-maulid",
            "1.0.0",
            "kitab_maulid",
            &[("maulid-a", "Maulid A"), ("maulid-b", "Maulid B")],
        );
        // Paket baru hanya membawa satu bacaan tambahan (tidak lengkap).
        let new = pack_json(
            "kitab-maulid",
            "1.1.0",
            "kitab_maulid",
            &[("maulid-c", "Maulid C")],
        );
        let merged =
            merge_package_json(Some(&old), &new, SholawatKind::KitabMaulid, &[]).expect("merge");
        let pack = parse_package(&merged).expect("hasil merge valid");
        assert_eq!(pack.package_version, "1.1.0");
        assert_eq!(pack.title, "Paket Uji");
        let ids: Vec<&str> = pack.readings.iter().map(|r| r.id.as_str()).collect();
        assert_eq!(ids, vec!["maulid-a", "maulid-b", "maulid-c"]);
        // id lama tidak berubah.
        assert_eq!(pack.readings[0].title, "Maulid A");
        assert_eq!(pack.notes, "catatan 1.1.0");
    }

    #[test]
    fn merge_updates_same_id_in_place_and_preserves_order() {
        let old = pack_json(
            "rotib",
            "1.0.0",
            "rotib",
            &[("rotib-a", "Rotib Lama"), ("rotib-b", "Rotib B")],
        );
        let new = pack_json("rotib", "1.0.1", "rotib", &[("rotib-a", "Rotib Baru")]);
        let merged = merge_package_json(Some(&old), &new, SholawatKind::Rotib, &[]).expect("merge");
        let pack = parse_package(&merged).expect("valid");
        let ids: Vec<&str> = pack.readings.iter().map(|r| r.id.as_str()).collect();
        assert_eq!(ids, vec!["rotib-a", "rotib-b"]);
        assert_eq!(pack.readings[0].title, "Rotib Baru");
        assert_eq!(pack.readings[1].title, "Rotib B");
    }

    #[test]
    fn shipped_pack_cleans_all_removed_readings() {
        let new_json = include_str!(concat!(
            env!("CARGO_MANIFEST_DIR"),
            "/../../../content/majmuk/sholawat-lengkap.json"
        ));
        let removed_raw = include_str!(concat!(
            env!("CARGO_MANIFEST_DIR"),
            "/../../../content/majmuk/sholawat-lengkap.removed.json"
        ));
        let removed_ids: Vec<String> =
            serde_json::from_str(removed_raw).expect("removed.json harus array id");
        assert_eq!(removed_ids.len(), 80);

        // Simulasikan perangkat yang masih membawa 22 id uji v0.2.1 + 50 qosidah v0.3.0
        // + 8 bacaan contoh v0.4.0 yang semuanya sudah dihapus.
        let old_pairs: Vec<(&str, &str)> = removed_ids
            .iter()
            .map(|id| (id.as_str(), "Bacaan Lama yang Dihapus"))
            .collect();
        let old_json = pack_json("sholawat-lengkap", "0.4.0-draft", "sholawat", &old_pairs);
        let merged = merge_package_json(
            Some(&old_json),
            new_json,
            SholawatKind::Sholawat,
            &removed_ids,
        )
        .expect("merge harus berhasil");
        let pack = parse_package(&merged).expect("paket hasil merge valid");
        let new_pack = parse_package(new_json).expect("paket baru valid");
        assert_eq!(pack.readings.len(), new_pack.readings.len());
        assert_eq!(pack.readings.len(), 274);
        let new_ids: Vec<&str> = new_pack.readings.iter().map(|r| r.id.as_str()).collect();
        let merged_ids: Vec<&str> = pack.readings.iter().map(|r| r.id.as_str()).collect();
        assert_eq!(merged_ids, new_ids);
        for reading in &pack.readings {
            assert!(
                !removed_ids.contains(&reading.id),
                "id lama masih tersisa: {}",
                reading.id
            );
        }
        assert!(pack.readings.iter().all(|r| {
            (r.id.starts_with("tunggal-") || r.id.starts_with("suluk-"))
                && !r.id.starts_with("qosidah-")
        }));
    }

    #[test]
    fn merge_removes_only_ids_listed_in_removed_ids() {
        let old = pack_json(
            "yasin-tahlil",
            "1.0.0",
            "yasin_tahlil",
            &[("yasin", "Yasin"), ("tahlil", "Tahlil"), ("doa", "Doa")],
        );
        let new = pack_json(
            "yasin-tahlil",
            "1.1.0",
            "yasin_tahlil",
            &[("doa-baru", "Doa Baru")],
        );
        let merged = merge_package_json(
            Some(&old),
            &new,
            SholawatKind::YasinTahlil,
            &["tahlil".to_string()],
        )
        .expect("merge");
        let pack = parse_package(&merged).expect("valid");
        let ids: Vec<&str> = pack.readings.iter().map(|r| r.id.as_str()).collect();
        assert_eq!(ids, vec!["yasin", "doa", "doa-baru"]);
    }

    #[test]
    fn merge_without_old_pack_uses_new_pack() {
        let new = pack_json(
            "mahallul-qiyam",
            "1.0.0",
            "mahallul_qiyam",
            &[("mahallul-a", "Mahallul A")],
        );
        let merged =
            merge_package_json(None, &new, SholawatKind::MahallulQiyam, &[]).expect("merge");
        let pack = parse_package(&merged).expect("valid");
        assert_eq!(pack.readings.len(), 1);
        assert!(pack.readings[0].jenis.is_none());
    }

    #[test]
    fn merge_rejects_pack_with_wrong_kind_and_invalid_new_json() {
        let old = pack_json("rotib", "1.0.0", "rotib", &[("rotib-a", "Rotib A")]);
        let wrong = pack_json(
            "rotib",
            "1.1.0",
            "kitab_maulid",
            &[("maulid-x", "Maulid X")],
        );
        assert!(merge_package_json(Some(&old), &wrong, SholawatKind::Rotib, &[]).is_err());
        assert!(merge_package_json(Some(&old), "{ bukan json", SholawatKind::Rotib, &[]).is_err());
        // Paket dengan kind salah tetap diabaikan sebagai paket lama (dianggap tidak ada).
        let good = pack_json("rotib", "1.1.0", "rotib", &[("rotib-b", "Rotib B")]);
        let merged = merge_package_json(Some(&wrong), &good, SholawatKind::Rotib, &[])
            .expect("paket lama salah kind diabaikan");
        let pack = parse_package(&merged).expect("valid");
        let ids: Vec<&str> = pack.readings.iter().map(|r| r.id.as_str()).collect();
        assert_eq!(ids, vec!["rotib-b"]);
    }

    #[test]
    fn merge_fails_when_removed_ids_empties_pack() {
        let old = pack_json("rotib", "1.0.0", "rotib", &[("rotib-a", "Rotib A")]);
        let new = pack_json("rotib", "1.1.0", "rotib", &[("rotib-a", "Rotib A")]);
        assert!(merge_package_json(
            Some(&old),
            &new,
            SholawatKind::Rotib,
            &["rotib-a".to_string()]
        )
        .is_err());
    }

    #[test]
    fn merge_keeps_old_readings_even_when_package_id_changes() {
        let old = pack_json(
            "buku-sholawat-id",
            "0.2.0-draft",
            "sholawat",
            &[("s-a", "Sholawat A")],
        );
        let new = pack_json(
            "sholawat-lengkap",
            "1.0.0",
            "sholawat",
            &[("s-b", "Sholawat B")],
        );
        let merged =
            merge_package_json(Some(&old), &new, SholawatKind::Sholawat, &[]).expect("merge");
        let pack = parse_package(&merged).expect("valid");
        assert_eq!(pack.package_id, "sholawat-lengkap");
        let ids: Vec<&str> = pack.readings.iter().map(|r| r.id.as_str()).collect();
        assert_eq!(ids, vec!["s-a", "s-b"]);
    }

    #[test]
    fn merge_result_round_trips_through_parser() {
        let old = pack_json(
            "sholawat-lengkap",
            "0.2.0-draft",
            "sholawat",
            &[("s-a", "Sholawat A")],
        );
        let new = pack_json(
            "sholawat-lengkap",
            "1.0.0",
            "sholawat",
            &[("s-b", "Sholawat B")],
        );
        let merged =
            merge_package_json(Some(&old), &new, SholawatKind::Sholawat, &[]).expect("merge");
        let pack = parse_package(&merged).expect("parse ulang");
        assert_eq!(pack.package_id, "sholawat-lengkap");
        assert_eq!(pack.readings.len(), 2);
        assert_eq!(pack.readings[0].jenis, Some(SholawatJenis::Arab));
        assert_eq!(pack.readings[0].tags, vec!["uji".to_string()]);
        assert_eq!(pack.readings[0].sections[0].bait[0].latin, "teks");
    }

    fn manifest_json(packs: &str) -> String {
        format!(r#"{{"format":1,"module":"majmuk","updatedAt":"2026-12-23","packs":[{packs}]}}"#)
    }

    fn pack_entry(id: &str, kind: &str, extra: &str) -> String {
        let sha = "a".repeat(64);
        format!(
            r#"{{"id":"{id}","title":"Judul {id}","kind":"{kind}","version":"1.0.0","releasedAt":"2026-12-23","minAppVersion":"0.2.0","packUrl":"https://example.com/majmuk/{id}.json","sha256":"{sha}","sizeBytes":1234{extra}}}"#
        )
    }

    #[test]
    fn parses_valid_majmuk_manifest() {
        let json = manifest_json(&format!(
            "{},{}",
            pack_entry(
                "sholawat-lengkap",
                "sholawat",
                r#","removedIds":["lama-satu","lama-satu","lama-dua"]"#
            ),
            pack_entry("kitab-maulid", "kitab_maulid", "")
        ));
        let manifest = parse_manifest(&json).expect("manifest valid");
        assert_eq!(manifest.format, 1);
        assert_eq!(manifest.updated_at, "2026-12-23");
        assert_eq!(manifest.packs.len(), 2);
        let first = &manifest.packs[0];
        assert_eq!(first.id, "sholawat-lengkap");
        assert_eq!(first.kind, SholawatKind::Sholawat);
        assert_eq!(
            first.removed_ids,
            vec!["lama-satu".to_string(), "lama-dua".to_string()]
        );
        assert_eq!(first.sha256.len(), 64);
        assert!(manifest.packs[1].removed_ids.is_empty());
    }

    #[test]
    fn rejects_invalid_majmuk_manifest() {
        assert!(parse_manifest("{ bukan json").is_err());
        let valid = manifest_json(&pack_entry("rotib", "rotib", ""));
        // format salah
        assert!(parse_manifest(&valid.replace("\"format\":1", "\"format\":2")).is_err());
        // module salah
        assert!(
            parse_manifest(&valid.replace("\"module\":\"majmuk\"", "\"module\":\"musik\""))
                .is_err()
        );
        // packs kosong
        assert!(parse_manifest(&manifest_json("")).is_err());
        // kind tidak dikenal
        assert!(parse_manifest(&manifest_json(&pack_entry("rotib", "entah", ""))).is_err());
        // id duplikat & kind duplikat
        assert!(parse_manifest(&manifest_json(&format!(
            "{},{}",
            pack_entry("rotib", "rotib", ""),
            pack_entry("rotib", "yasin_tahlil", "")
        )))
        .is_err());
        assert!(parse_manifest(&manifest_json(&format!(
            "{},{}",
            pack_entry("rotib-satu", "rotib", ""),
            pack_entry("rotib-dua", "rotib", "")
        )))
        .is_err());
        // URL bukan https
        assert!(
            parse_manifest(&valid.replace("https://example.com", "http://example.com")).is_err()
        );
        // sha256 salah
        assert!(parse_manifest(&valid.replace(&"a".repeat(64), "xyz")).is_err());
        // sizeBytes nol
        assert!(parse_manifest(&valid.replace("\"sizeBytes\":1234", "\"sizeBytes\":0")).is_err());
        // removedIds tidak valid
        assert!(parse_manifest(&manifest_json(&pack_entry(
            "rotib",
            "rotib",
            r#","removedIds":["ID Bukan Slug"]"#
        )))
        .is_err());
    }
}
