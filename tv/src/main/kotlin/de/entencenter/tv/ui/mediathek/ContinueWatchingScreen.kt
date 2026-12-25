package de.entencenter.tv.ui.mediathek

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.TvScaffold
import androidx.tv.material3.TopAppBar
import dagger.hilt.android.lifecycle.HiltViewModel
import de.entencenter.core.data.model.ContinueWatchingEntry
import de.entencenter.core.data.repository.ContinueWatchingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import javax.inject.Inject

private const val POSTER_WIDTH_DP = 120f
private const val POSTER_HEIGHT_DP = 180f

data class ContinueWatchingUiState(
    val entries: List<ContinueWatchingEntry> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ContinueWatchingViewModel @Inject constructor(
    private val continueWatchingRepository: ContinueWatchingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContinueWatchingUiState())
    val uiState: StateFlow<ContinueWatchingUiState> = _uiState.asStateFlow()

    fun loadEntries() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val entries: List<ContinueWatchingEntry> = continueWatchingRepository.getContinueWatchingEntries().first()
                _uiState.value = _uiState.value.copy(entries = entries, isLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Unbekannter Fehler beim Laden",
                    isLoading = false
                )
            }
        }
    }

    fun removeEntry(entry: ContinueWatchingEntry) {
        viewModelScope.launch {
            continueWatchingRepository.removeEntry(entry)
            loadEntries()
        }
    }
}

@Composable
fun ContinueWatchingScreen(
    onResume: (ContinueWatchingEntry) -> Unit
) {
    val viewModel: ContinueWatchingViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadEntries()
    }

    TvScaffold(
        topAppBar = {
            TopAppBar(title = { Text(text = "Weiterschauen") })
        }
    ) { paddingValues ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            color = MaterialTheme.colorScheme.background
        ) {
            when {
                uiState.isLoading -> {
                    CenteredLoading()
                }
                uiState.error != null -> {
                    ErrorMessage(error = uiState.error ?: "")
                }
                uiState.entries.isEmpty() -> {
                    EmptyContinueWatching()
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(
                            items = uiState.entries,
                            key = { it.id }
                        ) { entry ->
                            ContinueWatchingItem(
                                entry = entry,
                                onResume = { onResume(entry) },
                                onRemove = { viewModel.removeEntry(entry) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingItem(
    entry: ContinueWatchingEntry,
    onResume: () -> Unit,
    onRemove: () -> Unit
) {
    val progress = if (entry.durationMs > 0) entry.positionMs.toFloat() / entry.durationMs else 0f
    val percent = (progress * 100).roundToInt()
    val initial = entry.title.take(1).uppercase()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onResume() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp).heightIn(min = 100.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(POSTER_WIDTH_DP.dp, POSTER_HEIGHT_DP.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(
                    text = if (initial.isNotEmpty()) initial else "?",
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.mediaType,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Fortsetzen bei $percent%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    progress = progress.coerceIn(0f, 1f)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Button(
                onClick = onResume,
                modifier = Modifier.align(Alignment.CenterVertically)
            ) {
                Text(text = "Fortsetzen")
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onRemove,
                modifier = Modifier.align(Alignment.CenterVertically)
            ) {
                Text(text = "Entfernen")
            }
        }
    }
}

@Composable
private fun EmptyContinueWatching() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Nichts zum Weiterschauen",
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Starte einen Film oder eine Serie, um ihn hier fortzusetzen.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CenteredLoading() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorMessage(error: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Fehler: $error",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error
        )
    }
}
