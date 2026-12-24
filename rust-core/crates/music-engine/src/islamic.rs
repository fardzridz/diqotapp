//! Penyaring konten Islami untuk beranda Alhan.
//!
//! Pencarian biasa tetap bebas; filter ini hanya dipakai beranda agar bagian yang tampil
//! benar-benar bertema Islami (sholawat, nasyid, murottal, doa, dzikir, dsb.).

use crate::search::SearchSong;

/// Frasa/istilah yang cukup khas konten Islami (dicocokkan pada teks huruf kecil).
const PHRASES: &[&str] = &[
    "maher zain",
    "sami yusuf",
    "ahmed bukhatir",
    "muhammad al muqit",
    "haddad alwi",
    "nasida ria",
    "wali songo",
    "lil'alameen",
    "lil’alameen",
    "qur'an",
    "qur’an",
    "al-qur'an",
    "al-qur’an",
    "alquran",
    "al quran",
    "asma'un",
    "asma’un",
    "aisyah istri rasulullah",
    "ya asyiqol musthofa",
    "ya rosuulalloh",
    "yaa rosuulalloh",
    "ya rasulullah",
    "ya nabi",
    "ya rasul",
    "allahu akbar",
    "la ilaha illallah",
    "ummi tsumma ummi",
];

/// Awalan kata yang menandai tema Islami (token dicocokkan dengan `starts_with`).
const PREFIX_STEMS: &[&str] = &[
    "islam",
    "sholawat",
    "shalawat",
    "salawat",
    "murottal",
    "murattal",
    "tilawah",
    "dzikir",
    "zikir",
    "istighfar",
    "istigfar",
    "tasbih",
    "tahlil",
    "ramadhan",
    "ramadan",
    "hijrah",
    "hijab",
    "jilbab",
    "santri",
    "pesantren",
    "ustadz",
    "ustaz",
    "taubat",
    "tobat",
    "jannah",
    "akhirat",
    "sakinah",
    "mawaddah",
    "barokah",
    "berkah",
    "rahmat",
    "rahmatun",
    "rohman",
    "rohim",
    "rahman",
    "rahim",
    "mustofa",
    "musthofa",
    "fatimah",
    "khodijah",
    "maryam",
    "aisyah",
    "hafiz",
    "qoriah",
    "qalbi",
    "madinah",
    "makkah",
    "mekkah",
    "mawlaya",
    "sajadah",
    "sujud",
    "tahajud",
    "puasa",
    "qurban",
    "kurban",
    "zakat",
    "sedekah",
    "maulid",
    "maulud",
    "mawlid",
    "milad",
    "barzanji",
    "burdah",
    "nariyah",
    "badar",
    "jibril",
    "malaikat",
    "qiyamah",
    "qiyamat",
    "kiamat",
    "sirat",
    "shirot",
    "sabyan",
    "opick",
    "qasidah",
    "qasida",
    "kasidah",
    "insyaallah",
    "inshaallah",
    "masyaallah",
    "mashallah",
    "subhanallah",
    "subhanalloh",
    "alhamdulillah",
    "astaghfirullah",
    "astaghfirulloh",
    "bismillah",
    "barakallah",
    "jazakallah",
    "baitullah",
    "muslim",
    "mukmin",
    "taqwa",
    "takwa",
    "tawakkal",
    "tawakal",
    "khalifah",
    "ulama",
    "syaikh",
    "syekh",
    "sheikh",
    "dakwah",
    "hidayah",
    "ampunan",
    "azab",
    "kubur",
    "barzah",
    "firdaus",
    "jahanam",
    "jahannam",
    "pahala",
    "ratib",
    "wirid",
    "hizib",
    "manaqib",
    "rajaban",
    "syaban",
    "lailatul",
    "tarawih",
    "taraweh",
    "sahur",
    "iftar",
    "akikah",
    "aqiqah",
    "walimah",
    "rezeki",
    "rizeqi",
    "rejeki",
    "tadabbur",
    "tahfiz",
    "tahfidz",
    "akhlak",
    "akidah",
    "aqidah",
    "tauhid",
    "tawhid",
    "fikih",
    "fiqih",
    "ibadah",
    "azan",
    "adzan",
    "iqamah",
    "sholat",
    "shalat",
    "salat",
    "umrah",
    "umroh",
    "wudhu",
    "wudu",
    "tayamum",
    "tahmid",
    "takbir",
    "talbiyah",
    "tawaf",
    "mihrab",
    "masjid",
    "musala",
    "musholla",
    "surau",
    "langgar",
    "habaib",
    "khatib",
    "muazin",
    "mursyid",
    "tarekat",
    "thariqah",
    "tasawuf",
    "mahabbah",
    "muhasabah",
    "muslimah",
    "mukminah",
    "muslimin",
    "mukminin",
    "anbiya",
    "ambiya",
    "auliya",
    "yaumul",
    "hisab",
    "mizan",
    "sunnah",
    "sunah",
    "hadits",
    "hadis",
    "tafsir",
    "sirah",
    "rasul",
    "rosul",
    "rosuul",
    "muhammad",
    "mohammad",
    "allah",
    "alloh",
    "rabb",
    "rabbi",
    "robbi",
    "doakan",
    "doaku",
    "doamu",
    "doanya",
    "berdoa",
    "mendoa",
    "jumat",
    "jamaah",
    "jama'ah",
    "jama’ah",
    "berjamaah",
    "nabiku",
    "nabimu",
    "nabinya",
    "qori",
    "assalamualaikum",
    "assalamu",
];

