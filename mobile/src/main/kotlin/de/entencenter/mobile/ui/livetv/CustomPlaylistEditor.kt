package de.entencenter.mobile.ui.livetv

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.LocalContext
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.livetv.model.CustomM3uPlaylist
import java.util.UUID

@Composable
fun CustomPlaylistEditor(
    existingPlaylist: CustomM3uPlaylist? = null,
    onSave: (CustomM3uPlaylist) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val pickFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            localFileUri = uri
            selectedFileName = uri.lastPathSegment
                ?: uri.pathSegments.lastOrNull()
                ?: uri.toString()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                activity?.contentResolver?.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
    }

    var name by remember { mutableStateOf(existingPlaylist?.name ?: "") }
    var url by remember { mutableStateOf(existingPlaylist?.url ?: "") }
    var isActive by remember { mutableStateOf(existingPlaylist?.isActive ?: true) }
    var refreshInterval by remember { mutableStateOf(existingPlaylist?.refreshIntervalMinutes?.toString() ?: "") }
    var epgUrl by remember { mutableStateOf(existingPlaylist?.epgUrl ?: "") }
    var localFileUri by remember { mutableStateOf(existingPlaylist?.localFilePath?.let { Uri.parse(it) }) }
    var selectedFileName by remember { mutableStateOf(existingPlaylist?.localFilePath?.substringAfterLast("/")) }
    var error by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val canSave = name.isNotBlank() && (url.isNotBlank() || localFileUri != null)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = if (existingPlaylist == null) "Neue M3U-Playlist" else "M3U-Playlist bearbeiten",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        OutlinedTextField(
            value = TextFieldValue(name),
            onValueChange = { name = it.text },
            label = { Text(text = "Name") },
            placeholder = { Text(text = "z. B. Meine Sender") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            singleLine = true
        )

        OutlinedTextField(
            value = TextFieldValue(url),
            onValueChange = { url = it.text },
            label = { Text(text = "Playlist-URL") },
            placeholder = { Text(text = "https://example.com/playlist.m3u") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Lokale Datei:",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    pickFileLauncher.launch(
                        arrayOf(
                            "application/x-mpegURL",
                            "audio/mpegurl",
                            "text/plain",
                            "*/*"
                        )
                    )
                },
                enabled = !isSaving
            ) {
                Text(text = "Auswählen")
            }
            if (localFileUri != null) {
                Text(
                    text = selectedFileName ?: "Datei ausgewählt",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                )
                Button(
                    onClick = {
                        localFileUri = null
                        selectedFileName = null
                    }
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null)
                }
            }
        }

        OutlinedTextField(
            value = TextFieldValue(refreshInterval),
            onValueChange = { refreshInterval = it.text },
            label = { Text(text = "Aktualisierungsintervall (Minuten, optional)") },
            placeholder = { Text(text = "z. B. 1440") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )

        OutlinedTextField(
            value = TextFieldValue(epgUrl),
            onValueChange = { epgUrl = it.text },
            label = { Text(text = "XMLTV EPG-URL (optional)") },
            placeholder = { Text(text = "https://example.com/epg.xml") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isActive,
                onCheckedChange = { isActive = it }
            )
            Text(
                text = "Playlist aktiv",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        error?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                onClick = { onCancel() },
                enabled = !isSaving
            ) {
                Text(text = "Abbrechen")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    if (!canSave) return@Button
                    error = null
                    isSaving = true
                    val interval = refreshInterval.trim().takeIf { it.isNotBlank() }?.toIntOrNull()
                    val playlist = CustomM3uPlaylist(
                        id = existingPlaylist?.id ?: UUID.randomUUID().toString(),
                        name = name.trim(),
                        url = url.trim().takeIf { it.isNotBlank() },
                        localFilePath = localFileUri?.toString(),
                        isActive = isActive,
                        refreshIntervalMinutes = interval,
                        epgUrl = epgUrl.trim().takeIf { it.isNotBlank() }
                    )
                    onSave(playlist)
                    isSaving = false
                },
                enabled = canSave && !isSaving
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                } else {
                    Text(text = if (existingPlaylist == null) "Hinzufügen" else "Speichern")
                }
            }
        }
    }
}
