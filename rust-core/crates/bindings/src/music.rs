use crate::DiqotError;
use diqot_music_engine as music;

impl From<music::MusicError> for DiqotError {
    fn from(value: music::MusicError) -> Self {
        let reason = value.to_string();
        match value {
            music::MusicError::StreamUnavailable(_) => DiqotError::Unsupported { reason },
            music::MusicError::InvalidJson(_)
            | music::MusicError::InvalidResponse(_)
            | music::MusicError::InvalidPack(_) => DiqotError::InvalidContent { reason },
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum MusicAudioTier {
    Hemat,
    Sedang,
    Tinggi,
}

impl From<MusicAudioTier> for music::AudioTier {
    fn from(value: MusicAudioTier) -> Self {
        match value {
            MusicAudioTier::Hemat => music::AudioTier::Hemat,
            MusicAudioTier::Sedang => music::AudioTier::Sedang,
            MusicAudioTier::Tinggi => music::AudioTier::Tinggi,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum MusicRepeatMode {
    Off,
    All,
    One,
}

impl From<MusicRepeatMode> for music::RepeatMode {
    fn from(value: MusicRepeatMode) -> Self {
        match value {
            MusicRepeatMode::Off => music::RepeatMode::Off,
            MusicRepeatMode::All => music::RepeatMode::All,
            MusicRepeatMode::One => music::RepeatMode::One,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum MusicSearchFilter {
    Songs,
    Videos,
    All,
}

impl From<MusicSearchFilter> for music::SearchFilter {
    fn from(value: MusicSearchFilter) -> Self {
        match value {
            MusicSearchFilter::Songs => music::SearchFilter::Songs,
            MusicSearchFilter::Videos => music::SearchFilter::Videos,
            MusicSearchFilter::All => music::SearchFilter::All,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum MusicQueueFilter {
    All,
    Upcoming,
    Played,
}

impl From<MusicQueueFilter> for music::QueueFilter {
    fn from(value: MusicQueueFilter) -> Self {
        match value {
            MusicQueueFilter::All => music::QueueFilter::All,
            MusicQueueFilter::Upcoming => music::QueueFilter::Upcoming,
            MusicQueueFilter::Played => music::QueueFilter::Played,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum MusicQueueMove {
    Next,
    End,
}

impl From<MusicQueueMove> for music::QueueMove {
    fn from(value: MusicQueueMove) -> Self {
        match value {
            MusicQueueMove::Next => music::QueueMove::Next,
            MusicQueueMove::End => music::QueueMove::End,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicSong {
    pub video_id: String,
    pub title: String,
    pub artists: Vec<String>,
    pub duration_seconds: u32,
    pub thumbnail_url: String,
}

impl From<music::SearchSong> for MusicSong {
    fn from(value: music::SearchSong) -> Self {
        Self {
            video_id: value.video_id,
            title: value.title,
            artists: value.artists,
            duration_seconds: value.duration_seconds,
            thumbnail_url: value.thumbnail_url,
        }
    }
}

impl From<MusicSong> for music::SearchSong {
    fn from(value: MusicSong) -> Self {
        Self {
            video_id: value.video_id,
            title: value.title,
            artists: value.artists,
            duration_seconds: value.duration_seconds,
            thumbnail_url: value.thumbnail_url,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicAudioFormat {
    pub url: String,
    pub itag: u32,
    pub mime_type: String,
    pub bitrate: u32,
    pub sample_rate: u32,
    pub channels: u32,
    pub audio_quality: String,
    pub content_length: u64,
    pub expires_at_epoch_seconds: u64,
}

impl From<music::AudioFormat> for MusicAudioFormat {
    fn from(value: music::AudioFormat) -> Self {
        Self {
            url: value.url,
            itag: value.itag,
            mime_type: value.mime_type,
            bitrate: value.bitrate,
            sample_rate: value.sample_rate,
            channels: value.channels,
            audio_quality: value.audio_quality,
            content_length: value.content_length,
            expires_at_epoch_seconds: value.expires_at_epoch_seconds,
        }
    }
}

impl From<MusicAudioFormat> for music::AudioFormat {
    fn from(value: MusicAudioFormat) -> Self {
        Self {
            url: value.url,
            itag: value.itag,
            mime_type: value.mime_type,
            bitrate: value.bitrate,
            sample_rate: value.sample_rate,
            channels: value.channels,
            audio_quality: value.audio_quality,
            content_length: value.content_length,
            expires_at_epoch_seconds: value.expires_at_epoch_seconds,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicPlayerResult {
    pub video_id: String,
    pub title: String,
    pub author: String,
    pub duration_seconds: u32,
    pub audio_formats: Vec<MusicAudioFormat>,
}

impl From<music::PlayerResult> for MusicPlayerResult {
    fn from(value: music::PlayerResult) -> Self {
        Self {
            video_id: value.video_id,
            title: value.title,
            author: value.author,
            duration_seconds: value.duration_seconds,
            audio_formats: value
                .audio_formats
                .into_iter()
                .map(MusicAudioFormat::from)
                .collect(),
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicModuleManifest {
    pub format: u32,
    pub version: String,
    pub pack_url: String,
    pub sha256: String,
    pub size_bytes: u64,
}

impl From<music::MusicModuleManifest> for MusicModuleManifest {
    fn from(value: music::MusicModuleManifest) -> Self {
        Self {
            format: value.format,
            version: value.version,
            pack_url: value.pack_url,
            sha256: value.sha256,
            size_bytes: value.size_bytes,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicPlayerClientConfig {
    pub client_name: u32,
    pub client_label: String,
    pub client_version: String,
    pub user_agent: String,
    pub host: String,
    pub visitor_data: Option<String>,
    pub device_make: Option<String>,
    pub device_model: Option<String>,
    pub os_name: Option<String>,
    pub os_version: Option<String>,
}

impl From<music::PlayerClientConfig> for MusicPlayerClientConfig {
    fn from(value: music::PlayerClientConfig) -> Self {
        Self {
            client_name: value.client_name,
            client_label: value.client_label,
            client_version: value.client_version,
            user_agent: value.user_agent,
            host: value.host,
            visitor_data: value.visitor_data,
            device_make: value.device_make,
            device_model: value.device_model,
            os_name: value.os_name,
            os_version: value.os_version,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicYoutubeConfig {
    pub client_name: u32,
    pub client_version: String,
    pub user_agent: String,
    pub visitor_data: Option<String>,
    pub client_label: String,
    pub client_host: String,
    pub player: Option<MusicPlayerClientConfig>,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicAudioConfig {
    pub preferred_itags: Vec<u32>,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicHomeConfig {
    pub queries: Vec<String>,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicModulePack {
    pub format: u32,
    pub module_id: String,
    pub version: String,
    pub released_at: String,
    pub min_app_version: String,
    pub youtube_music: MusicYoutubeConfig,
    pub audio: MusicAudioConfig,
    pub home: MusicHomeConfig,
    pub flags: std::collections::HashMap<String, bool>,
}

impl From<music::MusicPack> for MusicModulePack {
    fn from(value: music::MusicPack) -> Self {
        Self {
            format: value.format,
            module_id: value.module_id,
            version: value.version,
            released_at: value.released_at,
            min_app_version: value.min_app_version,
            youtube_music: MusicYoutubeConfig {
                client_name: value.youtube_music.client_name,
                client_version: value.youtube_music.client_version,
                user_agent: value.youtube_music.user_agent,
                visitor_data: value.youtube_music.visitor_data,
                client_label: value.youtube_music.client_label,
                client_host: value.youtube_music.client_host,
                player: value
                    .youtube_music
                    .player
                    .map(MusicPlayerClientConfig::from),
            },
            audio: MusicAudioConfig {
                preferred_itags: value.audio.preferred_itags,
            },
            home: MusicHomeConfig {
                queries: value.home.queries,
            },
            flags: value.flags.into_iter().collect(),
        }
    }
}

#[uniffi::export]
pub fn music_parse_search_response(json: String) -> Result<Vec<MusicSong>, DiqotError> {
    let songs = music::parse_search_response(&json)?;
    Ok(songs.into_iter().map(MusicSong::from).collect())
}

#[uniffi::export]
pub fn music_rank_search_results(query: String, songs: Vec<MusicSong>) -> Vec<MusicSong> {
    let inner: Vec<music::SearchSong> = songs.into_iter().map(Into::into).collect();
    music::rank_search_results(&query, &inner)
        .into_iter()
        .map(MusicSong::from)
        .collect()
}

#[uniffi::export]
pub fn music_parse_search_suggestions(json: String) -> Result<Vec<String>, DiqotError> {
    Ok(music::parse_search_suggestions(&json)?)
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicBrowseCard {
    pub browse_id: String,
    pub title: String,
    pub subtitle: String,
    pub thumbnail_url: String,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MusicCollectionDetail {
    pub title: String,
    pub subtitle: String,
    pub artist: String,
    pub thumbnail_url: String,
    pub songs: Vec<MusicSong>,
}

#[uniffi::export]
pub fn music_parse_browse_cards(json: String) -> Result<Vec<MusicBrowseCard>, DiqotError> {
    let cards = music::parse_browse_cards_response(&json)?;
    Ok(cards
        .into_iter()
        .map(|card| MusicBrowseCard {
            browse_id: card.browse_id,
            title: card.title,
            subtitle: card.subtitle,
            thumbnail_url: card.thumbnail_url,
        })
        .collect())
}

#[uniffi::export]
pub fn music_filter_islamic_songs(songs: Vec<MusicSong>) -> Vec<MusicSong> {
    let inner: Vec<music::SearchSong> = songs.into_iter().map(Into::into).collect();
    music::filter_islamic_songs(&inner)
        .into_iter()
        .map(MusicSong::from)
        .collect()
}

#[uniffi::export]
pub fn music_is_islamic_text(text: String) -> bool {
    music::is_islamic_text(&text)
}

#[uniffi::export]
pub fn music_autoplay_allowed(
    enabled: bool,
    ended: bool,
    play_when_ready: bool,
    stopped_by_timer: bool,
    repeat: MusicRepeatMode,
    requested_revision: i64,
    active_revision: i64,
) -> bool {
    music::autoplay_allowed(
        enabled, ended, play_when_ready, stopped_by_timer, repeat.into(),
        requested_revision, active_revision,
    )
}

#[uniffi::export]
pub fn music_recommendations(
    json: String,
    seed: String,
    queued: Vec<String>,
    played: Vec<String>,
) -> Result<Vec<MusicSong>, DiqotError> {
    let songs = music::parse_next_response(&json)?;
    Ok(music::recommendations(songs, &seed, &queued, &played)
        .into_iter()
        .map(MusicSong::from)
        .collect())
}

#[uniffi::export]
pub fn music_parse_next_response(json: String) -> Result<Vec<MusicSong>, DiqotError> {
    let songs = music::parse_next_response(&json)?;
    Ok(songs.into_iter().map(MusicSong::from).collect())
}

#[uniffi::export]
pub fn music_parse_collection(json: String) -> Result<MusicCollectionDetail, DiqotError> {
    let detail = music::parse_collection_response(&json)?;
    Ok(MusicCollectionDetail {
        title: detail.title,
        subtitle: detail.subtitle,
        artist: detail.artist,
        thumbnail_url: detail.thumbnail_url,
        songs: detail.songs.into_iter().map(MusicSong::from).collect(),
    })
}

#[uniffi::export]
pub fn music_parse_player_response(json: String) -> Result<MusicPlayerResult, DiqotError> {
    let result = music::parse_player_response(&json)?;
    Ok(result.into())
}

#[uniffi::export]
pub fn music_select_audio_format(
    formats: Vec<MusicAudioFormat>,
    tier: MusicAudioTier,
) -> Option<MusicAudioFormat> {
    let inner: Vec<music::AudioFormat> = formats.into_iter().map(Into::into).collect();
    music::select_audio_format(&inner, tier.into()).map(MusicAudioFormat::from)
}

#[uniffi::export]
pub fn music_parse_module_manifest(json: String) -> Result<MusicModuleManifest, DiqotError> {
    let manifest = music::parse_module_manifest(&json)?;
    Ok(manifest.into())
}

#[uniffi::export]
pub fn music_validate_pack(json: String) -> Result<MusicModulePack, DiqotError> {
    let pack = music::validate_music_pack(&json)?;
    Ok(pack.into())
}

#[uniffi::export]
pub fn music_shuffle_order(len: u32, seed: u64) -> Vec<u32> {
    music::shuffle_order(len, seed)
}

#[uniffi::export]
pub fn music_queue_next_index(
    current_index: i64,
    len: u32,
    repeat: MusicRepeatMode,
    auto_advance: bool,
) -> Option<u32> {
    music::queue_next_index(current_index, len, repeat.into(), auto_advance)
}

#[uniffi::export]
pub fn music_queue_prev_index(
    current_index: i64,
    len: u32,
    repeat: MusicRepeatMode,
) -> Option<u32> {
    music::queue_prev_index(current_index, len, repeat.into())
}

#[uniffi::export]
pub fn music_search_filter_params(filter: MusicSearchFilter) -> Option<String> {
    music::search_filter_params(filter.into()).map(str::to_string)
}

#[uniffi::export]
pub fn music_queue_filter_indices(
    played: Vec<bool>,
    current_index: i64,
    filter: MusicQueueFilter,
) -> Vec<u32> {
    music::queue_filter_indices(&played, current_index, filter.into())
}

#[derive(uniffi::Record)]
pub struct MusicQueueStart {
    pub ids: Vec<String>,
    pub start_index: u32,
}

#[uniffi::export]
pub fn music_queue_start(ids: Vec<String>, requested: u32) -> Option<MusicQueueStart> {
    music::queue_start(&ids, requested).map(|plan| MusicQueueStart {
        ids: plan.ids,
        start_index: plan.start_index,
    })
}

#[uniffi::export]
pub fn music_queue_insert_index(
    ids: Vec<String>,
    current_id: Option<String>,
    song_id: String,
    mode: MusicQueueMove,
) -> Option<u32> {
    music::queue_insert_index(&ids, current_id.as_deref(), &song_id, mode.into())
}

#[uniffi::export]
pub fn music_queue_reorder(
    ids: Vec<String>,
    current_id: Option<String>,
    selected_ids: Vec<String>,
    mode: MusicQueueMove,
) -> Vec<String> {
    music::queue_reorder(&ids, current_id.as_deref(), &selected_ids, mode.into())
}

#[uniffi::export]
pub fn music_queue_remove(ids: Vec<String>, selected_ids: Vec<String>) -> Vec<String> {
    music::queue_remove(&ids, &selected_ids)
}
