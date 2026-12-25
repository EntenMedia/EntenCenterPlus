package de.entencenter.mobile.ui.mediathek.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.FilterCriteria
import de.entencenter.core.data.model.Genre
import de.entencenter.core.data.model.MediaCategory
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.SearchResult
import de.entencenter.core.data.repository.MediaLibraryRepository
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
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MediaLibraryViewModel @Inject constructor(
    private val repository: MediaLibraryRepository,
    private val getMediaItemsUseCase: GetMediaItemsUseCase,
    private val searchMediaUseCase: SearchMediaUseCase,
    private val filterMediaUseCase: FilterMediaUseCase,
    private val sortMediaUseCase: SortMediaUseCase,
    private val markSeenUseCase: MarkSeenUseCase,
    private val rateMediaUseCase: RateMediaUseCase,
    private val addToWatchlistUseCase: AddToWatchlistUseCase,
    private val hideTitleUseCase: HideTitleUseCase,
    private val updateContinueWatchingUseCase: UpdateContinueWatchingUseCase,
    application: Application
) : AndroidViewModel(application) {

    data class UiState(
        val items: List<MediaItem> = emptyList(),
        val categories: List<MediaCategory> = emptyList(),
        val genres: List<Genre> = emptyList(),
        val filterCriteria: FilterCriteria = FilterCriteria(),
        val searchQuery: String = "",
        val searchResult: SearchResult? = null,
        val selectedIds: Set<String> = emptySet(),
        val isLoading: Boolean = false,
        val isRefreshing: Boolean = false,
        val error: String? = null,
        val activeCategory: MediaCategory? = null
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        _uiState.update { it.copy(
            isLoading = false,
            isRefreshing = false,
            error = throwable.message ?: "Ein unerwarteter Fehler ist aufgetreten."
        )}
    }

    init {
        loadCatalog()
    }

    private fun loadCatalog() {
        viewModelScope.launch(exceptionHandler) {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val categories = repository.getMediaCategories().first()
            val genres = repository.getAllGenres().first()

            _uiState.update { it.copy(
                categories = categories,
                genres = genres,
                isLoading = false
            )}

            loadMediaItems()
        }
    }

    fun loadMediaItems() {
        viewModelScope.launch(exceptionHandler) {
            val state = _uiState.value
            _uiState.update { it.copy(
                isLoading = true,
                error = null,
                searchQuery = "",
                searchResult = null,
                selectedIds = emptySet()
            )}

            val items = getMediaItemsUseCase.invoke(state.activeCategory, state.filterCriteria)
            val processed = processItems(items, state.filterCriteria)

            _uiState.update { it.copy(items = processed, isLoading = false) }
        }
    }

    fun selectCategory(category: MediaCategory?) {
        viewModelScope.launch(exceptionHandler) {
            _uiState.update { it.copy(
                activeCategory = category,
                isLoading = true,
                error = null,
                searchQuery = "",
                searchResult = null,
                selectedIds = emptySet()
            )}

            val state = _uiState.value
            val items = getMediaItemsUseCase.invoke(state.activeCategory, state.filterCriteria)
            val processed = processItems(items, state.filterCriteria)

            _uiState.update { it.copy(items = processed, isLoading = false) }
        }
    }

    fun search(query: String) {
        viewModelScope.launch(exceptionHandler) {
            _uiState.update { it.copy(
                searchQuery = query,
                isLoading = true,
                error = null,
                selectedIds = emptySet()
            )}

            if (query.isBlank()) {
                loadMediaItems()
                return@launch
            }

            val result = searchMediaUseCase.invoke(query)
            val processed = processItems(result.items, _uiState.value.filterCriteria)

            _uiState.update { it.copy(
                items = processed,
                searchResult = result.copy(items = processed),
                isLoading = false
            )}
        }
    }

    fun updateFilterCriteria(criteria: FilterCriteria) {
        viewModelScope.launch(exceptionHandler) {
            _uiState.update { it.copy(
                filterCriteria = criteria,
                isLoading = true,
                error = null,
                searchQuery = "",
                searchResult = null,
                selectedIds = emptySet()
            )}

            val state = _uiState.value
            val items = getMediaItemsUseCase.invoke(state.activeCategory, state.filterCriteria)
            val processed = processItems(items, state.filterCriteria)

            _uiState.update { it.copy(items = processed, isLoading = false) }
        }
    }

    fun toggleGenre(genreId: String) {
        viewModelScope.launch(exceptionHandler) {
            val state = _uiState.value
            val newGenreIds = if (state.filterCriteria.genreIds.contains(genreId)) {
                state.filterCriteria.genreIds - genreId
            } else {
                state.filterCriteria.genreIds + genreId
            }
            val newCriteria = state.filterCriteria.copy(genreIds = newGenreIds)
            updateFilterCriteria(newCriteria)
        }
    }

    fun setSortOrder(sortOrder: String) {
        viewModelScope.launch(exceptionHandler) {
            val state = _uiState.value
            val newCriteria = state.filterCriteria.copy(sortOrder = sortOrder)
            updateFilterCriteria(newCriteria)
        }
    }

    fun toggleSelection(itemId: String) {
        _uiState.update { it ->
            val newSelected = if (it.selectedIds.contains(itemId)) {
                it.selectedIds - itemId
            } else {
                it.selectedIds + itemId
            }
            it.copy(selectedIds = newSelected)
        }
    }

    fun selectAll() {
        _uiState.update { it ->
            it.copy(selectedIds = it.items.map { it.id }.toSet())
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedIds = emptySet()) }
    }

    fun markSeen(item: MediaItem, seen: Boolean) {
        viewModelScope.launch(exceptionHandler) {
            markSeenUseCase.invoke(item.id, seen)
            val updatedItem = item.markSeen(seen)
            replaceItem(updatedItem)
        }
    }

    fun rateMedia(item: MediaItem, rating: Float) {
        viewModelScope.launch(exceptionHandler) {
            rateMediaUseCase.invoke(item.id, rating)
            val updatedItem = item.copy(
                myRating = rating.toDouble(),
                updatedAt = System.currentTimeMillis()
            )
            replaceItem(updatedItem)
        }
    }

    fun toggleWatchlist(item: MediaItem) {
        viewModelScope.launch(exceptionHandler) {
            addToWatchlistUseCase.invoke(item.id, !item.isWatchlisted)
            val updatedItem = item.toggleWatchlist()
            replaceItem(updatedItem)
        }
    }

    fun hideTitle(item: MediaItem) {
        viewModelScope.launch(exceptionHandler) {
            hideTitleUseCase.invoke(item.id)
            _uiState.update { it.copy(
                items = it.items.filter { it.id != item.id },
                selectedIds = it.selectedIds - item.id
            )}
        }
    }

    fun updateContinueWatching(item: MediaItem, positionMs: Long, durationMs: Long) {
        viewModelScope.launch(exceptionHandler) {
            updateContinueWatchingUseCase.invoke(
                itemId = item.id,
                positionMs = positionMs,
                durationMs = durationMs,
                timestamp = System.currentTimeMillis()
            )
            val updatedItem = item.withPlayPosition(positionMs, played = true)
            replaceItem(updatedItem)
        }
    }

    fun refresh() {
        viewModelScope.launch(exceptionHandler) {
            _uiState.update { it.copy(isRefreshing = true, error = null) }
            loadMediaItems()
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    private fun processItems(items: List<MediaItem>, criteria: FilterCriteria): List<MediaItem> {
        val filtered = filterMediaUseCase.invoke(items, criteria)
        return sortMediaUseCase.invoke(filtered, criteria)
    }

    private fun replaceItem(updatedItem: MediaItem) {
        _uiState.update { it ->
            it.copy(
                items = it.items.map { if (it.id == updatedItem.id) updatedItem else it }
            )
        }
    }
}
