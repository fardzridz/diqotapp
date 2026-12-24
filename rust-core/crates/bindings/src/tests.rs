use super::*;
use diqot_music_engine as music;

#[test]
fn exports_qibla_through_ffi_boundary() {
    let result = compute_qibla(-6.2088, 106.8456).expect("qibla Jakarta");
    assert!((result.bearing_degrees - 295.1517).abs() < 0.05);
    assert!((result.distance_km - 7920.14).abs() < 1.0);

    let err = compute_qibla(999.0, 0.0).unwrap_err();
    assert!(matches!(err, DiqotError::InvalidInput { .. }));
    assert!(matches!(
        compute_qibla(f64::NAN, 0.0).unwrap_err(),
        DiqotError::InvalidInput { .. }
    ));
}

#[test]
fn exports_calendar_through_ffi_boundary() {
    let info = calendar_day_info(2026, 12, 21).expect("day info");
    assert_eq!(
        info.hijri,
        CalendarHijriDate {
            year: 1448,
            month: 7,
            day: 12
        }
    );
    assert_eq!(info.weekday, CalendarWeekday::Monday);
    assert_eq!(info.pasaran, CalendarPasaran::Pahing);
    assert!(info.events.is_empty());

    assert_eq!(
        calendar_gregorian_to_hijri(2027, 1, 5).unwrap(),
        CalendarHijriDate {
            year: 1448,
            month: 7,
            day: 27
        }
    );
    assert_eq!(
        calendar_hijri_to_gregorian(1448, 10, 1).unwrap(),
        CalendarGregorianDate {
            year: 2027,
            month: 3,
            day: 9
        }
    );

    let grid = calendar_build_month(CalendarMonthMode::Hijri, 1448, 7, CalendarWeekday::Sunday)
        .expect("grid Hijriah");
    assert_eq!(grid.days.len(), 30);
    assert_eq!(grid.leading_blanks, 4);
    assert_eq!(
        grid.days[0].gregorian,
        CalendarGregorianDate {
            year: 2026,
            month: 12,
            day: 10
        }
    );
    assert_eq!(
        grid.days[26].hijri,
        CalendarHijriDate {
            year: 1448,
            month: 7,
            day: 27
        }
    );
    assert_eq!(grid.days[26].events.len(), 1);
    assert_eq!(grid.days[26].events[0].id, "isra-mikraj");
    assert_eq!(grid.days[26].events[0].kind, CalendarEventKind::Holiday);

    let gregorian = calendar_build_month(
        CalendarMonthMode::Gregorian,
        2026,
        12,
        CalendarWeekday::Sunday,
    )
    .expect("grid Masehi");
    assert_eq!(gregorian.days.len(), 31);
    assert_eq!(gregorian.leading_blanks, 2);

    let err = calendar_day_info(1800, 1, 1).unwrap_err();
    assert!(matches!(err, DiqotError::InvalidInput { .. }));
}

#[test]
fn exports_schedule_through_ffi_boundary() {
    let location = GeoPoint {
        latitude: -6.2088,
        longitude: 106.8456,
        elevation_m: 8.0,
        timezone: "Asia/Jakarta".to_string(),
    };
    let schedule =
        compute_prayer_schedule(location, "2026-12-18".to_string(), default_prayer_params())
            .expect("schedule");
    assert_eq!(schedule.times.len(), 8);
    assert_eq!(schedule.date_local, "2026-12-18");
    assert!(schedule.method_summary.contains("indonesia-20-18"));
    assert_eq!(schedule.time_standard, TimeStandard::LocalCivil);
    assert_eq!(schedule.times[0].display_hhmm, schedule.times[0].local_hhmm);
}

#[test]
fn exports_istiwak_standard_through_ffi_boundary() {
    let location = GeoPoint {
        latitude: -6.2088,
        longitude: 106.8456,
        elevation_m: 8.0,
        timezone: "Asia/Jakarta".to_string(),
    };
    let schedule = compute_prayer_schedule_with_standard(
        location,
        "2026-12-18".to_string(),
        default_prayer_params(),
        TimeStandard::Istiwak,
    )
    .expect("schedule");
    assert_eq!(schedule.time_standard, TimeStandard::Istiwak);
    assert_ne!(schedule.display_offset_seconds, 0);
    assert_ne!(schedule.times[0].display_hhmm, schedule.times[0].local_hhmm);
}

