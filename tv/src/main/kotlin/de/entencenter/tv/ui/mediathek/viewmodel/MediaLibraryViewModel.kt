package de.entencenter.tv.ui.mediathek.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.ContinueWatchingEntry
import de.entencenter.core.data.model.FilterCriteria
import de.entencenter.core.data.model.Genre
import de.entencenter.core.data.model.MediaCategory
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.SearchResult
import de.entencenter.core.data.repository.ContinueWatchingRepository
import de.entencenter.core.data.repository.HiddenContentRepository
import de.entencenter.core.data.repository.MediaLibraryRepository
import de.entencenter.core.data.repository.WatchlistRepository
import de.entencenter.core.domain.usecase.AddToWatchlistUseCase
import de.entencenter.core.domain.usecase.FilterMediaUseCase
import de.entencenter.core.domain.usecase.GetMediaItemsUseCase
import de.entencenter.core.domain.usecase.HideTitleUseCase
import de.entencenter.core.domain.usecase.MarkSeenUseCase
import de.entencenter.core.domain.usecase.RateMediaUseCase
import de.entencenter.core.domain.usecase.SearchMediaUseCase
import de.entencenter.core.domain.usecase.SortMediaUseCase
import de.entencenter.core.domain.usecase.UpdateContinueWatchingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MediaLibraryViewModel @Inject constructor(
    application: Application,
    private val mediaLibraryRepository: MediaLibraryRepository,
    private val watchlistRepository: WatchlistRepository,
    private val hiddenContentRepository: HiddenContentRepository,
    private val continueWatchingRepository: ContinueWatchingRepository,
    private val getMediaItemsUseCase: GetMediaItemsUseCase,
    private val searchMediaUseCase: SearchMediaUseCase,
    private val filterMediaUseCase: FilterMediaUseCase,
    private val sortMediaUseCase: SortMediaUseCase,
    private val markSeenUseCase: MarkSeenUseCase,
    private val rateMediaUseCase: RateMediaUseCase,
    private val addToWatchlistUseCase: AddToWatchlistUseCase,
    private val hideTitleUseCase: HideTitleUseCase,
    private val updateContinueWatchingUseCase: UpdateContinueWatchingUseCase
) : AndroidViewModel(application) {

    data class UiState(
        val items: List<MediaItem> = emptyList(),
        val categories: List<MediaCategory> = emptyList(),
        val genres: List<Genre> = emptyList(),
        val filterCriteria: FilterCriteria = FilterCriteria(),
        val isLoading: Boolean = false,
        val error: String? = null,
        val searchQuery: String = "",
        val selectedCategory: MediaCategory? = null,
        val continueWatching: List<ContinueWatchingEntry> = emptyList()
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    private val exceptionHandler = CoroutineExceptionHandler { _, exception ->
        _uiState.update { it.copy(isLoading = false, error = exception.message ?: "Ein unerwarteter Fehler ist aufgetreten") }
    }

    init {
        loadCategories()
        loadGenres()
        loadInitialData()
    }

    private fun loadCategories() {
        viewModelScope.launch {
            try {
                val categories = mediaLibraryRepository.getCategories()
                _uiState.update { it.copy(categories = categories) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Kategorien konnten nicht geladen werden: ${e.message}") }
            }
        }
    }

    private fun loadGenres() {
        viewModelScope.launch {
            try {
                val genres = mediaLibraryRepository.getGenres()
                _uiState.update { it.copy(genres = genres) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Genres konnten nicht geladen werden: ${e.message}") }
            }
        }
    }

    fun loadInitialData() {
        loadMediaItems()
        loadContinueWatching()
    }

    fun loadMediaItems() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch(exceptionHandler) {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val criteria = _uiState.value.filterCriteria
                val items = getMediaItemsUseCase.execute(criteria)
                val filtered = filterMediaUseCase.execute(items, criteria)
                val sorted = sortMediaUseCase.execute(filtered, criteria)
                _uiState.update { it.copy(items = sorted, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = "Medien konnten nicht geladen werden: ${e.message}") }
            }
        }
    }

    fun selectCategory(category: MediaCategory) {
        _uiState.update {
            it.copy(
                selectedCategory = category,
                filterCriteria = it.filterCriteria.copy(categoryId = category.id)
            )
        }
        loadMediaItems()
    }

    fun setSearchQuery(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                filterCriteria = it.filterCriteria.copy(query = query)
            )
        }
        loadMediaItems()
    }

    fun searchMedia(query: String) {
        viewModelScope.launch(exceptionHandler) {
            _uiState.update { it.copy(isLoading = true, error = null, searchQuery = query) }
            try {
                val result: SearchResult = searchMediaUseCase.search(query)
                _uiState.update { it.copy(items = result.items, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = "Suche fehlgeschlagen: ${e.message}") }
            }
        }
    }

    fun setGenreFilter(genreId: String?) {
        _uiState.update {
            it.copy(filterCriteria = it.filterCriteria.copy(genreId = genreId))
        }
        loadMediaItems()
    }

    fun setFirstLetterFilter(letter: String?) {
        _uiState.update {
            it.copy(filterCriteria = it.filterCriteria.copy(firstLetter = letter))
        }
        loadMediaItems()
    }

    fun setSortCriteria(sortBy: String, ascending: Boolean) {
        _uiState.update {
            it.copy(filterCriteria = it.filterCriteria.copy(sortBy = sortBy, sortAscending = ascending))
        }
        loadMediaItems()
    }

    fun toggleWatchlist(mediaItem: MediaItem) {
        val itemId = mediaItem.id
        val currentlyWatchlisted = mediaItem.isWatchlisted
        viewModelScope.launch(exceptionHandler) {
            try {
                addToWatchlistUseCase.execute(itemId, !currentlyWatchlisted)
                val updatedItems = _uiState.value.items.map {
                    if (it.id == itemId) it.copy(isWatchlisted = !currentlyWatchlisted) else it
                }
                _uiState.update { it.copy(items = updatedItems) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Watchlist konnte nicht aktualisiert werden: ${e.message}") }
            }
        }
    }

    fun toggleHidden(mediaItem: MediaItem) {
        val itemId = mediaItem.id
        val currentlyHidden = mediaItem.hidden
        viewModelScope.launch(exceptionHandler) {
            try {
                hideTitleUseCase.execute(itemId, !currentlyHidden)
                val updatedItems = _uiState.value.items.filter { it.id != itemId }
                _uiState.update { it.copy(items = updatedItems) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Ausblenden fehlgeschlagen: ${e.message}") }
            }
        }
    }

    fun markSeen(mediaItem: MediaItem, seen: Boolean) {
        viewModelScope.launch(exceptionHandler) {
            try {
                markSeenUseCase.execute(mediaItem.id, seen)
                val now = if (seen) System.currentTimeMillis() else null
                val updatedItems = _uiState.value.items.map {
                    if (it.id == mediaItem.id) it.copy(isSeen = seen, seenDateEpochMs = now) else it
                }
                _uiState.update { it.copy(items = updatedItems) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Seen-Status konnte nicht aktualisiert werden: ${e.message}") }
            }
        }
    }

    fun rateMedia(mediaItem: MediaItem, rating: Float) {
        viewModelScope.launch(exceptionHandler) {
            try {
                rateMediaUseCase.execute(mediaItem.id, rating.toDouble())
                val updatedItems = _uiState.value.items.map {
                    if (it.id == mediaItem.id) it.copy(myRating = rating.toDouble()) else it
                }
                _uiState.update { it.copy(items = updatedItems) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Bewertung konnte nicht gespeichert werden: ${e.message}") }
            }
        }
    }

    fun updateContinueWatching(mediaItem: MediaItem, positionMs: Long, durationMs: Long) {
        viewModelScope.launch(exceptionHandler) {
            try {
                val entry = ContinueWatchingEntry(
                    id = mediaItem.id,
                    title = mediaItem.title,
                    mediaType = mediaItem.type,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    updatedAt = System.currentTimeMillis()
                )
                updateContinueWatchingUseCase.execute(entry)
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Weiterschauen konnte nicht aktualisiert werden: ${e.message}") }
            }
        }
    }

    fun loadContinueWatching() {
        viewModelScope.launch(exceptionHandler) {
            try {
                val entries = continueWatchingRepository.getContinueWatchingEntries()
                _uiState.update { it.copy(continueWatching = entries) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Weiterschauen konnte nicht geladen werden: ${e.message}") }
            }
        }
    }

    fun loadWatchlistStatuses() {
        viewModelScope.launch(exceptionHandler) {
            try {
                val watchlistItems = watchlistRepository.getWatchlistItems()
                val watchlistedIds = watchlistItems.map { it.mediaItemId ?: it.id }.toSet()
                val updatedItems = _uiState.value.items.map {
                    it.copy(isWatchlisted = watchlistedIds.contains(it.id))
                }
                _uiState.update { it.copy(items = updatedItems) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Watchlist-Status konnte nicht geladen werden: ${e.message}") }
            }
        }
    }

    fun loadHiddenStatuses() {
        viewModelScope.launch(exceptionHandler) {
            try {
                val hiddenTitles = hiddenContentRepository.getHiddenTitles()
                val hiddenIds = hiddenTitles.map { it.mediaItemId ?: it.id }.toSet()
                val updatedItems = _uiState.value.items.map {
                    it.copy(hidden = hiddenIds.contains(it.id))
                }
                _uiState.update { it.copy(items = updatedItems) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Ausgeblendete Titel konnten nicht geladen werden: ${e.message}") }
            }
        }
    }
}
