package de.entencenter.tv.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.stickyHeader
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Button
import dagger.hilt.android.lifecycle.HiltViewModel
import de.entencenter.tv.theme.TvTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LiveTvSettingsUiState(
    val epgSources: List<EpgSourceItem> = emptyList(),
    val selectedEpgSourceId: String? = null,
    val providers: List<ProviderItem> = emptyList(),
    val m3uPlaylists: List<M3uPlaylistItem> = emptyList(),
    val zattooRemainingHours: Int? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

data class EpgSourceItem(val id: String, val name: String, val url: String)
data class ProviderItem(val id: String, val name: String, val loggedIn: Boolean, val loginRequired: Boolean)
data class M3uPlaylistItem(val id: String, val name: String, val enabled: Boolean, val url: String?)

class EpgSourceRepository {
    val sources: StateFlow<List<EpgSourceItem>> = MutableStateFlow(
        listOf(
            EpgSourceItem("tvmaze_de", "TVMaze (DE)", "https://api.tvmaze.com"),
            EpgSourceItem("wikipedia_de", "Wikipedia (DE)", "https://de.wikipedia.org")
        )
    )
    fun selectSource(id: String) {}
}

class TvProviderRepository {
    val providers: StateFlow<List<ProviderItem>> = MutableStateFlow(
        listOf(
            ProviderItem("ard", "ARD Mediathek", false, true),
            ProviderItem("zdf", "ZDF Mediathek", false, true),
            ProviderItem("pluto_tv", "Pluto TV", true, false),
            ProviderItem("zattoo", "Zattoo TV", false, true)
        )
    )
    fun login(providerId: String) {}
}

class M3uPlaylistRepository {
    val playlists: StateFlow<List<M3uPlaylistItem>> = MutableStateFlow(
        listOf(
            M3uPlaylistItem("m3u_1", "Eigene Senderliste", true, "https://example.com/playlist.m3u")
        )
    )
    fun togglePlaylist(id: String) {}
    fun reloadPlaylist(id: String) {}
    fun removePlaylist(id: String) {}
    fun addPlaylist(item: M3uPlaylistItem) {}
}

@HiltViewModel
class LiveTvSettingsViewModel @Inject constructor() : ViewModel() {

    private val epgRepository = EpgSourceRepository()
    private val providerRepository = TvProviderRepository()
    private val m3uRepository = M3uPlaylistRepository()

    private val _uiState = MutableStateFlow(LiveTvSettingsUiState())
    val uiState: StateFlow<LiveTvSettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            val epgSources = epgRepository.sources.value
            val providers = providerRepository.providers.value
            val m3uPlaylists = m3uRepository.playlists.value
            val zattooHours = if (providers.any { it.id == "zattoo" }) 24 else null

            _uiState.value = _uiState.value.copy(
                epgSources = epgSources,
                providers = providers,
                m3uPlaylists = m3uPlaylists,
                selectedEpgSourceId = epgSources.firstOrNull()?.id,
                zattooRemainingHours = zattooHours,
                isLoading = false
            )
        }
    }

    fun onEpgSourceSelected(id: String) {
        epgRepository.selectSource(id)
        _uiState.value = _uiState.value.copy(selectedEpgSourceId = id)
    }

    fun onProviderLogin(providerId: String) {
        providerRepository.login(providerId)
        _uiState.value = _uiState.value.copy(
            providers = _uiState.value.providers.map { p ->
                if (p.id == providerId) p.copy(loggedIn = true) else p
            }
        )
    }

    fun onToggleM3uPlaylist(id: String) {
        _uiState.value = _uiState.value.copy(
            m3uPlaylists = _uiState.value.m3uPlaylists.map { p ->
                if (p.id == id) p.copy(enabled = !p.enabled) else p
            }
        )
    }

    fun onReloadM3uPlaylist(id: String) {
        m3uRepository.reloadPlaylist(id)
    }

    fun onRemoveM3uPlaylist(id: String) {
        m3uRepository.removePlaylist(id)
        _uiState.value = _uiState.value.copy(
            m3uPlaylists = _uiState.value.m3uPlaylists.filter { it.id != id }
        )
    }

    fun onAddM3uPlaylist() {
        val newId = "m3u_${System.currentTimeMillis()}"
        _uiState.value = _uiState.value.copy(
            m3uPlaylists = _uiState.value.m3uPlaylists + M3uPlaylistItem(newId, "Neue Playlist", false, null)
        )
    }
}

@Composable
fun LiveTvSettingsScreen(
    viewModel: LiveTvSettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    TvTheme {
        Scaffold(
            topBar = {
                TopAppBar(title = { Text(text = "Live-TV-Einstellungen") })
            }
        ) { paddingValues: PaddingValues ->
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    stickyHeader {
                        Text(
                            text = "EPG-Quellen",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                    }
                    items(items = uiState.epgSources, key = { it.id }) { source ->
                        ListItem(
                            modifier = Modifier.fillMaxWidth(),
                            selected = uiState.selectedEpgSourceId == source.id,
                            onClick = { viewModel.onEpgSourceSelected(source.id) },
                            leadingContent = {
                                RadioButton(
                                    selected = uiState.selectedEpgSourceId == source.id,
                                    onClick = { viewModel.onEpgSourceSelected(source.id) }
                                )
                            }
                        ) {
                            Text(text = source.name)
                        }
                    }

                    stickyHeader {
                        Text(
                            text = "Anbieter",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                    }
                    items(items = uiState.providers, key = { it.id }) { provider ->
                        ListItem(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (provider.loginRequired && !provider.loggedIn) {
                                    viewModel.onProviderLogin(provider.id)
                                }
                            },
                            trailingContent = {
                                if (provider.loginRequired) {
                                    if (provider.loggedIn) {
                                        Text(
                                            text = "Angemeldet",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    } else {
                                        Button(onClick = { viewModel.onProviderLogin(provider.id) }) {
                                            Text(text = "Anmelden")
                                        }
                                    }
                                }
                            }
                        ) {
                            Text(text = provider.name)
                        }
                    }

                    stickyHeader {
                        Text(
                            text = "Eigene M3U-Playlisten",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                    }
                    items(items = uiState.m3uPlaylists, key = { it.id }) { playlist ->
                        ListItem(
                            modifier = Modifier.fillMaxWidth(),
                            leadingContent = {
                                Checkbox(
                                    checked = playlist.enabled,
                                    onCheckedChange = { viewModel.onToggleM3uPlaylist(playlist.id) }
                                )
                            },
                            trailingContent = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = { viewModel.onReloadM3uPlaylist(playlist.id) }) {
                                        Text(text = "Aktualisieren")
                                    }
                                    TextButton(onClick = { viewModel.onRemoveM3uPlaylist(playlist.id) }) {
                                        Text(text = "Entfernen")
                                    }
                                }
                            }
                        ) {
                            Column {
                                Text(text = playlist.name)
                                playlist.url?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    stickyHeader {
                        Text(
                            text = "Zattoo",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                    }
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(text = "Verbleibende Stunden")
                                uiState.zattooRemainingHours?.let { hours ->
                                    Text(text = "$hours Std.", style = MaterialTheme.typography.bodyLarge)
                                } ?: run {
                                    Text(text = "Nicht verfügbar", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }

                    stickyHeader {
                        Text(
                            text = "Aktionen",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                    }
                    item {
                        Button(
                            onClick = { viewModel.onAddM3uPlaylist() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = "M3U-Playlist hinzufügen")
                        }
                    }
                }
            }
        }
    }
}
