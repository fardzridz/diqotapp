//! Logika antrean murni: acak deterministik, indeks berikutnya/sebelumnya,
//! dan perilaku mode ulang. Posisi antrean tetap dipegang pemanggil (Kotlin).

/// Mode pengulangan pemutar.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum RepeatMode {
    Off,
    All,
    One,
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
