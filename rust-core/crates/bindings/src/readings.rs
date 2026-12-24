use crate::DiqotError;
use diqot_domain as domain;
use diqot_sholawat_engine as sholawat;
use std::sync::Arc;

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum SholawatKind {
    Sholawat,
    KitabMaulid,
    MahallulQiyam,
    Rotib,
    YasinTahlil,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum SholawatJenis {
    Suluk,
    Arab,
    Lokal,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum SholawatVerificationStatus {
    Draft,
    Reviewed,
    Verified,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct SholawatPackageInfo {
    pub schema_version: u32,
    pub package_id: String,
    pub package_version: String,
    pub title: String,
    pub locale: String,
    pub updated_at: String,
    pub notes: String,
    pub reading_count: u32,
    pub passage_count: u32,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct SholawatReadingSummary {
    pub id: String,
    pub title: String,
    pub arabic_title: String,
    pub kind: SholawatKind,
    pub jenis: Option<SholawatJenis>,
    pub summary: String,
    pub author: String,
    pub verification: SholawatVerificationStatus,
    pub tags: Vec<String>,
    pub section_count: u32,
    pub passage_count: u32,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct SholawatBait {
    pub number: u32,
    pub shadr: String,
    pub ajuz: String,
    pub latin: String,
    pub translation: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct SholawatSection {
    pub title: String,
    pub bait: Vec<SholawatBait>,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct SholawatReadingDetail {
    pub id: String,
    pub title: String,
    pub arabic_title: String,
    pub kind: SholawatKind,
    pub jenis: Option<SholawatJenis>,
    pub summary: String,
    pub author: String,
    pub source: String,
    pub attribution: String,
    pub license: String,
    pub verification: SholawatVerificationStatus,
    pub tags: Vec<String>,
    pub section_count: u32,
    pub passage_count: u32,
    pub sections: Vec<SholawatSection>,
}

impl From<SholawatKind> for domain::SholawatKind {
    fn from(value: SholawatKind) -> Self {
        match value {
            SholawatKind::Sholawat => domain::SholawatKind::Sholawat,
            SholawatKind::KitabMaulid => domain::SholawatKind::KitabMaulid,
            SholawatKind::MahallulQiyam => domain::SholawatKind::MahallulQiyam,
            SholawatKind::Rotib => domain::SholawatKind::Rotib,
            SholawatKind::YasinTahlil => domain::SholawatKind::YasinTahlil,
        }
    }
}

impl From<domain::SholawatKind> for SholawatKind {
    fn from(value: domain::SholawatKind) -> Self {
        match value {
            domain::SholawatKind::Sholawat => SholawatKind::Sholawat,
            domain::SholawatKind::KitabMaulid => SholawatKind::KitabMaulid,
            domain::SholawatKind::MahallulQiyam => SholawatKind::MahallulQiyam,
            domain::SholawatKind::Rotib => SholawatKind::Rotib,
            domain::SholawatKind::YasinTahlil => SholawatKind::YasinTahlil,
        }
    }
}

impl From<SholawatJenis> for domain::SholawatJenis {
    fn from(value: SholawatJenis) -> Self {
        match value {
            SholawatJenis::Suluk => domain::SholawatJenis::Suluk,
            SholawatJenis::Arab => domain::SholawatJenis::Arab,
            SholawatJenis::Lokal => domain::SholawatJenis::Lokal,
        }
    }
}

impl From<domain::SholawatJenis> for SholawatJenis {
    fn from(value: domain::SholawatJenis) -> Self {
        match value {
            domain::SholawatJenis::Suluk => SholawatJenis::Suluk,
            domain::SholawatJenis::Arab => SholawatJenis::Arab,
            domain::SholawatJenis::Lokal => SholawatJenis::Lokal,
        }
    }
}

impl From<domain::VerificationStatus> for SholawatVerificationStatus {
    fn from(value: domain::VerificationStatus) -> Self {
        match value {
            domain::VerificationStatus::Draft => SholawatVerificationStatus::Draft,
            domain::VerificationStatus::Reviewed => SholawatVerificationStatus::Reviewed,
            domain::VerificationStatus::Verified => SholawatVerificationStatus::Verified,
        }
    }
}

impl From<&domain::SholawatReading> for SholawatReadingSummary {
    fn from(value: &domain::SholawatReading) -> Self {
        Self {
            id: value.id.clone(),
            title: value.title.clone(),
            arabic_title: value.arabic_title.clone(),
            kind: value.kind.into(),
            jenis: value.jenis.map(Into::into),
            summary: value.summary.clone(),
            author: value.author.clone(),
            verification: value.verification.into(),
            tags: value.tags.clone(),
            section_count: value.section_count() as u32,
            passage_count: value.passage_count() as u32,
        }
    }
}

impl From<&domain::SholawatReading> for SholawatReadingDetail {
    fn from(value: &domain::SholawatReading) -> Self {
        Self {
            id: value.id.clone(),
            title: value.title.clone(),
            arabic_title: value.arabic_title.clone(),
            kind: value.kind.into(),
            jenis: value.jenis.map(Into::into),
            summary: value.summary.clone(),
            author: value.author.clone(),
            source: value.source.clone(),
            attribution: value.attribution.clone(),
            license: value.license.clone(),
            verification: value.verification.into(),
            tags: value.tags.clone(),
            section_count: value.section_count() as u32,
            passage_count: value.passage_count() as u32,
            sections: value
                .sections
                .iter()
                .map(|section| SholawatSection {
                    title: section.title.clone(),
                    bait: section
                        .bait
                        .iter()
                        .map(|bait| SholawatBait {
                            number: bait.number,
                            shadr: bait.shadr.clone(),
                            ajuz: bait.ajuz.clone(),
                            latin: bait.latin.clone(),
                            translation: bait.translation.clone(),
                        })
                        .collect(),
                })
                .collect(),
        }
    }
}

/// Library sholawat stateful: JSON paket di-parse sekali, lalu katalog dan
/// pencarian dilayani dari memori Rust.
#[derive(uniffi::Object)]
pub struct SholawatLibrary {
    inner: sholawat::SholawatLibrary,
}

#[uniffi::export]
impl SholawatLibrary {
    #[uniffi::constructor]
    pub fn new(package_json: String) -> Result<Arc<Self>, DiqotError> {
        let inner = sholawat::SholawatLibrary::from_json(&package_json)?;
        Ok(Arc::new(Self { inner }))
    }

    pub fn package_info(&self) -> SholawatPackageInfo {
        let package = self.inner.package();
        SholawatPackageInfo {
            schema_version: package.schema_version,
            package_id: package.package_id.clone(),
            package_version: package.package_version.clone(),
            title: package.title.clone(),
            locale: package.locale.clone(),
            updated_at: package.updated_at.clone(),
            notes: package.notes.clone(),
            reading_count: package.readings.len() as u32,
            passage_count: package.passage_count() as u32,
        }
    }

    pub fn readings(
        &self,
        kind: Option<SholawatKind>,
        jenis: Option<SholawatJenis>,
    ) -> Vec<SholawatReadingSummary> {
        self.inner
            .readings(kind.map(Into::into), jenis.map(Into::into))
            .into_iter()
            .map(SholawatReadingSummary::from)
            .collect()
    }

    pub fn search(&self, query: String) -> Vec<SholawatReadingSummary> {
        self.inner
            .search(&query)
            .into_iter()
            .map(SholawatReadingSummary::from)
            .collect()
    }

    pub fn readings_by_ids(&self, ids: Vec<String>) -> Vec<SholawatReadingSummary> {
        self.inner
            .readings_by_ids(&ids)
            .into_iter()
            .map(SholawatReadingSummary::from)
            .collect()
    }

    pub fn reading(&self, id: String) -> Option<SholawatReadingDetail> {
        self.inner.reading(&id).map(SholawatReadingDetail::from)
    }
}

/// Isian bacaan kustom buatan pengguna yang melewati validasi/pencarian Rust.
#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct SholawatCustomReadingInput {
    pub title: String,
    pub jenis: SholawatJenis,
    pub primary_text: String,
    pub latin: String,
    pub translation: String,
}

impl From<domain::SholawatCustomReading> for SholawatCustomReadingInput {
    fn from(value: domain::SholawatCustomReading) -> Self {
        Self {
            title: value.title,
            jenis: value.jenis.into(),
            primary_text: value.primary_text,
            latin: value.latin,
            translation: value.translation,
        }
    }
}

impl From<SholawatCustomReadingInput> for domain::SholawatCustomReading {
    fn from(value: SholawatCustomReadingInput) -> Self {
        Self {
            title: value.title,
            jenis: value.jenis.into(),
            primary_text: value.primary_text,
            latin: value.latin,
            translation: value.translation,
        }
    }
}

/// Satu paket konten Majmuk di manifest pusat.
#[derive(Debug, Clone, uniffi::Record)]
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

/// Manifest pusat paket konten Majmuk (format 1).
#[derive(Debug, Clone, uniffi::Record)]
pub struct MajmukManifest {
    pub format: u32,
    pub updated_at: String,
    pub packs: Vec<MajmukPackManifest>,
}

impl From<sholawat::MajmukPackManifest> for MajmukPackManifest {
    fn from(value: sholawat::MajmukPackManifest) -> Self {
        Self {
            id: value.id,
            title: value.title,
            kind: value.kind.into(),
            version: value.version,
            released_at: value.released_at,
            min_app_version: value.min_app_version,
            pack_url: value.pack_url,
            sha256: value.sha256,
            size_bytes: value.size_bytes,
            removed_ids: value.removed_ids,
        }
    }
}

impl From<sholawat::MajmukManifest> for MajmukManifest {
    fn from(value: sholawat::MajmukManifest) -> Self {
        Self {
            format: value.format,
            updated_at: value.updated_at,
            packs: value.packs.into_iter().map(Into::into).collect(),
        }
    }
}

/// Parse dan validasi manifest pusat paket konten Majmuk.
#[uniffi::export]
pub fn parse_majmuk_manifest(manifest_json: String) -> Result<MajmukManifest, DiqotError> {
    let manifest = sholawat::parse_majmuk_manifest(&manifest_json)?;
    Ok(manifest.into())
}

/// Gabungkan paket konten Majmuk lama dengan paket baru (Model B: tambah/update per id,
/// id lama dipertahankan kecuali tercantum di `removed_ids`). Paket lama opsional.
#[uniffi::export]
pub fn sholawat_merge_pack(
    old_package_json: Option<String>,
    new_package_json: String,
    kind: SholawatKind,
    removed_ids: Vec<String>,
) -> Result<String, DiqotError> {
    let merged = sholawat::merge_package_json(
        old_package_json.as_deref(),
        &new_package_json,
        kind.into(),
        &removed_ids,
    )?;
    Ok(merged)
}

/// Validasi + normalisasi bacaan kustom pengguna di `sholawat-engine`.
#[uniffi::export]
pub fn sholawat_normalize_custom_reading(
    input: SholawatCustomReadingInput,
) -> Result<SholawatCustomReadingInput, DiqotError> {
    let normalized = sholawat::normalize_custom_reading(
        &input.title,
        input.jenis.into(),
        &input.primary_text,
        &input.latin,
        &input.translation,
    )?;
    Ok(normalized.into())
}

/// Cocokkan query dengan bacaan kustom memakai normalisasi & sinonim katalog Rust.
#[uniffi::export]
pub fn sholawat_custom_reading_matches(query: String, input: SholawatCustomReadingInput) -> bool {
    let reading: domain::SholawatCustomReading = input.into();
    sholawat::custom_reading_matches_query(&query, &reading)
}
