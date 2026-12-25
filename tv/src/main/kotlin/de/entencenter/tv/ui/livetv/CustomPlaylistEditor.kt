package de.entencenter.tv.ui.livetv

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material.Button
import androidx.tv.material.Checkbox
import androidx.tv.material.MaterialTheme
import androidx.tv.material.RadioButton
import androidx.tv.material.Scaffold
import androidx.tv.material.Text
import androidx.tv.material.TextField
import androidx.tv.material.TopAppBar
import de.entencenter.core.data.livetv.local.dao.CustomPlaylistDao
import de.entencenter.core.data.livetv.model.CustomM3uPlaylist
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CustomPlaylistEditorUiState(
    val name: String = "",
    val url: String = "",
    val localFilePath: String = "",
    val epgUrl: String = "",
    val reloadIntervalMinutes: Int = 60,
    val isEnabled: Boolean = true,
    val isFileMode: Boolean = false,
    val playlist: CustomM3uPlaylist? = null,
    val error: String? = null,
    val isSaving: Boolean = false
)

@HiltViewModel
class CustomPlaylistViewModel @Inject constructor(
    private val customPlaylistDao: CustomPlaylistDao
) : ViewModel() {

    private val _uiState = mutableStateOf(CustomPlaylistEditorUiState())
    val uiState = _uiState.asState()

    fun onNameChanged(value: String) {
        _uiState.value = _uiState.value.copy(name = value, error = null)
    }

    fun onUrlChanged(value: String) {
        _uiState.value = _uiState.value.copy(url = value, error = null)
    }

    fun onEpgUrlChanged(value: String) {
        _uiState.value = _uiState.value.copy(epgUrl = value, error = null)
    }

    fun onReloadIntervalChanged(value: Int) {
        _uiState.value = _uiState.value.copy(reloadIntervalMinutes = value.coerceAtLeast(1), error = null)
    }

    fun onEnabledChanged(value: Boolean) {
        _uiState.value = _uiState.value.copy(isEnabled = value, error = null)
    }

    fun onSourceChanged(isFileMode: Boolean) {
        _uiState.value = _uiState.value.copy(isFileMode = isFileMode, error = null)
    }

    fun onFileSelected(uri: Uri) {
        _uiState.value = _uiState.value.copy(localFilePath = uri.toString(), error = null)
    }

    private fun toPlaylist(): CustomM3uPlaylist {
        val state = _uiState.value
        return CustomM3uPlaylist(
            id = state.playlist?.id,
            name = state.name,
            url = if (state.isFileMode) null else state.url.takeIf { it.isNotBlank() },
            localFilePath = if (state.isFileMode) state.localFilePath.takeIf { it.isNotBlank() } else null,
            epgUrl = state.epgUrl.takeIf { it.isNotBlank() },
            reloadIntervalMinutes = state.reloadIntervalMinutes,
            isEnabled = state.isEnabled
        )
    }

    fun onSavePlaylist() {
        val state = _uiState.value
        if (state.name.isBlank()) {
            _uiState.value = state.copy(error = "Name ist erforderlich")
            return
        }
        if (state.isFileMode && state.localFilePath.isBlank()) {
            _uiState.value = state.copy(error = "Bitte wählen Sie eine Datei aus")
            return
        }
        if (!state.isFileMode && state.url.isBlank()) {
            _uiState.value = state.copy(error = "URL ist erforderlich")
            return
        }
        _uiState.value = state.copy(isSaving = true, error = null)
        viewModelScope.launch {
            try {
                val playlist = toPlaylist()
                val newId = if (state.playlist?.id == null) {
                    customPlaylistDao.insert(playlist)
                } else {
                    customPlaylistDao.update(playlist.copy(id = state.playlist!!.id))
                    state.playlist!!.id
                }
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    playlist = playlist.copy(id = newId),
                    error = null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    error = "Speichern fehlgeschlagen: ${e.message ?: e.toString()}"
                )
            }
        }
    }

    fun onDeletePlaylist() {
        val state = _uiState.value
        val playlist = state.playlist ?: return
        _uiState.value = state.copy(isSaving = true, error = null)
        viewModelScope.launch {
            try {
                customPlaylistDao.delete(playlist)
                _uiState.value = _uiState.value.copy(isSaving = false, error = null)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    error = "Löschen fehlgeschlagen: ${e.message ?: e.toString()}"
                )
            }
        }
    }
}

@Composable
fun CustomPlaylistEditor(
    viewModel: CustomPlaylistViewModel = hiltViewModel(),
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.onFileSelected(it) }
    }

    val isEditMode = uiState.playlist != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) "M3U-Playlist bearbeiten" else "Neue M3U-Playlist"
                    )
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            Button(onClick = onNavigateUp) {
                Text(text = "Zurück")
            }

            Text(
                text = "Einstellungen",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp)
            )

            Row(
                modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Quelle:", modifier = Modifier.weight(1f))
                Row {
                    RadioButton(
                        selected = !uiState.isFileMode,
                        onClick = { viewModel.onSourceChanged(false) }
                    ) {
                        Text(text = "URL")
                    }
                    RadioButton(
                        selected = uiState.isFileMode,
                        onClick = { viewModel.onSourceChanged(true) }
                    ) {
                        Text(text = "Datei")
                    }
                }
            }

            TextField(
                label = { Text(text = "Name") },
                value = uiState.name,
                onValueChange = { viewModel.onNameChanged(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, top = 16.dp)
            )

            if (uiState.isFileMode) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.localFilePath.takeIf { it.isNotBlank() } ?: "Keine Datei ausgewählt",
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "*/*"
                        }
                        fileLauncher.launch(intent)
                    }) {
                        Text(text = "Datei auswählen")
                    }
                }
            } else {
                TextField(
                    label = { Text(text = "Stream-URL") },
                    value = uiState.url,
                    onValueChange = { viewModel.onUrlChanged(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, top = 16.dp)
                )
            }

            TextField(
                label = { Text(text = "EPG-URL (optional)") },
                value = uiState.epgUrl,
                onValueChange = { viewModel.onEpgUrlChanged(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, top = 16.dp)
            )

            Row(
                modifier = Modifier.padding(horizontal = 16.dp, top = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Automatisch neu laden alle (Minuten):",
                    modifier = Modifier.weight(1f)
                )
                TextField(
                    value = uiState.reloadIntervalMinutes.toString(),
                    onValueChange = {
                        it.toIntOrNull()?.let { viewModel.onReloadIntervalChanged(it) }
                    },
                    modifier = Modifier.width(120.dp)
                )
            }

            Row(
                modifier = Modifier.padding(horizontal = 16.dp, top = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = uiState.isEnabled,
                    onCheckedChange = { viewModel.onEnabledChanged(it) }
                ) {
                    Text(text = "Playlist aktiviert")
                }
            }

            uiState.error?.let { error ->
                Text(
                    text = error,
                    modifier = Modifier.padding(horizontal = 16.dp, top = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp, top = 24.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(onClick = onNavigateUp) {
                    Text(text = "Abbrechen")
                }
                Spacer(modifier = Modifier.width(8.dp))
                if (isEditMode) {
                    Button(onClick = { viewModel.onDeletePlaylist() }) {
                        Text(text = "Löschen")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Button(
                    onClick = { viewModel.onSavePlaylist() },
                    enabled = uiState.name.isNotBlank() &&
                        (if (uiState.isFileMode) uiState.localFilePath.isNotBlank() else uiState.url.isNotBlank()) &&
                        !uiState.isSaving
                ) {
                    Text(text = if (uiState.isSaving) "Speichern..." else "Speichern")
                }
            }
        }
    }
}
