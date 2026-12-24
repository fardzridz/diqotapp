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
    let library = SholawatLibrary::from_json(&no_latin).expect("bait tanpa latin/terjemahan valid");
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
    assert!(package
        .readings
        .iter()
        .all(|reading| { reading.id.starts_with("tunggal-") || reading.id.starts_with("suluk-") }));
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

    let err = normalize_custom_reading("Judul", SholawatJenis::Arab, "   ", "", "").unwrap_err();
    assert!(err.to_string().contains("Teks Arab wajib diisi."));

    let err = normalize_custom_reading("Judul", SholawatJenis::Lokal, "   ", "", "").unwrap_err();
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