#[test]
fn maps_domain_error() {
    let location = GeoPoint {
        latitude: 999.0,
        longitude: 0.0,
        elevation_m: 0.0,
        timezone: "Asia/Jakarta".to_string(),
    };
    let err = compute_prayer_schedule(location, "2026-12-18".to_string(), default_prayer_params())
        .unwrap_err();
    assert!(matches!(err, DiqotError::InvalidInput { .. }));
}

#[test]
fn exposes_sholawat_library_through_ffi_boundary() {
    let json = include_str!(concat!(
        env!("CARGO_MANIFEST_DIR"),
        "/../../../content/majmuk/sholawat-lengkap.json"
    ));
    let library = SholawatLibrary::new(json.to_string()).expect("library sholawat");
    let info = library.package_info();
    assert_eq!(info.package_id, "buku-sholawat-id");
    assert_eq!(info.schema_version, 3);
    assert!(info.reading_count >= 274);

    let all = library.readings(None, None);
    assert_eq!(all.len() as u32, info.reading_count);
    assert!(all.iter().all(|reading| {
        reading.kind == SholawatKind::Sholawat
            && (reading.jenis == Some(SholawatJenis::Arab)
                || reading.jenis == Some(SholawatJenis::Suluk))
    }));

    let arab = library.readings(Some(SholawatKind::Sholawat), Some(SholawatJenis::Arab));
    assert_eq!(arab.len(), 256);
    let suluk = library.readings(Some(SholawatKind::Sholawat), Some(SholawatJenis::Suluk));
    assert_eq!(suluk.len(), 18);
    assert!(library
        .readings(Some(SholawatKind::KitabMaulid), None)
        .is_empty());

    let hits = library.search("addinu lana".to_string());
    assert_eq!(
        hits.first().map(|hit| hit.id.as_str()),
        Some("tunggal-addinu-lana")
    );

    let detail = library
        .reading("tunggal-addinu-lana".to_string())
        .expect("detail bacaan");
    assert_eq!(detail.sections.len(), 1);
    assert_eq!(detail.sections[0].bait[0].number, 1);
    assert!(!detail.sections[0].bait[0].shadr.is_empty());
    assert!(detail.sections[0].bait[0].translation.contains("hak"));
    assert_eq!(detail.verification, SholawatVerificationStatus::Draft);

    let paired_reading = library
        .reading("tunggal-adimis-sholata-alal-habib".to_string())
        .expect("detail Adimish Sholata");
    let paired = &paired_reading.sections[0].bait[0];
    assert_eq!(paired.number, 1);
    assert!(!paired.shadr.is_empty());
    assert!(!paired.ajuz.is_empty());

    let ordered = library.readings_by_ids(vec![
        "tunggal-ya-nabi-salam-alaika".to_string(),
        "tidak-ada".to_string(),
        "suluk-adimishsholata-alal-habib".to_string(),
    ]);
    assert_eq!(ordered.len(), 2);
    assert_eq!(ordered[0].kind, SholawatKind::Sholawat);
    assert_eq!(ordered[0].jenis, Some(SholawatJenis::Arab));
    assert_eq!(ordered[1].kind, SholawatKind::Sholawat);
    assert_eq!(ordered[1].jenis, Some(SholawatJenis::Suluk));
    assert!(library.reading("tidak-ada".to_string()).is_none());
}

fn majmuk_pack_json(package_id: &str, version: &str, kind: &str, items: &[(&str, &str)]) -> String {
    let readings = items
            .iter()
            .map(|(id, title)| {
                format!(
                    r#"{{"id":"{id}","title":"{title}","arabicTitle":"عنوان","kind":"{kind}","summary":"Ringkasan","author":"Penulis","source":"Sumber","attribution":"Atribusi","license":"CC0","verification":"draft","tags":[],"sections":[{{"title":"Bagian","bait":[{{"number":1,"shadr":"نص","latin":"teks","translation":"arti"}}]}}]}}"#
                )
            })
            .collect::<Vec<_>>()
            .join(",");
    format!(
        r#"{{"schemaVersion":3,"packageId":"{package_id}","packageVersion":"{version}","title":"Paket Uji","locale":"id-ID","updatedAt":"2026-12-23","notes":"uji","readings":[{readings}]}}"#
    )
}

