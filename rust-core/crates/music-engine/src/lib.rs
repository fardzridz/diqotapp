//! Mesin Musik diqot: logika murni tanpa Android, jaringan, atau IO.
//!
//! - [`search`]: parsing respons pencarian YouTube Music (Innertube).
//! - [`player`]: parsing respons pemutar + pemilihan format audio sesuai tier.
//! - [`pack`]: validasi manifest & paket data modul Musik.
//! - [`queue`]: antrean murni (acak deterministik, next/prev, mode ulang).

mod autoplay;
mod browse;
mod islamic;
pub mod library;
pub mod providers;
pub mod video;
pub mod clip;
pub mod loudness;
pub mod quality;
mod next;
mod pack;
mod player;
mod queue;
mod search;
mod suggest;

pub use autoplay::{autoplay_allowed, recommendations};
pub use browse::{
    parse_browse_cards_response, parse_collection_response, BrowseCard, CollectionDetail,
};
pub use islamic::{filter_islamic_songs, is_islamic_text};
pub use next::parse_next_response;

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
    queue_insert_index, queue_start, shuffle_order, QueueFilter, QueueMove, QueueStart, RepeatMode,
};
pub use search::{
    parse_search_response, rank_search_results, search_filter_params, SearchFilter, SearchSong,
};
pub use suggest::parse_search_suggestions;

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
