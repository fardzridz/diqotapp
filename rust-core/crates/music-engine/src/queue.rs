//! Logika antrean murni: acak deterministik, indeks berikutnya/sebelumnya,
//! dan perilaku mode ulang. Posisi antrean tetap dipegang pemanggil (Kotlin).

/// Mode pengulangan pemutar.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum RepeatMode {
    Off,
    All,
    One,
}

/// Filter tampilan antrean (semua / belum diputar / sudah diputar).
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum QueueFilter {
    All,
    Upcoming,
    Played,
}

/// Tujuan pemindahan lagu terpilih di antrean.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum QueueMove {
    /// Sisipkan tepat setelah lagu yang sedang diputar.
    Next,
    /// Pindahkan ke akhir antrean.
    End,
}

/// Indeks asli item antrean yang lolos [QueueFilter].
///
/// `played[i]` menandai lagu pada indeks `i` sudah diputar; `current_index` (bila valid)
/// selalu dianggap sudah diputar karena sedang berjalan. Urutan indeks dipertahankan.
pub fn queue_filter_indices(played: &[bool], current_index: i64, filter: QueueFilter) -> Vec<u32> {
    let len = played.len();
    if len == 0 {
        return Vec::new();
    }
    let current = if current_index >= 0 && (current_index as usize) < len {
        Some(current_index as usize)
    } else {
        None
    };
    let mut out = Vec::new();
    for (index, was_played) in played.iter().enumerate() {
        let keep = match filter {
            QueueFilter::All => true,
            QueueFilter::Played => *was_played || Some(index) == current,
            QueueFilter::Upcoming => !*was_played && Some(index) != current,
        };
        if keep {
            out.push(index as u32);
        }
    }
    out
}

fn clean_ids(ids: &[String]) -> Vec<String> {
    let mut out: Vec<String> = Vec::new();
    for id in ids {
        let trimmed = id.trim();
        if !trimmed.is_empty() && !out.iter().any(|existing| existing == trimmed) {
            out.push(trimmed.to_string());
        }
    }
    out
}

/// Antrian berisi metadata saja. Hanya item di start_index yang perlu dibuka saat mulai.
#[derive(Debug, PartialEq, Eq)]
pub struct QueueStart {
    pub ids: Vec<String>,
    pub start_index: u32,
}

pub fn queue_start(ids: &[String], requested: u32) -> Option<QueueStart> {
    let target = ids.get(requested as usize)?.trim();
    let ids = clean_ids(ids);
    let start_index = ids.iter().position(|id| id == target)? as u32;
    Some(QueueStart { ids, start_index })
}

/// Sisipkan satu lagu dari luar antrean atau pindahkan entri yang sudah ada.
/// Indeks tujuan dihitung sesudah mengeluarkan entri lama, sesuai moveMediaItem.
pub fn queue_insert_index(
    ids: &[String],
    current: Option<&str>,
    song: &str,
    mode: QueueMove,
) -> Option<u32> {
    if song.trim().is_empty() || Some(song) == current {
        return None;
    }
    let mut rest = ids.iter().filter(|id| id.as_str() != song);
    let index = match mode {
        QueueMove::Next => current
            .and_then(|active| rest.position(|id| id == active))
            .map_or(0, |pos| pos + 1),
        QueueMove::End => rest.count(),
    };
    Some(index as u32)
}

/// Pindahkan lagu terpilih di antrean ke setelah lagu aktif ([QueueMove::Next]) atau ke akhir
/// ([QueueMove::End]). Lagu aktif tidak ikut dipindahkan; ID tidak dikenal diabaikan.
/// Urutan relatif lagu lain dan lagu terpilih dipertahankan, duplikat dibuang.
pub fn queue_reorder(
    ids: &[String],
    current_id: Option<&str>,
    selected_ids: &[String],
    mode: QueueMove,
) -> Vec<String> {
    let clean = clean_ids(ids);
    if clean.is_empty() {
        return clean;
    }
    let current = current_id.map(str::trim).filter(|id| !id.is_empty());
    let mut selected: Vec<String> = {
        let mut set: Vec<String> = clean_ids(selected_ids)
            .into_iter()
            .filter(|id| clean.iter().any(|existing| existing == id))
            .filter(|id| Some(id.as_str()) != current)
            .collect();
        set.sort_by_key(|id| clean.iter().position(|existing| existing == id));
        set
    };
    if selected.is_empty() {
        return clean;
    }
    let is_selected = |id: &str| selected.iter().any(|item| item == id);
    let rest: Vec<String> = clean
        .iter()
        .filter(|id| !is_selected(id))
        .cloned()
        .collect();
    match mode {
        QueueMove::Next => {
            let Some(current) = current else {
                selected.extend(rest);
                return selected;
            };
            if let Some(pos) = rest.iter().position(|id| id == current) {
                let mut out = Vec::with_capacity(clean.len());
                out.extend(rest[..=pos].iter().cloned());
                out.append(&mut selected);
                out.extend(rest[pos + 1..].iter().cloned());
                out
            } else {
                selected.extend(rest);
                selected
            }
        }
        QueueMove::End => {
            let mut out = rest;
            out.append(&mut selected);
            out
        }
    }
}

