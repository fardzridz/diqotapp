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
    CoreError, SholawatCustomReading, SholawatJenis, SholawatKind, SholawatPackage,
    SholawatPassage, SholawatReading, SholawatSection, VerificationStatus,
};
use serde::Deserialize;

/// Versi skema paket konten yang didukung engine ini.
pub const SUPPORTED_SCHEMA_VERSION: u32 = 2;

// ---------------------------------------------------------------------------
// Skema JSON paket konten (v2): kind + jenis, tanpa category
// ---------------------------------------------------------------------------

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct PackageFile {
    schema_version: u32,
    package_id: String,
    package_version: String,
    title: String,
    locale: String,
    updated_at: String,
    #[serde(default)]
    notes: String,
    readings: Vec<ReadingFile>,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct ReadingFile {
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
    sections: Vec<SectionFile>,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct SectionFile {
    title: String,
    passages: Vec<PassageFile>,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct PassageFile {
    arabic: String,
    latin: String,
    translation: String,
}

// ---------------------------------------------------------------------------
// Parsing + validasi
// ---------------------------------------------------------------------------

pub(crate) fn invalid(reason: impl Into<String>) -> CoreError {
    CoreError::InvalidContent(reason.into())
}

/// Parse paket JSON v2 dan validasi isinya.
pub fn parse_package(json: &str) -> Result<SholawatPackage, CoreError> {
    let file: PackageFile = serde_json::from_str(json)
        .map_err(|err| invalid(format!("gagal membaca JSON paket: {err}")))?;

    if file.schema_version != SUPPORTED_SCHEMA_VERSION {
        return Err(invalid(format!(
            "schemaVersion {} tidak didukung; versi yang didukung: {}",
            file.schema_version, SUPPORTED_SCHEMA_VERSION
        )));
    }

    let readings = file
        .readings
        .into_iter()
        .enumerate()
        .map(|(index, reading)| convert_reading(index, reading))
        .collect::<Result<Vec<_>, _>>()?;

    let package = SholawatPackage {
        schema_version: file.schema_version,
        package_id: file.package_id.trim().to_string(),
        package_version: file.package_version.trim().to_string(),
        title: file.title.trim().to_string(),
        locale: file.locale.trim().to_string(),
        updated_at: file.updated_at.trim().to_string(),
        notes: file.notes.trim().to_string(),
        readings,
    };
    validate_package(&package)?;
    Ok(package)
}

fn convert_reading(index: usize, file: ReadingFile) -> Result<SholawatReading, CoreError> {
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
            passages: section
                .passages
                .into_iter()
                .map(|passage| SholawatPassage {
                    arabic: passage.arabic.trim().to_string(),
                    latin: passage.latin.trim().to_string(),
                    translation: passage.translation.trim().to_string(),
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
            if section.passages.is_empty() {
                return Err(invalid(format!(
                    "{section_label}: tidak memiliki potongan bacaan"
                )));
            }
            for (passage_index, passage) in section.passages.iter().enumerate() {
                let passage_label = format!("{section_label}, potongan ke-{}", passage_index + 1);
                for (field, value) in [
                    ("arabic", passage.arabic.as_str()),
                    ("latin", passage.latin.as_str()),
                    ("translation", passage.translation.as_str()),
                ] {
                    if value.trim().is_empty() {
                        return Err(invalid(format!("{passage_label}: field '{field}' kosong")));
                    }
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
            .flat_map(|section| section.passages.iter())
            .map(|passage| passage.latin.as_str())
            .collect::<Vec<_>>()
            .join(" ");
        let translation_corpus = reading
            .sections
            .iter()
            .flat_map(|section| section.passages.iter())
            .map(|passage| passage.translation.as_str())
            .collect::<Vec<_>>()
            .join(" ");

        let mut arabic_parts = Vec::new();
        arabic_parts.push(reading.arabic_title.clone());
        for section in &reading.sections {
            arabic_parts.push(section.title.clone());
            for passage in &section.passages {
                arabic_parts.push(passage.arabic.clone());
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
          "schemaVersion": 2,
          "packageId": "test-package",
          "packageVersion": "0.2.0-test",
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
                { "title": "Bacaan", "passages": [
                  { "arabic": "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ", "latin": "Allahumma shalli 'ala Muhammad", "translation": "Ya Allah, berilah sholawat kepada Nabi Muhammad." }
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
                { "title": "Bait pembuka", "passages": [
                  { "arabic": "مَوْلَايَ صَلِّ وَسَلِّمْ دَائِمًا أَبَدًا", "latin": "Mawlaya shalli wa sallim da'iman abadan", "translation": "Ya Tuhanku, limpahkanlah sholawat dan salam selamanya." }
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
                { "title": "BAB 1", "passages": [
                  { "arabic": "مَوْلِدُ الْبَرْزَنْجِي", "latin": "Mawlid al-Barzanji", "translation": "Pembukaan Maulid Barzanji." }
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

        let bad_schema = fixture_json().replace("\"schemaVersion\": 2", "\"schemaVersion\": 1");
        let err = SholawatLibrary::from_json(&bad_schema).unwrap_err();
        assert!(err.to_string().contains("schemaVersion"));
    }

    #[test]
    fn rejects_duplicate_ids_and_empty_passages() {
        let duplicate = fixture_json().replace(
            "\"id\": \"qasidah-burdah\"",
            "\"id\": \"sholawat-ibrahimiyah\"",
        );
        let err = SholawatLibrary::from_json(&duplicate).unwrap_err();
        assert!(err.to_string().contains("duplikat"));

        let empty_translation = fixture_json().replace(
            "Ya Tuhanku, limpahkanlah sholawat dan salam selamanya.",
            "   ",
        );
        let err = SholawatLibrary::from_json(&empty_translation).unwrap_err();
        assert!(err.to_string().contains("translation"));
    }

    #[test]
    fn shipped_package_is_valid_draft_schema_v2() {
        let json = include_str!(concat!(
            env!("CARGO_MANIFEST_DIR"),
            "/../../../content/majmuk/sholawat-lengkap.json"
        ));
        let library = SholawatLibrary::from_json(json).expect("paket konten harus valid");
        let package = library.package();

        assert_eq!(package.schema_version, SUPPORTED_SCHEMA_VERSION);
        assert_eq!(package.package_id, "buku-sholawat-id");
        assert!(package.package_version.contains("draft"));
        assert!(
            package.readings.len() >= 8,
            "edisi awal minimal 8 bacaan, ditemukan {}",
            package.readings.len()
        );
        assert_eq!(
            package
                .readings
                .iter()
                .filter(|reading| reading.id.starts_with("qosidah-"))
                .count(),
            50,
            "paket v0.3.0 memuat 50 qosidah dari Thobiby Qolby"
        );
        assert!(package
            .readings
            .iter()
            .all(|reading| reading.id != "addinu-lana" && reading.id != "ahmad-ya-habibi"));

        for reading in &package.readings {
            assert_eq!(
                reading.kind,
                SholawatKind::Sholawat,
                "edisi awal seluruhnya kind sholawat: {}",
                reading.id
            );
            assert_eq!(
                reading.jenis,
                Some(SholawatJenis::Arab),
                "edisi awal seluruhnya jenis arab: {}",
                reading.id
            );
            assert_eq!(
                reading.verification,
                VerificationStatus::Draft,
                "konten edisi awal belum boleh diklaim terverifikasi: {}",
                reading.id
            );
            assert!(reading.passage_count() >= 1);
        }

        let arab = library.readings(Some(SholawatKind::Sholawat), Some(SholawatJenis::Arab));
        assert_eq!(arab.len(), package.readings.len());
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
        for jenis in [SholawatJenis::Suluk, SholawatJenis::Lokal] {
            assert!(library.readings(None, Some(jenis)).is_empty());
        }

        assert_eq!(library.search("burdah")[0].id, "qasidah-burdah");
        assert_eq!(
            library.search("tibbil qulub")[0].id,
            "sholawat-tibbil-qulub"
        );
        assert!(library
            .search("اللهم صل على محمد")
            .iter()
            .any(|reading| reading.id == "sholawat-ibrahimiyah"));
        assert!(library
            .search("ya nabi salam alaika")
            .iter()
            .any(|reading| reading.id == "majelis-ya-nabi-salam-alaika"));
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
