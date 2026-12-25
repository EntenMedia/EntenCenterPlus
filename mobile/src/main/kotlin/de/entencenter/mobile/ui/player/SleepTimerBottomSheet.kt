package de.entencenter.mobile.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import de.entencenter.mobile.R

@Composable
fun SleepTimerBottomSheet(
    onDismissRequest: () -> Unit,
    onStartTimer: (minutes: Int, smartHome: Boolean) -> Unit,
    onStopTimer: () -> Unit,
    initialMinutes: Int = 0,
    isRunning: Boolean = false,
    remainingSeconds: Long = 0,
    smartHomeEnabled: Boolean = false,
    onSmartHomeChanged: (Boolean) -> Unit = {}
) {
    var minutes by remember { mutableIntStateOf(initialMinutes) }
    var customMinutes by remember { mutableStateOf("") }
    var isSmartHome by remember { mutableStateOf(smartHomeEnabled) }

    LaunchedEffect(initialMinutes) {
        minutes = initialMinutes
    }
    LaunchedEffect(smartHomeEnabled) {
        isSmartHome = smartHomeEnabled
    }

    val presets = listOf(5, 10, 15, 20, 30, 45, 60, 90, 120)
    val effectiveMinutes: Int
        get() = if (minutes > 0) minutes else customMinutes.toIntOrNull() ?: 0
    val totalSeconds = effectiveMinutes * 60
    val progress: Float
        get() = if (totalSeconds > 0 && remainingSeconds >= 0) {
            1f - (remainingSeconds.coerceAtMost(totalSeconds.toLong()).toFloat() / totalSeconds.toFloat())
        } else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(id = R.string.sleep_timer_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = stringResource(id = R.string.sleep_timer_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 20.dp)
        )

        // Voreinstellungen
        Text(
            text = stringResource(id = R.string.sleep_timer_presets),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        LazyColumn(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(presets, key = { it }) { preset ->
                val isSelected = effectiveMinutes == preset
                Button(
                    onClick = {
                        minutes = preset
                        customMinutes = ""
                    },
                    enabled = !isRunning,
                    modifier = Modifier.width(72.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        contentColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                ) {
                    Text(
                        text = "$preset ${stringResource(id = R.string.sleep_timer_minutes_short)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Benutzerdefiniert
        Text(
            text = stringResource(id = R.string.sleep_timer_custom),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = customMinutes,
                onValueChange = {
                    customMinutes = it
                    minutes = 0
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
                label = { Text(text = stringResource(id = R.string.sleep_timer_minutes)) },
                trailingIcon = {
                    if (customMinutes.isNotEmpty()) {
                        IconButton(onClick = { customMinutes = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null
                            )
                        }
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Smart-Home
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Switch(
                checked = isSmartHome,
                onCheckedChange = { value ->
                    isSmartHome = value
                    onSmartHomeChanged(value)
                },
                enabled = !isRunning
            )
            Text(
                text = stringResource(id = R.string.sleep_timer_smart_home),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 12.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Aktiver Timer
        AnimatedVisibility(
            visible = isRunning,
            enter = expandVertically()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                val remMin = (remainingSeconds / 60).coerceAtLeast(0)
                val remSec = (remainingSeconds % 60).coerceAtLeast(0)
                Text(
                    text = stringResource(
                        id = R.string.sleep_timer_remaining,
                        remMin.toInt(),
                        remSec.toInt()
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                LinearProgressIndicator(
                    progress = progress,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Aktionen
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                onClick = onDismissRequest,
                enabled = !isRunning
            ) {
                Text(text = stringResource(id = android.R.string.cancel))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    if (isRunning) {
                        onStopTimer()
                    } else if (effectiveMinutes > 0) {
                        onStartTimer(effectiveMinutes, isSmartHome)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    contentColor = if (isRunning) {
                        MaterialTheme.colorScheme.onError
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    }
                )
            ) {
                Text(
                    text = if (isRunning) {
                        stringResource(id = R.string.sleep_timer_stop)
                    } else {
                        stringResource(id = R.string.sleep_timer_start)
                    }
                )
            }
        }
    }
}