/// Kata pendek yang hanya cocok persis sebagai token.
const EXACT_WORDS: &[&str] = &["doa", "nabi", "yasin"];

/// True bila teks (judul + artis) bertema Islami.
pub fn is_islamic_text(text: &str) -> bool {
    let lower = text.to_lowercase();
    if lower.chars().any(is_arabic_letter) {
        return true;
    }
    let normalized = lower.split_whitespace().collect::<Vec<_>>().join(" ");
    let padded = format!(" {normalized} ");
    if PHRASES.iter().any(|phrase| padded.contains(phrase)) {
        return true;
    }
    for raw_token in lower.split(|ch: char| !ch.is_alphanumeric()) {
        if raw_token.is_empty() {
            continue;
        }
        if EXACT_WORDS.contains(&raw_token) {
            return true;
        }
        if PREFIX_STEMS
            .iter()
            .any(|stem| raw_token.starts_with(stem))
        {
            return true;
        }
    }
    false
}

fn is_arabic_letter(ch: char) -> bool {
    matches!(
        ch as u32,
        0x0600..=0x06FF | 0x0750..=0x077F | 0x08A0..=0x08FF | 0xFB50..=0xFDFF | 0xFE70..=0xFEFF
    )
}

/// Saring daftar lagu: hanya pertahankan yang judul atau artisnya lolos filter Islami.
pub fn filter_islamic_songs(songs: &[SearchSong]) -> Vec<SearchSong> {
    songs
        .iter()
        .filter(|song| {
            let text = format!("{} {}", song.title, song.artists.join(" "));
            is_islamic_text(&text)
        })
        .cloned()
        .collect()
}

#[cfg(test)]
mod tests {
    use super::*;

    fn song(id: &str, title: &str, artist: &str) -> SearchSong {
        SearchSong {
            video_id: id.to_string(),
            title: title.to_string(),
            artists: vec![artist.to_string()],
            duration_seconds: 240,
            thumbnail_url: String::new(),
        }
    }

    #[test]
    fn accepts_clearly_islamic_titles_and_artists() {
        for (title, artist) in [
            ("Sholawat Jibril Pembuka Pintu Rezeki", "Latahzan"),
            ("Rahmatun Lil'Alameen", "Maher Zain"),
            ("Qalbi Fil Madinah", "Maher Zain & Harris J"),
            ("Murottal Al Quran Surah at Taghabun", "Wafiq Azizah"),
            ("Doa Untuk Ibu", "Artis"),
            ("Dzikir Pagi", "Muzammil Hasballah"),
            ("Kisah Sang Rosul", "Fitriana Kamila"),
            ("Aisyah Istri Rasulullah", "Sabyan"),
            ("Rohman Ya Rohman", "Nissa Sabyan"),
            ("Wali Songo", "Ning Umi Laila"),
            ("Bismillah Cinta", "Ungu & Lesti"),
            ("إليـك أشكو", "Mansour Alkhulaifi"),
            ("Untukmu", "Opick"),
            ("Supplication", "Sami Yusuf"),
            ("Ya Rosuulalloh", "Habib Syech"),
        ] {
            assert!(
                is_islamic_text(&format!("{title} {artist}")),
                "harus lolos: {title} — {artist}"
            );
        }
    }

    #[test]
    fn rejects_general_music() {
        for (title, artist) in [
            ("Dunia Yang Nanti", "Raim Laode"),
            ("Stuck", "LANY"),
            ("Dahlia", "Maman Fvndy"),
            ("Kekasih Impian", "Natta Reza"),
            ("Padang Bulan", "Adella Girls"),
            ("Selimut Putih", "Ernawati"),
            ("Perceraian Lara (Live)", "Maulana Ardiansyah"),
            ("Cinta Dibalas Dusta", "Luvia Band"),
            ("Terbelah Jadi Dua", "Bruxo"),
            ("Durung Ikhlas", "Zein Team"),
            ("BEDO AMIN", "Northsle"),
            ("KebesaranMU", "ST12"),
            ("Wahdana", "Fauzana"),
            ("Hannah Montana", "Rex Orange County"),
            ("Nyawa Hidupku", "DONNIE SIBARANI"),
        ] {
            assert!(
                !is_islamic_text(&format!("{title} {artist}")),
                "tidak boleh lolos: {title} — {artist}"
            );
        }
    }

    #[test]
    fn filters_songs_in_original_order() {
        let songs = vec![
            song("a", "Dunia Yang Nanti", "Raim Laode"),
            song("b", "Sholawat Badar", "Habib Syech"),
            song("c", "Stuck", "LANY"),
            song("d", "Qalbi Fil Madinah", "Maher Zain"),
            song("e", "Rahmatun Lil'Alameen", "Maher Zain"),
        ];
        let filtered = filter_islamic_songs(&songs);
        let ids: Vec<&str> = filtered.iter().map(|s| s.video_id.as_str()).collect();
        assert_eq!(ids, vec!["b", "d", "e"]);
    }
}