#[test]
fn parses_majmuk_manifest_and_merges_packs_through_ffi_boundary() {
    let sha = "b".repeat(64);
    let manifest_json = format!(
        r#"{{"format":1,"module":"majmuk","updatedAt":"2026-12-23","packs":[{{"id":"rotib","title":"Rotib","kind":"rotib","version":"1.1.0","releasedAt":"2026-12-23","minAppVersion":"0.2.0","packUrl":"https://example.com/majmuk/rotib.json","sha256":"{sha}","sizeBytes":2048,"removedIds":["rotib-lama"]}}]}}"#
    );
    let manifest = parse_majmuk_manifest(manifest_json).expect("manifest Majmuk valid");
    assert_eq!(manifest.format, 1);
    assert_eq!(manifest.packs.len(), 1);
    let pack = &manifest.packs[0];
    assert_eq!(pack.id, "rotib");
    assert_eq!(pack.kind, SholawatKind::Rotib);
    assert_eq!(pack.version, "1.1.0");
    assert_eq!(pack.removed_ids, vec!["rotib-lama".to_string()]);
    assert!(matches!(
        parse_majmuk_manifest("{ bukan json".to_string()),
        Err(DiqotError::InvalidContent { .. })
    ));

    let old = majmuk_pack_json("rotib", "1.0.0", "rotib", &[("rotib-a", "Rotib A")]);
    let new = majmuk_pack_json("rotib", "1.1.0", "rotib", &[("rotib-b", "Rotib B")]);
    let merged = sholawat_merge_pack(Some(old.clone()), new.clone(), SholawatKind::Rotib, vec![])
        .expect("merge sukses");
    let library = SholawatLibrary::new(merged).expect("hasil merge bisa dibuka");
    let all = library.readings(Some(SholawatKind::Rotib), None);
    let ids: Vec<&str> = all.iter().map(|reading| reading.id.as_str()).collect();
    assert_eq!(ids, vec!["rotib-a", "rotib-b"]);
    assert_eq!(library.package_info().package_version, "1.1.0");

    let removed = sholawat_merge_pack(
        Some(old),
        new,
        SholawatKind::Rotib,
        vec!["rotib-a".to_string()],
    )
    .expect("merge dengan removedIds");
    let library = SholawatLibrary::new(removed).expect("bisa dibuka");
    let remaining: Vec<String> = library
        .readings(Some(SholawatKind::Rotib), None)
        .into_iter()
        .map(|reading| reading.id)
        .collect();
    assert_eq!(remaining, vec!["rotib-b".to_string()]);
}

#[test]
fn rejects_invalid_sholawat_package_through_ffi_boundary() {
    let result = SholawatLibrary::new("{ bukan json".to_string());
    match result {
        Ok(_) => panic!("paket tidak valid seharusnya ditolak"),
        Err(DiqotError::InvalidContent { reason }) => {
            assert!(!reason.is_empty());
        }
        Err(other) => panic!("varian error tidak terduga: {other:?}"),
    }
}

#[test]
fn exports_custom_reading_validation_and_search_through_ffi_boundary() {
    let input = SholawatCustomReadingInput {
        title: "  Sholawat Pagi  ".to_string(),
        jenis: SholawatJenis::Arab,
        primary_text: "  اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ  ".to_string(),
        latin: "  Allahumma shalli 'ala Muhammad  ".to_string(),
        translation: "  Ya Allah limpahkan sholawat  ".to_string(),
    };
    let clean = sholawat_normalize_custom_reading(input).expect("normalisasi bacaan kustom");
    assert_eq!(clean.title, "Sholawat Pagi");
    assert_eq!(clean.primary_text, "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ");
    assert_eq!(clean.latin, "Allahumma shalli 'ala Muhammad");
    assert_eq!(clean.translation, "Ya Allah limpahkan sholawat");

    assert!(sholawat_custom_reading_matches(
        "salawat".to_string(),
        clean.clone()
    ));
    assert!(sholawat_custom_reading_matches(
        "اللهم صل علي محمد".to_string(),
        clean.clone()
    ));
    assert!(sholawat_custom_reading_matches(
        "limpahkan".to_string(),
        clean.clone()
    ));
    assert!(!sholawat_custom_reading_matches(
        "tidakada".to_string(),
        clean.clone()
    ));

    let blank_title = SholawatCustomReadingInput {
        title: "   ".to_string(),
        ..clean
    };
    let err = sholawat_normalize_custom_reading(blank_title).unwrap_err();
    match err {
        DiqotError::InvalidContent { reason } => {
            assert!(reason.contains("Judul sholawat wajib diisi."));
        }
        other => panic!("varian error tidak terduga: {other:?}"),
    }

    let non_arab = SholawatCustomReadingInput {
        title: "Lirik".to_string(),
        jenis: SholawatJenis::Lokal,
        primary_text: "Teks lokal".to_string(),
        latin: "harus dibuang".to_string(),
        translation: "arti".to_string(),
    };
    let clean_non_arab =
        sholawat_normalize_custom_reading(non_arab).expect("normalisasi bacaan lokal");
    assert!(clean_non_arab.latin.is_empty());
    assert_eq!(clean_non_arab.primary_text, "Teks lokal");
}