/// Keluarkan lagu terpilih dari antrean; ID lain dipertahankan berurutan.
pub fn queue_remove(ids: &[String], selected_ids: &[String]) -> Vec<String> {
    let selected = clean_ids(selected_ids);
    clean_ids(ids)
        .into_iter()
        .filter(|id| !selected.iter().any(|item| item == id))
        .collect()
}

/// Urutan indeks acak deterministik untuk [len] item dengan [seed] yang sama.
pub fn shuffle_order(len: u32, seed: u64) -> Vec<u32> {
    let length = len as usize;
    let mut order: Vec<u32> = (0..len).collect();
    if length < 2 {
        return order;
    }
    // xorshift64*; seed 0 dihindari dengan konstanta agar state tidak pernah nol.
    let mut state = seed ^ 0x9E37_79B9_7F4A_7C15;
    let mut next = || {
        state ^= state >> 12;
        state ^= state << 25;
        state ^= state >> 27;
        state.wrapping_mul(0x2545_F491_4F6C_DD1D)
    };
    for i in (1..length).rev() {
        let j = (next() % (i as u64 + 1)) as usize;
        order.swap(i, j);
    }
    order
}

/// Indeks berikutnya pada antrean sepanjang [len].
///
/// - `current_index < 0` (belum ada lagu) → `Some(0)`.
/// - `auto_advance = true` + [`RepeatMode::One`] → ulangi lagu saat ini.
/// - Di akhir antrean: [`RepeatMode::All`] membungkus ke `0`, selain itu `None`.
pub fn queue_next_index(
    current_index: i64,
    len: u32,
    repeat: RepeatMode,
    auto_advance: bool,
) -> Option<u32> {
    if len == 0 {
        return None;
    }
    if current_index < 0 {
        return Some(0);
    }
    let current = (current_index as u64).min(u64::from(len) - 1) as u32;
    if auto_advance && repeat == RepeatMode::One {
        return Some(current);
    }
    if current < len - 1 {
        Some(current + 1)
    } else if repeat == RepeatMode::All {
        Some(0)
    } else {
        None
    }
}

