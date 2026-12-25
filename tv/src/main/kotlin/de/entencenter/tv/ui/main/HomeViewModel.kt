package de.entencenter.tv.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.CachedMediaItem
import de.entencenter.core.data.model.ContinueWatchingEntry
import de.entencenter.core.data.model.UserProfile
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.repository.LiveTvRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.MutableSharedFlow
import kotlinx.coroutines.MutableStateFlow
import kotlinx.coroutines.SharedFlow
import kotlinx.coroutines.StateFlow
import kotlinx.coroutines.asStateFlow
import javax.inject.Inject

typealias MediaItem = CachedMediaItem

interface UserProfileRepository {
    fun getActiveProfile(): UserProfile?
    fun setActiveProfile(profile: UserProfile)
}

interface MediaLibraryRepository {
    fun getFavorites(nasId: String, profileId: String): List<CachedMediaItem>
    fun getRecommendations(nasId: String, profileId: String): List<CachedMediaItem>
}

interface ContinueWatchingRepository {
    fun getContinueWatching(profileId: String): List<ContinueWatchingEntry>
}

interface WatchlistRepository {
    fun getWatchlist(profileId: String): List<CachedMediaItem>
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    application: Application,
    private val userProfileRepository: UserProfileRepository,
    private val mediaLibraryRepository: MediaLibraryRepository,
    private val continueWatchingRepository: ContinueWatchingRepository,
    private val watchlistRepository: WatchlistRepository,
    private val liveTvRepository: LiveTvRepository
) : AndroidViewModel(application) {

    data class UiState(
        val profile: UserProfile? = null,
        val continueWatching: List<ContinueWatchingEntry> = emptyList(),
        val favorites: List<MediaItem> = emptyList(),
        val watchlist: List<MediaItem> = emptyList(),
        val liveChannels: List<Channel> = emptyList(),
        val recommendations: List<MediaItem> = emptyList(),
        val isLoading: Boolean = false,
        val error: String? = null
    )

    sealed class Event {
        object Refresh : Event()
        data class OpenMediaLibrary(val section: String? = null) : Event()
        data class OpenContinueWatching : Event()
        data class OpenWatchlist : Event()
        data class OpenLiveTv : Event()
        data class OpenChannel(val channel: Channel) : Event()
        data class OpenMediaItem(val item: MediaItem) : Event()
        data class OpenProfilePicker : Event()
        data class OpenSettings : Event()
    }

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<Event>(replay = 0, extraBufferCapacity = 1)
    val events: SharedFlow<Event> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            load()
        }
    }

    private suspend fun load() {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        try {
            val profile = userProfileRepository.getActiveProfile()
            _uiState.value = _uiState.value.copy(profile = profile)

            if (profile != null) {
                val nasId = profile.nasId ?: ""
                val profileId = profile.id ?: ""

                val continueWatching = continueWatchingRepository.getContinueWatching(profileId)
                val favorites = mediaLibraryRepository.getFavorites(nasId, profileId)
                val watchlist = watchlistRepository.getWatchlist(profileId)
                val liveChannels = liveTvRepository.getChannels()
                val recommendations = mediaLibraryRepository.getRecommendations(nasId, profileId)

                _uiState.value = _uiState.value.copy(
                    continueWatching = continueWatching,
                    favorites = favorites,
                    watchlist = watchlist,
                    liveChannels = liveChannels,
                    recommendations = recommendations,
                    isLoading = false,
                    error = null
                )
            } else {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                error = e.message ?: "Fehler beim Laden des Home-Bildschirms"
            )
        }
    }

    fun refresh() {
        viewModelScope.launch {
            load()
        }
    }

    fun selectProfile(profile: UserProfile) {
        viewModelScope.launch {
            try {
                userProfileRepository.setActiveProfile(profile)
                load()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Profil konnte nicht geändert werden"
                )
            }
        }
    }

    fun openMediaLibrary(section: String? = null) {
        _events.emit(Event.OpenMediaLibrary(section))
    }

    fun openContinueWatching() {
        _events.emit(Event.OpenContinueWatching())
    }

    fun openWatchlist() {
        _events.emit(Event.OpenWatchlist())
    }

    fun openLiveTv() {
        _events.emit(Event.OpenLiveTv())
    }

    fun openChannel(channel: Channel) {
        _events.emit(Event.OpenChannel(channel))
    }

    fun openMediaItem(item: MediaItem) {
        _events.emit(Event.OpenMediaItem(item))
    }

    fun openProfilePicker() {
        _events.emit(Event.OpenProfilePicker())
    }

    fun openSettings() {
        _events.emit(Event.OpenSettings())
    }
}
