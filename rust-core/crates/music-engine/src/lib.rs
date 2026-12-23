//! Mesin Musik diqot: logika murni tanpa Android, jaringan, atau IO.
//!
//! - [`search`]: parsing respons pencarian YouTube Music (Innertube).
//! - [`player`]: parsing respons pemutar + pemilihan format audio sesuai tier.
//! - [`pack`]: validasi manifest & paket data modul Musik.
//! - [`queue`]: antrean murni (acak deterministik, next/prev, mode ulang).

mod pack;
mod player;
mod queue;
mod search;

pub use pack::{
    parse_module_manifest, validate_music_pack, MusicAudioConfig, MusicHomeConfig,
    MusicModuleManifest, MusicPack, PlayerClientConfig, YoutubeMusicConfig,
    SUPPORTED_MODULE_FORMAT,
};
pub use player::{
    parse_player_response, select_audio_format, AudioFormat, AudioTier, PlayerResult,
};
pub use queue::{
    queue_filter_indices, queue_next_index, queue_prev_index, queue_remove, queue_reorder,
    shuffle_order, QueueFilter, QueueMove, RepeatMode,
};
pub use search::{parse_search_response, search_filter_params, SearchFilter, SearchSong};

use thiserror::Error;

/// Error terstruktur mesin Musik.
#[derive(Debug, Clone, PartialEq, Eq, Error)]
pub enum MusicError {
    #[error("JSON tidak valid: {0}")]
    InvalidJson(String),
    #[error("respons tidak dikenali: {0}")]
    InvalidResponse(String),
    #[error("paket modul tidak valid: {0}")]
    InvalidPack(String),
    #[error("stream tidak tersedia: {0}")]
    StreamUnavailable(String),
}