/// Indeks sebelumnya pada antrean sepanjang [len].
///
/// Di indeks 0: [`RepeatMode::All`] membungkus ke item terakhir; mode lain tetap `Some(0)`.
pub fn queue_prev_index(current_index: i64, len: u32, repeat: RepeatMode) -> Option<u32> {
    if len == 0 {
        return None;
    }
    if current_index < 0 {
        return Some(0);
    }
    let current = (current_index as u64).min(u64::from(len) - 1) as u32;
    if current > 0 {
        return Some(current - 1);
    }
    if repeat == RepeatMode::All {
        Some(len - 1)
    } else {
        Some(0)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn start_keeps_selected_song_when_earlier_entries_repeat() {
        let ids = ["a", "a", " ", "b", "c"].map(String::from);
        let plan = queue_start(&ids, 3).unwrap();
        assert_eq!(plan.ids, ["a", "b", "c"]);
        assert_eq!(plan.start_index, 1);
        assert_eq!(queue_start(&ids, 1).unwrap().start_index, 0);
        assert!(queue_start(&ids, 2).is_none());
        assert!(queue_start(&[], 0).is_none());
    }

    #[test]
    fn insert_or_move_does_not_duplicate_or_replace_active_song() {
        let ids = ["a", "b", "c", "d"].map(String::from);
        let next = |song| queue_insert_index(&ids, Some("b"), song, QueueMove::Next);
        assert_eq!(next("x"), Some(2));
        assert_eq!(next("a"), Some(1));
        assert_eq!(next("d"), Some(2));
        assert_eq!(next("b"), None);
        assert_eq!(next(" "), None);
        assert_eq!(queue_insert_index(&ids, Some("b"), "a", QueueMove::End), Some(3));
        assert_eq!(queue_insert_index(&ids, Some("b"), "x", QueueMove::End), Some(4));
        assert_eq!(queue_insert_index(&[], None, "x", QueueMove::Next), Some(0));
    }

    #[test]
    fn shuffle_order_is_deterministic_permutation() {
        let first = shuffle_order(10, 42);
        let second = shuffle_order(10, 42);
        let other_seed = shuffle_order(10, 43);
        assert_eq!(first, second);
        assert_ne!(first, other_seed);

        let mut sorted = first.clone();
        sorted.sort_unstable();
        assert_eq!(sorted, (0..10).collect::<Vec<u32>>());
        assert_eq!(shuffle_order(0, 1), Vec::<u32>::new());
        assert_eq!(shuffle_order(1, 1), vec![0]);
    }

    #[test]
    fn next_index_handles_bounds_and_repeat_modes() {
        assert_eq!(queue_next_index(-1, 3, RepeatMode::Off, false), Some(0));
        assert_eq!(queue_next_index(0, 0, RepeatMode::All, true), None);
        assert_eq!(queue_next_index(0, 3, RepeatMode::Off, false), Some(1));
        assert_eq!(queue_next_index(2, 3, RepeatMode::Off, true), None);
        assert_eq!(queue_next_index(2, 3, RepeatMode::All, true), Some(0));
        assert_eq!(queue_next_index(1, 3, RepeatMode::One, true), Some(1));
        // Tombol next manual mengabaikan RepeatMode::One di tengah antrean.
        assert_eq!(queue_next_index(1, 3, RepeatMode::One, false), Some(2));
        assert_eq!(queue_next_index(2, 3, RepeatMode::One, false), None);
        // Indeks di luar batas dijepit ke item terakhir.
        assert_eq!(queue_next_index(99, 3, RepeatMode::All, false), Some(0));
    }

    #[test]
    fn filter_indices_split_played_and_upcoming() {
        let played = vec![true, false, true, false];
        assert_eq!(
            queue_filter_indices(&played, 1, QueueFilter::All),
            vec![0, 1, 2, 3]
        );
        assert_eq!(
            queue_filter_indices(&played, 1, QueueFilter::Played),
            vec![0, 1, 2]
        );
        assert_eq!(
            queue_filter_indices(&played, 1, QueueFilter::Upcoming),
            vec![3]
        );
        assert_eq!(
            queue_filter_indices(&played, -1, QueueFilter::Played),
            vec![0, 2]
        );
        assert_eq!(
            queue_filter_indices(&[false, false], 9, QueueFilter::Upcoming),
            vec![0, 1]
        );
        assert!(queue_filter_indices(&[], 0, QueueFilter::All).is_empty());
    }

    #[test]
    fn reorders_selected_after_current_or_to_end() {
        let ids = ["a", "b", "c", "d", "e"].map(String::from).to_vec();
        let selected = ["d", "b", "unknown"].map(String::from).to_vec();
        assert_eq!(
            queue_reorder(&ids, Some("a"), &selected, QueueMove::Next),
            ["a", "b", "d", "c", "e"]
        );
        assert_eq!(
            queue_reorder(&ids, Some("c"), &selected, QueueMove::Next),
            ["a", "c", "b", "d", "e"]
        );
        assert_eq!(
            queue_reorder(&ids, Some("a"), &selected, QueueMove::End),
            ["a", "c", "e", "b", "d"]
        );
        // Lagu aktif tidak ikut dipindahkan walaupun terpilih.
        let with_current = ["a", "c"].map(String::from).to_vec();
        assert_eq!(
            queue_reorder(&ids, Some("c"), &with_current, QueueMove::End),
            ["b", "c", "d", "e", "a"]
        );
        assert_eq!(
            queue_reorder(&ids, Some("c"), &with_current, QueueMove::Next),
            ["b", "c", "a", "d", "e"]
        );
        // Tanpa lagu aktif, item terpilih diletakkan di depan.
        assert_eq!(
            queue_reorder(&ids, None, &["e".to_string()], QueueMove::Next),
            ["e", "a", "b", "c", "d"]
        );
        assert_eq!(queue_reorder(&ids, Some("a"), &[], QueueMove::Next), ids);
    }

    #[test]
    fn removes_selected_and_cleans_duplicates() {
        let ids = ["a", "b", "a", "c", "", "d"].map(String::from).to_vec();
        let removed = ["b", "d", "nope"].map(String::from).to_vec();
        assert_eq!(queue_remove(&ids, &removed), ["a", "c"]);
        assert_eq!(queue_remove(&ids, &[]), ["a", "b", "c", "d"]);
    }

    #[test]
    fn prev_index_wraps_only_when_repeat_all() {
        assert_eq!(queue_prev_index(-1, 3, RepeatMode::Off), Some(0));
        assert_eq!(queue_prev_index(0, 0, RepeatMode::All), None);
        assert_eq!(queue_prev_index(2, 3, RepeatMode::Off), Some(1));
        assert_eq!(queue_prev_index(0, 3, RepeatMode::Off), Some(0));
        assert_eq!(queue_prev_index(0, 3, RepeatMode::One), Some(0));
        assert_eq!(queue_prev_index(0, 3, RepeatMode::All), Some(2));
        assert_eq!(queue_prev_index(99, 3, RepeatMode::Off), Some(1));
    }
}
