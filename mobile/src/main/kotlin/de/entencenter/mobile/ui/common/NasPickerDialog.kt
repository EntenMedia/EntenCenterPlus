package de.entencenter.mobile.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextOverflow
import androidx.compose.ui.unit.dp

data class NasDeviceInfo(
    val id: String,
    val name: String,
    val address: String,
    val protocol: String,
    val isOnline: Boolean,
    val lastUsedAt: Long = 0
)

@Composable
fun NasPickerDialog(
    nasList: List<NasDeviceInfo>,
    onNasSelected: (NasDeviceInfo) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "NAS auswählen",
    confirmLabel: String = "Verbinden",
    cancelLabel: String = "Abbrechen"
) {
    var selectedNas by remember { mutableStateOf<NasDeviceInfo?>(null) }

    val colors = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            FilledButton(
                onClick = {
                    selectedNas?.let { onNasSelected(it) }
                },
                enabled = selectedNas != null
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(cancelLabel)
            }
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.onSurface
            )
        },
        text = {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) {
                if (nasList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 24.dp)
                    ) {
                        Text(
                            text = "Keine NAS-Systeme verfügbar",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .maxHeight(400.dp)
                    ) {
                        items(
                            items = nasList,
                            key = { it.id }
                        ) { nas ->
                            NasPickerRow(
                                nas = nas,
                                isSelected = selectedNas?.id == nas.id,
                                onClick = {
                                    selectedNas = nas
                                },
                                colors = colors
                            )
                            Divider()
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun NasPickerRow(
    nas: NasDeviceInfo,
    isSelected: Boolean,
    onClick: () -> Unit,
    colors: ColorScheme
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clickable(
                enabled = nas.isOnline,
                onClick = onClick,
                role = Role.RadioButton
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = isSelected,
            onClick = { if (nas.isOnline) onClick() },
            colors = RadioButtonDefaults.colors(
                unselectedColor = if (nas.isOnline) colors.onSurfaceVariant else colors.onSurface.copy(alpha = 0.32f),
                selectedColor = colors.primary
            )
        )
        Column(
            modifier = Modifier.weight(1f).padding(start = 12.dp)
        ) {
            Text(
                text = nas.name,
                style = MaterialTheme.typography.bodyLarge,
                color = if (nas.isOnline) colors.onSurface else colors.onSurface.copy(alpha = 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${nas.address} · ${nas.protocol}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!nas.isOnline) {
            Text(
                text = "Offline",
                style = MaterialTheme.typography.bodySmall,
                color = colors.error
            )
        }
    }
}
