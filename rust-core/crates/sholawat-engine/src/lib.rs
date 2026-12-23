//! Mesin Buku Sholawat: parsing paket konten berversi, validasi, normalisasi,
//! pencarian Latin/Arab, dan katalog offline.
//!
//! Engine hanya menangani konten read-only. Data pengguna (favorit, bookmark,
//! riwayat, daftar majelis) disimpan oleh lapisan platform.

pub mod majmuk;

pub use majmuk::{
    merge_package_json, package_to_json, parse_manifest as parse_majmuk_manifest, MajmukManifest,
    MajmukPackManifest, SUPPORTED_MANIFEST_FORMAT,
};

use diqot_domain::{
    CoreError, SholawatBait, SholawatCustomReading, SholawatJenis, SholawatKind, SholawatPackage,
    SholawatReading, SholawatSection, VerificationStatus,
};
use serde::Deserialize;

/// Versi skema paket konten yang ditulis engine ini (skema v3: bait eksplisit).
pub const SUPPORTED_SCHEMA_VERSION: u32 = 3;
/// Skema v2 masih dibaca agar paket lama di perangkat tetap bisa dimigrasikan ke v3.
pub const LEGACY_SCHEMA_VERSION: u32 = 2;

// ---------------------------------------------------------------------------
// Skema JSON paket konten (v3): sections[].bait[] eksplisit (shadr / ajuz)
// ---------------------------------------------------------------------------

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase")]
struct SchemaProbe {
    schema_version: u32,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct PackageV3File {
    #[serde(rename = "schemaVersion")]
    _schema_version: u32,
    package_id: String,
    package_version: String,
    title: String,
    locale: String,
    updated_at: String,
    #[serde(default)]
    notes: String,
    readings: Vec<ReadingV3File>,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct ReadingV3File {
    id: String,
    title: String,
    arabic_title: String,
    kind: String,
    #[serde(default)]
    jenis: Option<String>,
    summary: String,
    author: String,
    source: String,
    attribution: String,
    license: String,
    verification: String,
    #[serde(default)]
    tags: Vec<String>,
    sections: Vec<SectionV3File>,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct SectionV3File {
    title: String,
    bait: Vec<BaitV3File>,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct BaitV3File {
    number: u32,
    shadr: String,
    #[serde(default)]
    ajuz: String,
    #[serde(default)]
    latin: String,
    #[serde(default)]
    translation: String,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct PackageV2File {
    #[serde(rename = "schemaVersion")]
    _schema_version: u32,
    package_id: String,
    package_version: String,
    title: String,
    locale: String,
    updated_at: String,
    #[serde(default)]
    notes: String,
    readings: Vec<ReadingV2File>,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct ReadingV2File {
    id: String,
    title: String,
    arabic_title: String,
    kind: String,
    #[serde(default)]
    jenis: Option<String>,
    summary: String,
    author: String,
    source: String,
    attribution: String,
    license: String,
    verification: String,
    #[serde(default)]
    tags: Vec<String>,
    sections: Vec<SectionV2File>,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct SectionV2File {
    title: String,
    passages: Vec<PassageV2File>,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct PassageV2File {
    arabic: String,
    latin: String,
    translation: String,
}

struct SectionRaw {
    title: String,
    bait: Vec<BaitRaw>,
}

struct BaitRaw {
    number: u32,
    shadr: String,
    ajuz: String,
    latin: String,
    translation: String,
}

struct ReadingRaw {
    id: String,
    title: String,
    arabic_title: String,
    kind: String,
    jenis: Option<String>,
    summary: String,
    author: String,
    source: String,
    attribution: String,
    license: String,
    verification: String,
    tags: Vec<String>,
    sections: Vec<SectionRaw>,
}

// ---------------------------------------------------------------------------
// Parsing + validasi
// ---------------------------------------------------------------------------

pub(crate) fn invalid(reason: impl Into<String>) -> CoreError {
    CoreError::InvalidContent(reason.into())
}

/// Parse paket JSON skema v3 (dan v2 lama sebagai kompatibilitas) lalu validasi isinya.
pub fn parse_package(json: &str) -> Result<SholawatPackage, CoreError> {
    let probe: SchemaProbe = serde_json::from_str(json)
        .map_err(|err| invalid(format!("gagal membaca JSON paket: {err}")))?;

    match probe.schema_version {
        SUPPORTED_SCHEMA_VERSION => {
            let file: PackageV3File = serde_json::from_str(json)
                .map_err(|err| invalid(format!("gagal membaca JSON paket: {err}")))?;
            let readings_raw = file
                .readings
                .into_iter()
                .map(reading_v3_to_raw)
                .collect::<Vec<_>>();
            build_package(
                &file.package_id,
                &file.package_version,
                &file.title,
                &file.locale,
                &file.updated_at,
                &file.notes,
                readings_raw,
            )
        }
        LEGACY_SCHEMA_VERSION => {
            let file: PackageV2File = serde_json::from_str(json)
                .map_err(|err| invalid(format!("gagal membaca JSON paket: {err}")))?;
            let readings_raw = file
                .readings
                .into_iter()
                .map(reading_v2_to_raw)
                .collect::<Vec<_>>();
            build_package(
                &file.package_id,
                &file.package_version,
                &file.title,
                &file.locale,
                &file.updated_at,
                &file.notes,
                readings_raw,
            )
        }
        other => Err(invalid(format!(
            "schemaVersion {other} tidak didukung; versi yang didukung: {SUPPORTED_SCHEMA_VERSION} (v{LEGACY_SCHEMA_VERSION} dibaca untuk kompatibilitas)"
        ))),
    }
}

fn build_package(
    package_id: &str,
    package_version: &str,
    title: &str,
    locale: &str,
    updated_at: &str,
    notes: &str,
    readings_raw: Vec<ReadingRaw>,
) -> Result<SholawatPackage, CoreError> {
    let readings = readings_raw
        .into_iter()
        .enumerate()
        .map(|(index, reading)| convert_reading(index, reading))
        .collect::<Result<Vec<_>, _>>()?;

    let package = SholawatPackage {
        schema_version: SUPPORTED_SCHEMA_VERSION,
        package_id: package_id.trim().to_string(),
        package_version: package_version.trim().to_string(),
        title: title.trim().to_string(),
        locale: locale.trim().to_string(),
        updated_at: updated_at.trim().to_string(),
        notes: notes.trim().to_string(),
        readings,
    };
    validate_package(&package)?;
    Ok(package)
}

fn reading_v3_to_raw(file: ReadingV3File) -> ReadingRaw {
    ReadingRaw {
        id: file.id,
        title: file.title,
        arabic_title: file.arabic_title,
        kind: file.kind,
        jenis: file.jenis,
        summary: file.summary,
        author: file.author,
        source: file.source,
        attribution: file.attribution,
        license: file.license,
        verification: file.verification,
        tags: file.tags,
        sections: file
            .sections
            .into_iter()
            .map(|section| SectionRaw {
                title: section.title,
                bait: section
                    .bait
                    .into_iter()
                    .map(|bait| BaitRaw {
                        number: bait.number,
                        shadr: bait.shadr,
                        ajuz: bait.ajuz,
                        latin: bait.latin,
                        translation: bait.translation,
                    })
                    .collect(),
            })
            .collect(),
    }
}

/// Konversi paket v2 lama: tiap passage dipecah menjadi bait (shadr/ajuz) bila memakai
/// pemisah hemistich `۞` (U+06DE), `*`, atau `|`; tanpa pemisah menjadi satu bait prosa.
fn reading_v2_to_raw(file: ReadingV2File) -> ReadingRaw {
    ReadingRaw {
        id: file.id,
        title: file.title,
        arabic_title: file.arabic_title,
        kind: file.kind,
        jenis: file.jenis,
        summary: file.summary,
        author: file.author,
        source: file.source,
        attribution: file.attribution,
        license: file.license,
        verification: file.verification,
        tags: file.tags,
        sections: file
            .sections
            .into_iter()
            .map(|section| {
                let mut bait_out = Vec::new();
                let mut next_number = 1u32;
                for passage in section.passages {
                    let pairs = legacy_split_arabic(&passage.arabic);
                    for (pair_index, (shadr, ajuz)) in pairs.into_iter().enumerate() {
                        let first = pair_index == 0;
                        bait_out.push(BaitRaw {
                            number: next_number,
                            shadr,
                            ajuz,
                            latin: if first {
                                passage.latin.clone()
                            } else {
                                String::new()
                            },
                            translation: if first {
                                passage.translation.clone()
                            } else {
                                String::new()
                            },
                        });
                        next_number += 1;
                    }
                }
                SectionRaw {
                    title: section.title,
                    bait: bait_out,
                }
            })
            .collect(),
    }
}

fn legacy_split_arabic(arabic: &str) -> Vec<(String, String)> {
    let lines = arabic
        .lines()
        .map(str::trim)
        .filter(|line| !line.is_empty())
        .collect::<Vec<_>>();
    if lines.is_empty() {
        return vec![(String::new(), String::new())];
    }
    let has_separator = lines
        .iter()
        .any(|line| line.contains('\u{06DE}') || line.contains('*') || line.contains('|'));
    if !has_separator {
        return vec![(lines.join(" "), String::new())];
    }
    let mut out = Vec::new();
    for line in &lines {
        let parts = line
            .split(['\u{06DE}', '*', '|'])
            .map(str::trim)
            .filter(|part| !part.is_empty())
            .collect::<Vec<_>>();
        match parts.len() {
            0 => {}
            1 => out.push((parts[0].to_string(), String::new())),
            _ => out.push((parts[0].to_string(), parts[1..].join(" "))),
        }
    }
    if out.iter().any(|(_, ajuz)| !ajuz.is_empty()) {
        out
    } else {
        vec![(lines.join(" "), String::new())]
    }
}

fn convert_reading(index: usize, file: ReadingRaw) -> Result<SholawatReading, CoreError> {
    let label = if file.id.trim().is_empty() {
        format!("bacaan ke-{}", index + 1)
    } else {
        format!("bacaan '{}'", file.id.trim())
    };

    let kind = SholawatKind::from_key(file.kind.trim()).ok_or_else(|| {
        invalid(format!(
            "{label}: kind '{}' tidak dikenal (pakai sholawat/kitab_maulid/mahallul_qiyam/rotib/yasin_tahlil)",
            file.kind.trim()
        ))
    })?;
    let jenis = match (kind, file.jenis.as_deref()) {
        (SholawatKind::Sholawat, Some(raw)) => {
            let trimmed = raw.trim();
            if trimmed.is_empty() {
                return Err(invalid(format!(
                    "{label}: field 'jenis' wajib untuk kind sholawat (pakai suluk/arab/lokal)"
                )));
            }
            Some(SholawatJenis::from_key(trimmed).ok_or_else(|| {
                invalid(format!(
                    "{label}: jenis '{trimmed}' tidak dikenal (pakai suluk/arab/lokal)"
                ))
            })?)
        }
        (SholawatKind::Sholawat, None) => {
            return Err(invalid(format!(
                "{label}: field 'jenis' wajib untuk kind sholawat (pakai suluk/arab/lokal)"
            )));
        }
        (_, Some(_)) => {
            return Err(invalid(format!(
                "{label}: field 'jenis' hanya untuk kind sholawat"
            )));
        }
        (_, None) => None,
    };
    let verification = VerificationStatus::from_key(file.verification.trim()).ok_or_else(|| {
        invalid(format!(
            "{label}: status verifikasi '{}' tidak dikenal (pakai draft/reviewed/verified)",
            file.verification.trim()
        ))
    })?;

    let tags = file
        .tags
        .into_iter()
        .map(|tag| tag.trim().to_string())
        .filter(|tag| !tag.is_empty())
        .fold(Vec::new(), |mut acc, tag| {
            if !acc.iter().any(|existing| existing == &tag) {
                acc.push(tag);
            }
            acc
        });

    let sections = file
        .sections
        .into_iter()
        .map(|section| SholawatSection {
            title: section.title.trim().to_string(),
            bait: section
                .bait
                .into_iter()
                .map(|bait| SholawatBait {
                    number: bait.number,
                    shadr: bait.shadr.trim().to_string(),
                    ajuz: bait.ajuz.trim().to_string(),
                    latin: bait.latin.trim().to_string(),
                    translation: bait.translation.trim().to_string(),
                })
                .collect(),
        })
        .collect();

    Ok(SholawatReading {
        id: file.id.trim().to_string(),
        title: file.title.trim().to_string(),
        arabic_title: file.arabic_title.trim().to_string(),
        kind,
        jenis,
        summary: file.summary.trim().to_string(),
        author: file.author.trim().to_string(),
        source: file.source.trim().to_string(),
        attribution: file.attribution.trim().to_string(),
        license: file.license.trim().to_string(),
        verification,
        tags,
        sections,
    })
}

/// Validasi paket yang sudah dibentuk. Dipakai oleh parser dan unit test.
pub fn validate_package(package: &SholawatPackage) -> Result<(), CoreError> {
    for (field, value) in [
        ("packageId", package.package_id.as_str()),
        ("packageVersion", package.package_version.as_str()),
        ("title", package.title.as_str()),
        ("locale", package.locale.as_str()),
        ("updatedAt", package.updated_at.as_str()),
    ] {
        if value.trim().is_empty() {
            return Err(invalid(format!("metadata paket '{field}' kosong")));
        }
    }
    if package.readings.is_empty() {
        return Err(invalid("paket tidak memiliki bacaan"));
    }

    let mut seen_ids: Vec<&str> = Vec::with_capacity(package.readings.len());
    for reading in &package.readings {
        let label = if reading.id.is_empty() {
            "bacaan tanpa id".to_string()
        } else {
            format!("bacaan '{}'", reading.id)
        };
        if !is_valid_id(&reading.id) {
            return Err(invalid(format!(
                "{label}: id harus huruf kecil, angka, dan tanda hubung"
            )));
        }
        if seen_ids.contains(&reading.id.as_str()) {
            return Err(invalid(format!("{label}: id duplikat")));
        }
        seen_ids.push(&reading.id);

        for (field, value) in [
            ("title", reading.title.as_str()),
            ("arabicTitle", reading.arabic_title.as_str()),
            ("summary", reading.summary.as_str()),
            ("author", reading.author.as_str()),
            ("source", reading.source.as_str()),
            ("attribution", reading.attribution.as_str()),
            ("license", reading.license.as_str()),
        ] {
            if value.trim().is_empty() {
                return Err(invalid(format!("{label}: field '{field}' kosong")));
            }
        }
        match (reading.kind, reading.jenis) {
            (SholawatKind::Sholawat, None) => {
                return Err(invalid(format!(
                    "{label}: field 'jenis' wajib untuk kind sholawat (pakai suluk/arab/lokal)"
                )));
            }
            (SholawatKind::Sholawat, Some(_)) => {}
            (_, Some(_)) => {
                return Err(invalid(format!(
                    "{label}: field 'jenis' hanya untuk kind sholawat"
                )));
            }
            (_, None) => {}
        }
        if reading.sections.is_empty() {
            return Err(invalid(format!("{label}: tidak memiliki bagian bacaan")));
        }
        for (section_index, section) in reading.sections.iter().enumerate() {
            let section_label = format!("{label}, bagian ke-{}", section_index + 1);
            if section.title.trim().is_empty() {
                return Err(invalid(format!("{section_label}: judul bagian kosong")));
            }
            if section.bait.is_empty() {
                return Err(invalid(format!(
                    "{section_label}: tidak memiliki bait/potongan bacaan"
                )));
            }
            let mut previous_number = 0u32;
            for (bait_index, bait) in section.bait.iter().enumerate() {
                let bait_label = format!(
                    "{section_label}, bait ke-{} (nomor {})",
                    bait_index + 1,
                    bait.number
                );
                if bait.number == 0 {
                    return Err(invalid(format!(
                        "{bait_label}: nomor bait harus mulai dari 1"
                    )));
                }
                if bait.number <= previous_number {
                    return Err(invalid(format!(
                        "{bait_label}: nomor bait harus urut menaik tanpa duplikat"
                    )));
                }
                previous_number = bait.number;
                if bait.shadr.trim().is_empty() {
                    return Err(invalid(format!("{bait_label}: field 'shadr' kosong")));
                }
            }
        }
    }
    Ok(())
}

fn is_valid_id(id: &str) -> bool {
    !id.is_empty()
        && !id.starts_with('-')
        && !id.ends_with('-')
        && !id.contains("--")
        && id
            .chars()
            .all(|ch| ch.is_ascii_lowercase() || ch.is_ascii_digit() || ch == '-')
}

// ---------------------------------------------------------------------------
// Normalisasi + pencarian
// ---------------------------------------------------------------------------

/// Normalisasi teks Latin untuk pencarian: huruf kecil, tanpa tanda baca,
/// spasi dirapikan, dan diakritik Latin umum dilipat.
pub fn normalize_latin(input: &str) -> String {
    let mut out = String::with_capacity(input.len());
    let mut pending_space = false;
    for raw in input.chars() {
        let lower = raw.to_ascii_lowercase();
        let mapped: Option<char> = match lower {
            'a'..='z' | '0'..='9' => Some(lower),
            'à' | 'á' | 'â' | 'ã' | 'ä' | 'å' | 'ā' | 'ă' | 'ą' => Some('a'),
            'é' | 'è' | 'ê' | 'ë' | 'ē' => Some('e'),
            'í' | 'ì' | 'î' | 'ï' | 'ī' | 'į' => Some('i'),
            'ó' | 'ò' | 'ô' | 'õ' | 'ö' | 'ō' => Some('o'),
            'ú' | 'ù' | 'û' | 'ü' | 'ū' => Some('u'),
            'ñ' => Some('n'),
            'ç' => Some('c'),
            'ḥ' => Some('h'),
            'ṣ' => Some('s'),
            'ḍ' => Some('d'),
            'ṭ' => Some('t'),
            'ẓ' | 'ž' => Some('z'),
            _ => None,
        };
        match mapped {
            Some(ch) => {
                if pending_space && !out.is_empty() {
                    out.push(' ');
                }
                pending_space = false;
                out.push(ch);
            }
            None => pending_space = true,
        }
    }
    out
}

/// True bila teks mengandung huruf Arab.
pub fn contains_arabic(input: &str) -> bool {
    input.chars().any(|ch| {
        matches!(
            ch as u32,
            0x0600..=0x06FF | 0x0750..=0x077F | 0x08A0..=0x08FF | 0xFB50..=0xFDFF | 0xFE70..=0xFEFF
        )
    })
}

/// Normalisasi teks Arab untuk pencarian: buang harakat/tatweel, samakan
/// bentuk alef/ya/ta marbutah, dan rapikan spasi. Teks asli tidak diubah.
pub fn normalize_arabic(input: &str) -> String {
    let mut out = String::with_capacity(input.len());
    let mut pending_space = false;
    for ch in input.chars() {
        let code = ch as u32;
        let is_diacritic = matches!(
            code,
            0x0610..=0x061A | 0x064B..=0x065F | 0x0670 | 0x06D6..=0x06ED
        );
        if is_diacritic || ch == '\u{0640}' {
            continue;
        }
        let mapped: Option<char> = match ch {
            'أ' | 'إ' | 'آ' | 'ٱ' | 'ا' => Some('ا'),
            'ى' | 'ي' | 'ئ' => Some('ي'),
            'ة' | 'ه' => Some('ه'),
            'ؤ' | 'و' => Some('و'),
            '٠'..='٩' => {
                Some(char::from_u32('0' as u32 + (ch as u32 - '٠' as u32)).unwrap_or(ch))
            }
            c if c.is_alphanumeric() => Some(c),
            _ => None,
        };
        match mapped {
            Some(ch) => {
                if pending_space && !out.is_empty() {
                    out.push(' ');
                }
                pending_space = false;
                out.push(ch);
            }
            None => pending_space = true,
        }
    }
    out
}

// ---------------------------------------------------------------------------
// Bacaan kustom buatan pengguna: validasi + normalisasi + pencarian
// ---------------------------------------------------------------------------

/// Batas panjang judul bacaan kustom (jumlah karakter Unicode, setelah trim).
pub const MAX_CUSTOM_TITLE_CHARS: usize = 80;
/// Batas panjang teks utama, transliterasi Latin, dan terjemahan bacaan kustom.
pub const MAX_CUSTOM_TEXT_CHARS: usize = 4000;

fn truncate_chars(value: &str, max_chars: usize) -> String {
    value.chars().take(max_chars).collect()
}

/// Validasi dan normalisasi isian bacaan kustom buatan pengguna.
///
/// Aturan sama dengan yang sebelumnya tersebar di UI/DataStore Kotlin, kini menjadi
/// sumber tunggal di Rust: trim spasi, batasi panjang karakter, wajib judul & teks utama,
/// serta kosongkan transliterasi Latin untuk bacaan non-Arab (`suluk`/`lokal`).
pub fn normalize_custom_reading(
    title: &str,
    jenis: SholawatJenis,
    primary_text: &str,
    latin: &str,
    translation: &str,
) -> Result<SholawatCustomReading, CoreError> {
    let title = truncate_chars(title.trim(), MAX_CUSTOM_TITLE_CHARS);
    if title.is_empty() {
        return Err(invalid("Judul sholawat wajib diisi."));
    }

    let primary_text = truncate_chars(primary_text.trim(), MAX_CUSTOM_TEXT_CHARS);
    if primary_text.is_empty() {
        return Err(invalid(match jenis {
            SholawatJenis::Arab => "Teks Arab wajib diisi.",
            SholawatJenis::Suluk | SholawatJenis::Lokal => "Teks / Lirik wajib diisi.",
        }));
    }

    let latin = if jenis == SholawatJenis::Arab {
        truncate_chars(latin.trim(), MAX_CUSTOM_TEXT_CHARS)
    } else {
        String::new()
    };
    let translation = truncate_chars(translation.trim(), MAX_CUSTOM_TEXT_CHARS);

    Ok(SholawatCustomReading {
        title,
        jenis,
        primary_text,
        latin,
        translation,
    })
}

/// Sinonim istilah yang lazim dipakai pengguna Nusantara. Semua bentuk sudah
/// dalam bentuk normalisasi Latin.
const QUERY_SYNONYMS: &[&[&str]] = &[
    &["sholawat", "shalawat", "salawat", "solawat", "selawat"],
    &["rasul", "rosul", "rasulullah", "rasulallah"],
    &["nabi", "naby"],
    &["tibbil", "thibbil", "tibb", "thib"],
    &["syifa", "shifa", "syifaa"],
    &["nariyah", "naariyah", "nariyyah"],
    &["tafrijiyah", "tafrijiah", "tafrijiyyah"],
    &["munjiyat", "munjiyah", "munjiyaat"],
    &["fatih", "faatih"],
    &["bushiri", "busiri"],
    &["simtudduror", "simtuddurur", "simtud"],
    &["maulid", "mawlid", "maulud"],
    &["qasidah", "kasidah", "qasida", "kasida"],
    &["majelis", "majlis"],
    &["hadrah", "hadroh", "hadoroh"],
    &["burdah", "burda"],
];

fn expand_token(token: &str) -> Vec<String> {
    let mut alternatives = vec![token.to_string()];
    for group in QUERY_SYNONYMS {
        if group.contains(&token) {
            for entry in group.iter() {
                if !alternatives.iter().any(|existing| existing == entry) {
                    alternatives.push((*entry).to_string());
                }
            }
        }
    }
    alternatives
}

#[derive(Debug, Clone)]
struct SearchDoc {
    title: String,
    arabic_title: String,
    summary: String,
    author: String,
    tags: Vec<String>,
    section_titles: String,
    latin_corpus: String,
    translation_corpus: String,
    arabic_corpus: String,
}

impl SearchDoc {
    fn from_reading(reading: &SholawatReading) -> Self {
        let section_titles = reading
            .sections
            .iter()
            .map(|section| section.title.as_str())
            .collect::<Vec<_>>()
            .join(" ");
        let latin_corpus = reading
            .sections
            .iter()
            .flat_map(|section| section.bait.iter())
            .map(|bait| bait.latin.as_str())
            .collect::<Vec<_>>()
            .join(" ");
        let translation_corpus = reading
            .sections
            .iter()
            .flat_map(|section| section.bait.iter())
            .map(|bait| bait.translation.as_str())
            .collect::<Vec<_>>()
            .join(" ");

        let mut arabic_parts = Vec::new();
        arabic_parts.push(reading.arabic_title.clone());
        for section in &reading.sections {
            arabic_parts.push(section.title.clone());
            for bait in &section.bait {
                arabic_parts.push(bait.shadr.clone());
                if !bait.ajuz.is_empty() {
                    arabic_parts.push(bait.ajuz.clone());
                }
            }
        }
        let arabic_corpus = arabic_parts.join(" ");

        Self {
            title: normalize_latin(&reading.title),
            arabic_title: normalize_arabic(&reading.arabic_title),
            summary: normalize_latin(&reading.summary),
            author: normalize_latin(&reading.author),
            tags: reading
                .tags
                .iter()
                .map(|tag| normalize_latin(tag))
                .filter(|tag| !tag.is_empty())
                .collect(),
            section_titles: normalize_latin(&section_titles),
            latin_corpus: normalize_latin(&latin_corpus),
            translation_corpus: normalize_latin(&translation_corpus),
            arabic_corpus: normalize_arabic(&arabic_corpus),
        }
    }
}

/// Katalog sholawat yang sudah tervalidasi dan siap dicari.
#[derive(Debug, Clone)]
pub struct SholawatLibrary {
    package: SholawatPackage,
    docs: Vec<SearchDoc>,
}

impl SholawatLibrary {
    /// Bangun library dari JSON paket konten.
    pub fn from_json(json: &str) -> Result<Self, CoreError> {
        let package = parse_package(json)?;
        Ok(Self::build(package))
    }

    fn build(package: SholawatPackage) -> Self {
        let docs = package
            .readings
            .iter()
            .map(SearchDoc::from_reading)
            .collect();
        Self { package, docs }
    }

    pub fn package(&self) -> &SholawatPackage {
        &self.package
    }

    /// Daftar bacaan sesuai urutan paket, opsional difilter per kind dan jenis teks.
    pub fn readings(
        &self,
        kind: Option<SholawatKind>,
        jenis: Option<SholawatJenis>,
    ) -> Vec<&SholawatReading> {
        self.package
            .readings
            .iter()
            .filter(|reading| kind.is_none_or(|wanted| reading.kind == wanted))
            .filter(|reading| jenis.is_none_or(|wanted| reading.jenis == Some(wanted)))
            .collect()
    }

    pub fn reading(&self, id: &str) -> Option<&SholawatReading> {
        self.package
            .readings
            .iter()
            .find(|reading| reading.id == id)
    }

    /// Ambil bacaan sesuai urutan id yang diminta; id yang tidak ada dilewati.
    pub fn readings_by_ids(&self, ids: &[String]) -> Vec<&SholawatReading> {
        ids.iter().filter_map(|id| self.reading(id)).collect()
    }

    /// Pencarian judul, tag, penulis, ringkasan, transliterasi Latin, terjemahan,
    /// dan teks Arab. Query kosong mengembalikan seluruh katalog sesuai urutan paket.
    /// Beberapa kata pada query digabung dengan AND; hasil diurutkan berdasarkan skor.
    pub fn search(&self, query: &str) -> Vec<&SholawatReading> {
        let trimmed = query.trim();
        if trimmed.is_empty() {
            return self.readings(None, None);
        }

        if contains_arabic(trimmed) {
            let normalized = normalize_arabic(trimmed);
            let tokens: Vec<&str> = normalized.split_whitespace().collect();
            if tokens.is_empty() {
                return self.readings(None, None);
            }
            return self.rank(|doc| {
                let mut total = 0;
                for token in &tokens {
                    total += score_arabic_token(doc, token)?;
                }
                Some(total)
            });
        }

        let normalized = normalize_latin(trimmed);
        let tokens: Vec<&str> = normalized.split_whitespace().collect();
        if tokens.is_empty() {
            return Vec::new();
        }

        self.rank(|doc| {
            let mut total = 0;
            for token in &tokens {
                total += score_latin_token(doc, token)?;
            }
            if doc.title == normalized {
                total += 80;
            } else if doc.title.contains(&normalized) {
                total += 30;
            }
            Some(total)
        })
    }

    fn rank(&self, mut score: impl FnMut(&SearchDoc) -> Option<i32>) -> Vec<&SholawatReading> {
        let mut scored: Vec<(usize, i32)> = self
            .docs
            .iter()
            .enumerate()
            .filter_map(|(index, doc)| score(doc).map(|value| (index, value)))
            .collect();
        scored.sort_by(|a, b| b.1.cmp(&a.1).then(a.0.cmp(&b.0)));
        scored
            .into_iter()
            .map(|(index, _)| &self.package.readings[index])
            .collect()
    }
}

fn score_latin_token(doc: &SearchDoc, token: &str) -> Option<i32> {
    let alternatives = expand_token(token);
    let mut best: Option<i32> = None;
    for alt in &alternatives {
        let mut score = 0;
        if doc.title == *alt {
            score = score.max(120);
        } else if doc.title.split_whitespace().any(|word| word == alt) {
            score = score.max(80);
        } else if doc.title.contains(alt.as_str()) {
            score = score.max(60);
        }
        if doc.tags.iter().any(|tag| tag == alt) {
            score = score.max(55);
        } else if doc.tags.iter().any(|tag| tag.contains(alt.as_str())) {
            score = score.max(45);
        }
        if doc.author.contains(alt.as_str()) {
            score = score.max(40);
        }
        if doc.summary.contains(alt.as_str()) {
            score = score.max(30);
        }
        if doc.section_titles.contains(alt.as_str()) {
            score = score.max(24);
        }
        if doc.latin_corpus.contains(alt.as_str()) {
            score = score.max(20);
        }
        if doc.translation_corpus.contains(alt.as_str()) {
            score = score.max(16);
        }
        if score > 0 {
            best = Some(best.map_or(score, |current| current.max(score)));
        }
    }
    best
}

fn score_arabic_token(doc: &SearchDoc, token: &str) -> Option<i32> {
    let mut score = 0;
    if doc.arabic_title.contains(token) {
        score = score.max(80);
    }
    if doc.arabic_corpus.contains(token) {
        score = score.max(40);
    }
    if score > 0 {
        Some(score)
    } else {
        None
    }
}

/// Cocokkan query pencarian dengan bacaan kustom memakai normalisasi Latin/Arab dan
/// sinonim yang sama dengan katalog Rust (`SholawatLibrary::search`).
///
/// - Query kosong/spasi saja → cocok untuk semua bacaan kustom.
/// - Beberapa kata digabung dengan AND.
/// - Query Arab dicocokkan ke judul + teks utama yang dinormalisasi (harakat/tatweel
///   dibuang, alef/ya/ta marbutah disamakan).
/// - Query Latin dicocokkan ke judul + teks utama + transliterasi + terjemahan,
///   dengan pelipatan diakritik dan sinonim (mis. "salawat" ↔ "sholawat").
pub fn custom_reading_matches_query(query: &str, reading: &SholawatCustomReading) -> bool {
    let trimmed = query.trim();
    if trimmed.is_empty() {
        return true;
    }

    if contains_arabic(trimmed) {
        let normalized = normalize_arabic(trimmed);
        let tokens: Vec<&str> = normalized.split_whitespace().collect();
        if tokens.is_empty() {
            return true;
        }
        let corpus = normalize_arabic(&format!("{} {}", reading.title, reading.primary_text));
        return tokens.iter().all(|token| corpus.contains(token));
    }

    let normalized = normalize_latin(trimmed);
    let tokens: Vec<&str> = normalized.split_whitespace().collect();
    if tokens.is_empty() {
        return false;
    }
    let corpus = normalize_latin(&format!(
        "{} {} {} {}",
        reading.title, reading.primary_text, reading.latin, reading.translation
    ));
    tokens.iter().all(|token| {
        expand_token(token)
            .iter()
            .any(|alternative| corpus.contains(alternative.as_str()))
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    fn fixture_json() -> String {
        r#"{
          "schemaVersion": 3,
          "packageId": "test-package",
          "packageVersion": "0.4.0-test",
          "title": "Paket Uji",
          "locale": "id-ID",
          "updatedAt": "2026-12-22",
          "notes": "fixture",
          "readings": [
            {
              "id": "sholawat-ibrahimiyah",
              "title": "Sholawat Ibrahimiyah",
              "arabicTitle": "الصلاة الإبراهيمية",
              "kind": "sholawat",
              "jenis": "arab",
              "summary": "Sholawat nabi yang dibaca dalam sholat.",
              "author": "Teks masyhur",
              "source": "Hadis riwayat Bukhari dan Muslim",
              "attribution": "Terjemahan draf diqot",
              "license": "Teks klasik",
              "verification": "draft",
              "tags": ["sholawat nabi", "sholat", "harian"],
              "sections": [
                { "title": "Bacaan", "bait": [
                  { "number": 1, "shadr": "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ", "latin": "Allahumma shalli 'ala Muhammad", "translation": "Ya Allah, berilah sholawat kepada Nabi Muhammad." }
                ]}
              ]
            },
            {
              "id": "qasidah-burdah",
              "title": "Qasidah Burdah",
              "arabicTitle": "قصيدة البردة",
              "kind": "sholawat",
              "jenis": "arab",
              "summary": "Potongan pembuka qasidah pujian Nabi.",
              "author": "Imam al-Bushiri",
              "source": "Qasidah klasik",
              "attribution": "Terjemahan draf diqot",
              "license": "Teks klasik",
              "verification": "draft",
              "tags": ["qasidah", "pujian", "bushiri"],
              "sections": [
                { "title": "Bait pembuka", "bait": [
                  { "number": 1, "shadr": "مَوْلَايَ صَلِّ وَسَلِّمْ دَائِمًا أَبَدًا", "ajuz": "عَلَى حَبِيبِكَ خَيْرِ الْخَلْقِ كُلِّهِمِ", "latin": "Mawlaya shalli wa sallim da'iman abadan, 'ala habibika khairil khalqi kullihimi", "translation": "Ya Tuhanku, limpahkanlah sholawat dan salam selamanya kepada kekasih-Mu, sebaik-baik seluruh makhluk." }
                ]}
              ]
            },
            {
              "id": "maulid-barzanji",
              "title": "Maulid Barzanji",
              "arabicTitle": "مولد البرزنجي",
              "kind": "kitab_maulid",
              "summary": "Kitab maulid Barzanji.",
              "author": "Syekh Ja'far Al-Barzanji",
              "source": "Kitab klasik",
              "attribution": "Terjemahan draf diqot",
              "license": "Teks klasik",
              "verification": "draft",
              "tags": ["maulid", "barzanji"],
              "sections": [
                { "title": "BAB 1", "bait": [
                  { "number": 1, "shadr": "مَوْلِدُ الْبَرْزَنْجِي", "latin": "Mawlid al-Barzanji", "translation": "Pembukaan Maulid Barzanji." }
                ]}
              ]
            }
          ]
        }"#
        .to_string()
    }

    fn fixture_library() -> SholawatLibrary {
        SholawatLibrary::from_json(&fixture_json()).expect("fixture valid")
    }

    #[test]
    fn parses_and_counts_fixture() {
        let library = fixture_library();
        assert_eq!(library.package().package_id, "test-package");
        assert_eq!(library.readings(None, None).len(), 3);
        assert_eq!(library.package().passage_count(), 3);
        assert_eq!(
            library.reading("qasidah-burdah").unwrap().passage_count(),
            1
        );
        assert_eq!(
            library.reading("qasidah-burdah").unwrap().kind,
            SholawatKind::Sholawat
        );
        assert_eq!(
            library.reading("qasidah-burdah").unwrap().jenis,
            Some(SholawatJenis::Arab)
        );
        assert_eq!(
            library.reading("maulid-barzanji").unwrap().kind,
            SholawatKind::KitabMaulid
        );
        assert_eq!(library.reading("maulid-barzanji").unwrap().jenis, None);
    }

    #[test]
    fn kind_and_jenis_keys_roundtrip() {
        for kind in SholawatKind::ALL {
            assert_eq!(SholawatKind::from_key(kind.key()), Some(kind));
            assert!(!kind.label_id().is_empty());
        }
        assert_eq!(SholawatKind::from_key("lainnya"), None);
        for jenis in SholawatJenis::ALL {
            assert_eq!(SholawatJenis::from_key(jenis.key()), Some(jenis));
            assert!(!jenis.label_id().is_empty());
        }
        assert_eq!(SholawatJenis::from_key("lainnya"), None);
    }

    #[test]
    fn normalizes_latin_and_arabic() {
        assert_eq!(
            normalize_latin("  Sholawat  Nariyah, Tafrijiyah!  "),
            "sholawat nariyah tafrijiyah"
        );
        assert_eq!(normalize_latin("Qaṣīdah al-Burdah"), "qasidah al burdah");
        assert_eq!(normalize_arabic("اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ"), "اللهم صل علي محمد");
        assert_eq!(normalize_arabic("أَمْ هَبَّتِ"), "ام هبت");
        assert!(contains_arabic("قصيدة البردة"));
        assert!(!contains_arabic("Qasidah Burdah"));
    }

    #[test]
    fn latin_search_matches_titles_synonyms_and_translation() {
        let library = fixture_library();

        let hits = library.search("salawat");
        assert_eq!(hits.len(), 2, "sinonim salawat harus menemukan sholawat");

        let hits = library.search("qasidah burdah");
        assert_eq!(hits[0].id, "qasidah-burdah");

        let hits = library.search("bushiri");
        assert_eq!(hits.len(), 1);
        assert_eq!(hits[0].id, "qasidah-burdah");

        let hits = library.search("sholat");
        assert_eq!(hits[0].id, "sholawat-ibrahimiyah");

        let hits = library.search("sholawat tidakada");
        assert!(hits.is_empty());
    }

    #[test]
    fn arabic_search_ignores_harakat_and_normalizes_alef() {
        let library = fixture_library();

        let hits = library.search("اللهم صل على محمد");
        assert_eq!(hits.len(), 1);
        assert_eq!(hits[0].id, "sholawat-ibrahimiyah");

        let hits = library.search("محمد");
        assert_eq!(hits.len(), 1);

        let hits = library.search("قصيده البرده");
        assert_eq!(hits.len(), 1);
        assert_eq!(hits[0].id, "qasidah-burdah");

        assert!(library.search("لايوجد").is_empty());
    }

    #[test]
    fn filters_by_kind_and_jenis_and_preserves_id_order() {
        let library = fixture_library();

        let sholawat = library.readings(Some(SholawatKind::Sholawat), None);
        assert_eq!(sholawat.len(), 2);
        assert_eq!(sholawat[0].id, "sholawat-ibrahimiyah");

        let arab = library.readings(None, Some(SholawatJenis::Arab));
        assert_eq!(arab.len(), 2);
        assert!(library
            .readings(Some(SholawatKind::Sholawat), Some(SholawatJenis::Arab))
            .iter()
            .all(|reading| reading.kind == SholawatKind::Sholawat
                && reading.jenis == Some(SholawatJenis::Arab)));

        let kitab = library.readings(Some(SholawatKind::KitabMaulid), None);
        assert_eq!(kitab.len(), 1);
        assert_eq!(kitab[0].id, "maulid-barzanji");
        assert_eq!(kitab[0].jenis, None);

        assert!(library
            .readings(Some(SholawatKind::Sholawat), Some(SholawatJenis::Lokal))
            .is_empty());
        assert!(library
            .readings(Some(SholawatKind::KitabMaulid), Some(SholawatJenis::Arab))
            .is_empty());
        assert!(library.readings(Some(SholawatKind::Rotib), None).is_empty());

        let ordered = library.readings_by_ids(&[
            "qasidah-burdah".to_string(),
            "tidak-ada".to_string(),
            "sholawat-ibrahimiyah".to_string(),
        ]);
        let ids: Vec<&str> = ordered.iter().map(|reading| reading.id.as_str()).collect();
        assert_eq!(ids, vec!["qasidah-burdah", "sholawat-ibrahimiyah"]);
        assert!(library.readings_by_ids(&[]).is_empty());
    }

    #[test]
    fn whitespace_query_returns_all_in_catalog_order() {
        let library = fixture_library();
        let ids: Vec<&str> = library
            .search("   ")
            .iter()
            .map(|reading| reading.id.as_str())
            .collect();
        assert_eq!(
            ids,
            vec!["sholawat-ibrahimiyah", "qasidah-burdah", "maulid-barzanji"]
        );
    }

    #[test]
    fn rejects_unknown_fields_invalid_kind_jenis_and_schema_version() {
        let unknown = fixture_json().replace(
            "\"notes\": \"fixture\",",
            "\"notes\": \"fixture\", \"extra\": true,",
        );
        let err = SholawatLibrary::from_json(&unknown).unwrap_err();
        assert!(matches!(err, CoreError::InvalidContent(_)));

        let bad_kind = fixture_json().replace("\"kind\": \"sholawat\"", "\"kind\": \"lainnya\"");
        let err = SholawatLibrary::from_json(&bad_kind).unwrap_err();
        assert!(err.to_string().contains("kind"));

        let bad_jenis = fixture_json().replace("\"jenis\": \"arab\"", "\"jenis\": \"lainnya\"");
        let err = SholawatLibrary::from_json(&bad_jenis).unwrap_err();
        assert!(err.to_string().contains("jenis"));

        let missing_jenis = fixture_json().replacen("\"jenis\": \"arab\",", "", 1);
        let err = SholawatLibrary::from_json(&missing_jenis).unwrap_err();
        assert!(err.to_string().contains("jenis"));

        let jenis_on_kitab = fixture_json().replace(
            "\"kind\": \"kitab_maulid\",",
            "\"kind\": \"kitab_maulid\", \"jenis\": \"arab\",",
        );
        let err = SholawatLibrary::from_json(&jenis_on_kitab).unwrap_err();
        assert!(err.to_string().contains("hanya untuk kind sholawat"));

        let legacy_category =
            fixture_json().replace("\"kind\": \"sholawat\"", "\"category\": \"harian\"");
        let err = SholawatLibrary::from_json(&legacy_category).unwrap_err();
        assert!(matches!(err, CoreError::InvalidContent(_)));
        assert!(err.to_string().contains("category"));

        let bad_schema = fixture_json().replace("\"schemaVersion\": 3", "\"schemaVersion\": 1");
        let err = SholawatLibrary::from_json(&bad_schema).unwrap_err();
        assert!(err.to_string().contains("schemaVersion"));
    }

    #[test]
    fn rejects_duplicate_ids_and_invalid_bait() {
        let duplicate = fixture_json().replace(
            "\"id\": \"qasidah-burdah\"",
            "\"id\": \"sholawat-ibrahimiyah\"",
        );
        let err = SholawatLibrary::from_json(&duplicate).unwrap_err();
        assert!(err.to_string().contains("duplikat"));

        let empty_shadr = fixture_json().replace("اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ", "   ");
        let err = SholawatLibrary::from_json(&empty_shadr).unwrap_err();
        assert!(err.to_string().contains("shadr"));

        let duplicate_number = fixture_json().replace(
            "\"number\": 1, \"shadr\": \"مَوْلَايَ",
            "\"number\": 0, \"shadr\": \"مَوْلَايَ",
        );
        let err = SholawatLibrary::from_json(&duplicate_number).unwrap_err();
        assert!(err.to_string().contains("nomor bait"));
    }

    #[test]
    fn optional_latin_and_translation_may_be_empty() {
        let no_latin = fixture_json().replace(
            ", \"latin\": \"Allahumma shalli 'ala Muhammad\", \"translation\": \"Ya Allah, berilah sholawat kepada Nabi Muhammad.\"",
            "",
        );
        let library =
            SholawatLibrary::from_json(&no_latin).expect("bait tanpa latin/terjemahan valid");
        let bait = &library.package().readings[0].sections[0].bait[0];
        assert!(bait.latin.is_empty());
        assert!(bait.translation.is_empty());
        assert_eq!(library.search("Allahumma").len(), 0);
    }

    #[test]
    fn legacy_v2_pack_is_read_and_split_into_bait() {
        let v2 = r#"{
          "schemaVersion": 2,
          "packageId": "legacy-package",
          "packageVersion": "0.2.0-draft",
          "title": "Paket Lama",
          "locale": "id-ID",
          "updatedAt": "2026-12-22",
          "readings": [{
            "id": "qasidah-burdah",
            "title": "Qasidah Burdah",
            "arabicTitle": "قصيدة البردة",
            "kind": "sholawat",
            "jenis": "arab",
            "summary": "Ringkasan",
            "author": "Imam al-Bushiri",
            "source": "Sumber",
            "attribution": "Atribusi",
            "license": "CC0",
            "verification": "draft",
            "tags": [],
            "sections": [{
              "title": "Bacaan",
              "passages": [{
                "arabic": "مَوْلَايَ صَلِّ وَسَلِّمْ دَائِمًا أَبَدًا ۞ عَلَى حَبِيبِكَ خَيْرِ الْخَلْقِ كُلِّهِمِ",
                "latin": "Mawlaya shalli wa sallim da'iman abadan, 'ala habibika khairil khalqi kullihimi",
                "translation": "Ya Tuhanku, limpahkanlah sholawat dan salam selamanya."
              }]
            }]
          }]
        }"#;
        let library = SholawatLibrary::from_json(v2).expect("paket v2 lama tetap valid");
        let package = library.package();
        assert_eq!(package.schema_version, SUPPORTED_SCHEMA_VERSION);
        let bait = &package.readings[0].sections[0].bait[0];
        assert_eq!(bait.number, 1);
        assert_eq!(bait.shadr, "مَوْلَايَ صَلِّ وَسَلِّمْ دَائِمًا أَبَدًا");
        assert_eq!(bait.ajuz, "عَلَى حَبِيبِكَ خَيْرِ الْخَلْقِ كُلِّهِمِ");
        assert!(!bait.latin.is_empty());
    }

    #[test]
    fn shipped_package_is_valid_draft_schema_v3() {
        let json = include_str!(concat!(
            env!("CARGO_MANIFEST_DIR"),
            "/../../../content/majmuk/sholawat-lengkap.json"
        ));
        let library = SholawatLibrary::from_json(json).expect("paket konten harus valid");
        let package = library.package();

        assert_eq!(package.schema_version, SUPPORTED_SCHEMA_VERSION);
        assert_eq!(package.schema_version, 3);
        assert_eq!(package.package_id, "buku-sholawat-id");
        assert!(package.package_version.contains("draft"));
        assert_eq!(
            package.readings.len(),
            274,
            "paket v0.5.0 memuat 256 tunggal + 18 suluk dari afaf-tech/sholawat-json"
        );
        assert_eq!(
            package
                .readings
                .iter()
                .filter(|reading| reading.jenis == Some(SholawatJenis::Arab))
                .count(),
            256
        );
        assert_eq!(
            package
                .readings
                .iter()
                .filter(|reading| reading.jenis == Some(SholawatJenis::Suluk))
                .count(),
            18
        );
        assert!(package.readings.iter().all(|reading| {
            reading.id.starts_with("tunggal-") || reading.id.starts_with("suluk-")
        }));
        assert!(package
            .readings
            .iter()
            .all(|reading| !reading.id.starts_with("qosidah-")
                && reading.id != "addinu-lana"
                && reading.id != "sholawat-ibrahimiyah"));

        for reading in &package.readings {
            assert_eq!(
                reading.kind,
                SholawatKind::Sholawat,
                "seluruh bacaan kind sholawat: {}",
                reading.id
            );
            assert_eq!(
                reading.verification,
                VerificationStatus::Draft,
                "konten edisi ini belum boleh diklaim terverifikasi: {}",
                reading.id
            );
            assert!(reading.passage_count() >= 1);
            for section in &reading.sections {
                assert!(!section.bait.is_empty());
                for (index, bait) in section.bait.iter().enumerate() {
                    let expected = (index + 1) as u32;
                    assert_eq!(bait.number, expected, "nomor bait urut: {}", reading.id);
                    assert!(!bait.shadr.trim().is_empty());
                }
            }
        }
        let addinu = library
            .reading("tunggal-addinu-lana")
            .expect("tunggal addinu lana ada");
        assert_eq!(addinu.jenis, Some(SholawatJenis::Arab));
        assert!(addinu.sections[0].bait[0].shadr.contains("دِّيْنُ"));
        assert!(!addinu.sections[0].bait[0].latin.is_empty());

        let adimis = library
            .reading("tunggal-adimis-sholata-alal-habib")
            .expect("tunggal adimish sholata ada");
        let paired = &adimis.sections[0].bait[0];
        assert!(!paired.shadr.is_empty());
        assert!(!paired.ajuz.is_empty());

        let suluk = library
            .reading("suluk-adimishsholata-alal-habib")
            .expect("suluk adimishsholata ada");
        assert_eq!(suluk.jenis, Some(SholawatJenis::Suluk));
        assert!(!suluk.sections[0].bait[0].ajuz.is_empty());

        let arab = library.readings(Some(SholawatKind::Sholawat), Some(SholawatJenis::Arab));
        assert_eq!(arab.len(), 256);
        let suluk_all = library.readings(Some(SholawatKind::Sholawat), Some(SholawatJenis::Suluk));
        assert_eq!(suluk_all.len(), 18);
        for kind in [
            SholawatKind::KitabMaulid,
            SholawatKind::MahallulQiyam,
            SholawatKind::Rotib,
            SholawatKind::YasinTahlil,
        ] {
            assert!(
                library.readings(Some(kind), None).is_empty(),
                "kind {} belum berisi sampai konten kurasi masuk",
                kind.label_id()
            );
        }
        assert!(library
            .readings(None, Some(SholawatJenis::Lokal))
            .is_empty());

        let hits = library.search("addinu lana");
        assert!(
            hits.iter()
                .any(|reading| reading.id == "tunggal-addinu-lana"),
            "pencarian addinu lana harus menemukan tunggal-addinu-lana"
        );
        assert!(library
            .search("adimish sholata")
            .iter()
            .any(|reading| reading.id == "tunggal-adimis-sholata-alal-habib"));
        assert!(library
            .search("الدين لنا")
            .iter()
            .any(|reading| reading.id == "tunggal-addinu-lana"));
        assert!(library
            .search("ya nabi salam alaika")
            .iter()
            .any(|reading| reading.id == "tunggal-ya-nabi-salam-alaika"));
    }

    #[test]
    fn normalizes_and_validates_custom_readings() {
        let arab = normalize_custom_reading(
            "  Sholawat Pagi  ",
            SholawatJenis::Arab,
            "  اللهم صل على محمد  ",
            "  Allahumma shalli  ",
            "  Ya Allah  ",
        )
        .unwrap();
        assert_eq!(arab.title, "Sholawat Pagi");
        assert_eq!(arab.primary_text, "اللهم صل على محمد");
        assert_eq!(arab.latin, "Allahumma shalli");
        assert_eq!(arab.translation, "Ya Allah");

        let lokal = normalize_custom_reading(
            "  Lirik  ",
            SholawatJenis::Lokal,
            "  Teks lokal  ",
            "harus dibuang",
            "  arti  ",
        )
        .unwrap();
        assert_eq!(lokal.title, "Lirik");
        assert_eq!(lokal.primary_text, "Teks lokal");
        assert_eq!(lokal.translation, "arti");
        assert!(lokal.latin.is_empty());

        let long_title = "x".repeat(MAX_CUSTOM_TITLE_CHARS + 10);
        let long_text = "y".repeat(MAX_CUSTOM_TEXT_CHARS + 10);
        let limited = normalize_custom_reading(
            &long_title,
            SholawatJenis::Suluk,
            &long_text,
            &long_text,
            &long_text,
        )
        .unwrap();
        assert_eq!(limited.title.chars().count(), MAX_CUSTOM_TITLE_CHARS);
        assert_eq!(limited.primary_text.chars().count(), MAX_CUSTOM_TEXT_CHARS);
        assert_eq!(limited.translation.chars().count(), MAX_CUSTOM_TEXT_CHARS);
        assert!(limited.latin.is_empty());

        let err = normalize_custom_reading("   ", SholawatJenis::Arab, "Teks", "", "").unwrap_err();
        assert!(matches!(err, CoreError::InvalidContent(_)));
        assert!(err.to_string().contains("Judul sholawat wajib diisi."));

        let err =
            normalize_custom_reading("Judul", SholawatJenis::Arab, "   ", "", "").unwrap_err();
        assert!(err.to_string().contains("Teks Arab wajib diisi."));

        let err =
            normalize_custom_reading("Judul", SholawatJenis::Lokal, "   ", "", "").unwrap_err();
        assert!(err.to_string().contains("Teks / Lirik wajib diisi."));
    }

    fn custom_reading_fixture() -> SholawatCustomReading {
        normalize_custom_reading(
            "Sholawat Pagi",
            SholawatJenis::Arab,
            "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ",
            "Allahumma shalli 'ala Muhammad",
            "Ya Allah limpahkan sholawat",
        )
        .unwrap()
    }

    #[test]
    fn custom_reading_search_matches_synonyms_diacritics_and_arabic() {
        let reading = custom_reading_fixture();

        assert!(custom_reading_matches_query("", &reading));
        assert!(custom_reading_matches_query("   ", &reading));
        assert!(custom_reading_matches_query("  SHOLAWAT  pagi ", &reading));
        assert!(custom_reading_matches_query("salawat", &reading));
        assert!(custom_reading_matches_query("sholawat muhammad", &reading));
        assert!(custom_reading_matches_query("shallī", &reading));
        assert!(custom_reading_matches_query("limpahkan", &reading));
        assert!(custom_reading_matches_query("اللهم صل علي محمد", &reading));
        assert!(custom_reading_matches_query("محمد", &reading));
        assert!(!custom_reading_matches_query("sholawat malam", &reading));
        assert!(!custom_reading_matches_query("tidakada", &reading));
        assert!(!custom_reading_matches_query("!!!", &reading));
    }

    #[test]
    fn custom_reading_search_handles_latin_and_arabic_queries_separately() {
        let reading = custom_reading_fixture();
        // Query Latin menjangkau terjemahan; query Arab hanya korpus Arab (judul + teks utama).
        assert!(custom_reading_matches_query("limpahkan", &reading));
        assert!(custom_reading_matches_query("اللهم صل", &reading));
        assert!(!custom_reading_matches_query("اللهم يا الله", &reading));
    }
}
