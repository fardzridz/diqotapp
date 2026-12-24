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

mod search;
pub use search::*;

#[cfg(test)]
mod tests;
