package de.entencenter.mobile.ui.mediathek.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.model.SearchResult
import de.entencenter.core.domain.usecase.SearchMediaUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val results: SearchResult = SearchResult(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchMediaUseCase: SearchMediaUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    fun search(query: String) {
        viewModelScope.launch {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) {
                _uiState.value = SearchUiState()
                return@launch
            }

            _uiState.value = _uiState.value.copy(
                query = trimmed,
                isLoading = true,
                error = null
            )

            try {
                val results = searchMediaUseCase(trimmed)
                _uiState.value = _uiState.value.copy(
                    results = results,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Suche fehlgeschlagen"
                )
            }
        }
    }

    fun clearSearch() {
        viewModelScope.launch {
            _uiState.value = SearchUiState()
        }
    }
}