#[test]
fn exports_music_search_and_player_parsing_through_ffi_boundary() {
    let search_json = r#"{
          "contents": { "sectionListRenderer": { "contents": [ { "musicShelfRenderer": { "contents": [
            { "musicResponsiveListItemRenderer": {
              "playlistItemData": { "videoId": "abc" },
              "thumbnail": { "musicThumbnailRenderer": { "thumbnail": { "thumbnails": [
                { "url": "https://img.example/big.jpg", "width": 544, "height": 544 }
              ] } } },
              "flexColumns": [
                { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Judul" } ] } } },
                { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [
                  { "text": "Artis" }, { "text": " • " }, { "text": "Album" }, { "text": " • " }, { "text": "3:20" }
                ] } } }
              ]
            } }
          ] } } ] } }
        }"#;
    let songs = music_parse_search_response(search_json.to_string()).expect("pencarian");
    assert_eq!(songs.len(), 1);
    assert_eq!(songs[0].video_id, "abc");
    assert_eq!(songs[0].title, "Judul");
    assert_eq!(songs[0].artists, vec!["Artis".to_string()]);
    assert_eq!(songs[0].duration_seconds, 200);
    assert_eq!(songs[0].thumbnail_url, "https://img.example/big.jpg");

    let player_json = r#"{
          "playabilityStatus": { "status": "OK" },
          "videoDetails": { "videoId": "abc", "title": "Judul", "author": "Artis", "lengthSeconds": "200" },
          "streamingData": { "adaptiveFormats": [
            { "itag": 140, "mimeType": "audio/mp4; codecs=\"mp4a.40.2\"", "bitrate": 129748, "audioSampleRate": "44100", "audioChannels": 2, "url": "https://rr1.googlevideo.com/videoplayback?expire=1798000200" },
            { "itag": 251, "mimeType": "audio/webm; codecs=\"opus\"", "bitrate": 160000, "audioSampleRate": "48000", "audioChannels": 2, "url": "https://rr1.googlevideo.com/videoplayback?expire=1798000100" },
            { "itag": 141, "mimeType": "audio/mp4; codecs=\"mp4a.40.2\"", "bitrate": 256000, "audioSampleRate": "44100", "audioChannels": 2, "url": "https://rr1.googlevideo.com/videoplayback?expire=1798000300" }
          ] }
        }"#;
    let player = music_parse_player_response(player_json.to_string()).expect("pemutar");
    assert_eq!(player.video_id, "abc");
    assert_eq!(player.title, "Judul");
    assert_eq!(player.author, "Artis");
    assert_eq!(player.duration_seconds, 200);
    assert_eq!(player.audio_formats.len(), 3);
    assert_eq!(
        player.audio_formats[0].expires_at_epoch_seconds,
        1_798_000_200
    );

    assert_eq!(
        music_select_audio_format(player.audio_formats.clone(), MusicAudioTier::Sedang)
            .map(|format| format.itag),
        Some(140)
    );
    assert_eq!(
        music_select_audio_format(player.audio_formats.clone(), MusicAudioTier::Tinggi)
            .map(|format| format.itag),
        Some(141)
    );
    assert_eq!(
        music_select_audio_format(player.audio_formats, MusicAudioTier::Hemat)
            .map(|format| format.itag),
        Some(140)
    );

    assert!(matches!(
        music_parse_search_response("{ bukan json".to_string()).unwrap_err(),
        DiqotError::InvalidContent { .. }
    ));
    let unavailable = r#"{"playabilityStatus":{"status":"LOGIN_REQUIRED","reason":"Perlu masuk"}}"#;
    assert!(matches!(
        music_parse_player_response(unavailable.to_string()).unwrap_err(),
        DiqotError::Unsupported { .. }
    ));
}

