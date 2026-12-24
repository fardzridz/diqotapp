use super::*;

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
