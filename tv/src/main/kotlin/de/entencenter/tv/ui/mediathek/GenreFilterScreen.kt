package de.entencenter.tv.ui.mediathek

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focus.FocusRequester
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.OptIn
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.asStateFlow
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import de.entencenter.core.data.model.Genre
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.mutableStateFlowOf
import javax.inject.Inject

@HiltViewModel
class GenreFilterViewModel @Inject constructor() : ViewModel() {

    data class UiState(
        val genres: List<Genre> = emptyList(),
        val selectedGenreId: String? = null
    )

    private val _uiState: MutableStateFlow<UiState> = mutableStateFlowOf(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun setGenreFilter(genreId: String?) {
        _uiState.update { it.copy(selectedGenreId = genreId) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenreFilterScreen(
    onBack: () -> Unit = {},
) {
    val viewModel = hiltViewModel<GenreFilterViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val genres = uiState.genres
    val selectedGenreId = uiState.selectedGenreId

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Genre-Filter") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Text(
                text = "Genre wählen",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    GenreRow(
                        name = "Alle Genres",
                        isSelected = selectedGenreId == null,
                        onClick = { viewModel.setGenreFilter(null) }
                    )
                }
                if (genres.isEmpty()) {
                    item {
                        Text(
                            text = "Keine Genres verfügbar",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(genres, key = { it.id }) { genre ->
                        GenreRow(
                            name = genre.name,
                            isSelected = selectedGenreId == genre.id,
                            onClick = { viewModel.setGenreFilter(genre.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GenreRow(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .focusable()
            .focusRequester(remember { FocusRequester() })
            .clickable(
                enabled = true,
                onClick = onClick,
                role = Role.Button
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFF3B82F6) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isSelected) 8.dp else 0.dp
        )
    ) {
        Text(
            text = name,
            modifier = Modifier
                .padding(start = 20.dp, top = 12.dp, bottom = 12.dp)
                .fillMaxWidth(),
            style = MaterialTheme.typography.titleMedium,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
        )
    }
}