#[test]
fn radio_excludes_the_seed_queue_and_history_at_the_ffi_boundary() {
    let response = r#"{"contents":[
        {"playlistPanelVideoRenderer":{"videoId":"seed","title":{"simpleText":"Awal"}}},
        {"playlistPanelVideoRenderer":{"videoId":"played","title":{"simpleText":"Lama"}}},
        {"playlistPanelVideoRenderer":{"videoId":"b","title":{"simpleText":"Baru"}}},
        {"playlistPanelVideoRenderer":{"videoId":"queued","title":{"simpleText":"Antre"}}},
        {"playlistPanelVideoRenderer":{"videoId":"b","title":{"simpleText":"Duplikat"}}},
        {"playlistPanelVideoRenderer":{"videoId":"../x","title":{"simpleText":"Invalid"}}}
    ]}"#;
    let songs = music_recommendations(
        response.into(),
        "seed".into(),
        vec!["queued".into()],
        vec!["played".into()],
    )
    .unwrap();
    assert_eq!(songs.len(), 1);
    assert_eq!(songs[0].video_id, "b");
    assert!(music_recommendations("[".into(), "seed".into(), vec![], vec![]).is_err());
}

#[test]
fn exports_music_module_pack_and_queue_through_ffi_boundary() {
    let manifest_json = r#"{
          "format": 1,
          "version": "1.0.0",
          "packUrl": "https://example.com/music-module.json",
          "sha256": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
          "sizeBytes": 2048
        }"#;
    let manifest = music_parse_module_manifest(manifest_json.to_string()).expect("manifest");
    assert_eq!(manifest.version, "1.0.0");
    assert_eq!(manifest.size_bytes, 2048);

    let pack_json = r#"{
          "format": 1,
          "moduleId": "music",
          "version": "1.0.0",
          "releasedAt": "2026-12-23",
          "minAppVersion": "0.2.0",
          "youtubeMusic": {
            "clientName": 67,
            "clientVersion": "1.20260707.12.00",
            "userAgent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64)",
            "visitorData": "visitor-1"
          },
          "home": { "queries": ["Lagu populer Indonesia"] },
          "flags": { "offline_download": true }
        }"#;
    let pack = music_validate_pack(pack_json.to_string()).expect("paket modul");
    assert_eq!(pack.module_id, "music");
    assert_eq!(pack.youtube_music.client_name, 67);
    assert_eq!(
        pack.youtube_music.visitor_data.as_deref(),
        Some("visitor-1")
    );
    assert_eq!(
        pack.home.queries,
        vec!["Lagu populer Indonesia".to_string()]
    );
    assert_eq!(pack.flags.get("offline_download"), Some(&true));

    assert!(matches!(
        music_validate_pack("{}".to_string()).unwrap_err(),
        DiqotError::InvalidContent { .. }
    ));

    assert_eq!(music_shuffle_order(5, 7), music::shuffle_order(5, 7));
    assert_eq!(
        music_queue_next_index(4, 5, MusicRepeatMode::Off, true),
        None
    );
    assert_eq!(
        music_queue_next_index(4, 5, MusicRepeatMode::All, true),
        Some(0)
    );
    assert_eq!(
        music_queue_next_index(2, 5, MusicRepeatMode::One, true),
        Some(2)
    );
    assert_eq!(music_queue_prev_index(0, 5, MusicRepeatMode::All), Some(4));
    assert_eq!(music_queue_prev_index(0, 5, MusicRepeatMode::Off), Some(0));
}

#[test]
fn falak_profile_crosses_ffi_with_second_precision() {
    let falak = prayer_presets()
        .into_iter()
        .find(|p| p.method_id == "falak-19.8-17.8")
        .unwrap();
    assert_eq!(falak.dhuha_angle, Some(4.5));
    assert_eq!(falak.sunrise_angle, 0.808);
    assert!(falak.falak_dip && !falak.altitude_correction);
    let geo = GeoPoint {
        latitude: -6.2088,
        longitude: 106.8456,
        elevation_m: 8.0,
        timezone: "Asia/Jakarta".into(),
    };
    let date = "2026-12-18".to_string();
    assert!(falak.falak_table);
    let other = compute_prayer_schedule(geo, date, falak).unwrap();
    assert_eq!(other.times[4].local_hhmmss, "11:52:29");
    assert_eq!(other.times[3].local_hhmmss, "06:00:55");
    assert_eq!(
        other.times[1].epoch_seconds - other.times[0].epoch_seconds,
        600
    );
}
