package de.entencenter.tv.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focus.focusable
import androidx.compose.foundation.focus.onFocusChanged
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RectangleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import de.entencenter.core.network.nas.NasDevice
import de.entencenter.tv.ui.nas.NasViewModel

@Composable
fun NasPickerDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onNasSelected: (NasDevice) -> Unit,
    viewModel: NasViewModel
) {
    if (!visible) return

    val devices by viewModel.devices.collectAsState(initial = emptyList())
    val selected by viewModel.selectedDevice.collectAsState(initial = null)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x80000000))
            .clickable { onDismiss() }
    ) {
        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .width(720.dp)
                .padding(16.dp)
                .clickable { },
            shape = MaterialTheme.shapes.medium
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "NAS auswählen",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                if (devices.isEmpty()) {
                    Text(
                        text = "Keine NAS gefunden. Fügen Sie eine neue NAS hinzu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 360.dp)
                    ) {
                        items(
                            items = devices,
                            key = { it.id }
                        ) { device ->
                            val isSelected = selected?.id == device.id
                            var isFocused by remember(device.id) { mutableStateOf(false) }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .padding(horizontal = 8.dp)
                                    .focusable()
                                    .onFocusChanged { focused -> isFocused = focused }
                                    .clickable {
                                        viewModel.select(device)
                                    }
                                    .border(
                                        if (isSelected || isFocused) 2.dp else 0.dp,
                                        MaterialTheme.colorScheme.primary,
                                        RectangleShape
                                    )
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else if (isFocused) MaterialTheme.colorScheme.surfaceContainer
                                        else Color.Transparent
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = device.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${device.address}:${device.port}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = { onDismiss() },
                        modifier = Modifier.widthIn(min = 120.dp)
                    ) {
                        Text(text = "Abbrechen")
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = { viewModel.addNas() },
                        modifier = Modifier.widthIn(min = 120.dp)
                    ) {
                        Text(text = "Hinzufügen")
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            selected?.let { onNasSelected(it) }
                        },
                        enabled = selected != null,
                        modifier = Modifier.widthIn(min = 120.dp)
                    ) {
                        Text(text = "Verbinden")
                    }
                }
            }
        }
    }
}
