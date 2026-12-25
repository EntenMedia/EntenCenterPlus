package de.entencenter.tv.ui.mediathek.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.FilterCriteria
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.SearchResult
import de.entencenter.core.domain.usecase.SearchMediaUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * UI-Zustand für die Suche in der Mediathek auf Android TV.
 */
data class SearchUiState(
    val query: String = "",
    val results: List<MediaItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val totalResults: Int = 0,
    val activeCriteria: FilterCriteria? = null
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchMediaUseCase: SearchMediaUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    /**
     * Führt eine Suche nach [query] durch. Bei leerem Query werden die Ergebnisse geleert.
     * Die aktuell gespeicherten [activeCriteria] werden an den UseCase übergeben.
     */
    fun search(query: String) {
        viewModelScope.launch {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) {
                _uiState.value = _uiState.value.copy(query = "", results = emptyList(), error = null, totalResults = 0, activeCriteria = null)
                return@launch
            }

            _uiState.value = _uiState.value.copy(query = trimmed, isLoading = true, error = null)

            try {
                val criteria = _uiState.value.activeCriteria
                val result: SearchResult = searchMediaUseCase.search(trimmed, criteria)
                _uiState.value = _uiState.value.copy(
                    results = result.items,
                    isLoading = false,
                    totalResults = result.totalCount,
                    error = null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Suche fehlgeschlagen"
                )
            }
        }
    }

    /**
     * Setzt optionale Filterkriterien und wiederholt die Suche mit dem aktuellen Query, falls vorhanden.
     */
    fun setFilterCriteria(criteria: FilterCriteria) {
        _uiState.value = _uiState.value.copy(activeCriteria = criteria)
        val currentQuery = _uiState.value.query
        if (currentQuery.isNotBlank()) {
            search(currentQuery)
        }
    }

    /**
     * Löscht den aktuellen Suchbegriff und die Ergebnisse.
     */
    fun clearSearch() {
        _uiState.value = _uiState.value.copy(query = "", results = emptyList(), error = null, totalResults = 0, activeCriteria = null)
    }

    /**
     * Wiederholt die letzte Suche mit dem aktuellen Query und den gespeicherten Kriterien.
     */
    fun retry() {
        val currentQuery = _uiState.value.query
        if (currentQuery.isNotBlank()) {
            search(currentQuery)
        }
    }
}
