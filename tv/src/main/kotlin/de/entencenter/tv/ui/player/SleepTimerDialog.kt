package de.entencenter.tv.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun SleepTimerDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    remainingSeconds: Long,
    isRunning: Boolean,
    onMinutesSelected: (Int) -> Unit,
    onStartStop: () -> Unit
) {
    if (!show) {
        return
    }

    val minutesOptions = listOf(5, 10, 15, 20, 30, 45, 60, 90, 120)
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x80000000))
            .clickable { onDismissRequest() }
    ) {
        Column(
            modifier = Modifier
                .width(560.dp)
                .background(MaterialTheme.colorScheme.surface)
                .padding(24.dp)
                .align(Alignment.Center)
                .clickable { }
        ) {
            Text(
                text = "Einschlaf-Timer",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            val remainingText = buildString {
                if (isRunning) {
                    append("Läuft: ")
                    if (remainingSeconds > 0) {
                        val m = remainingSeconds / 60
                        val s = remainingSeconds % 60
                        append("$m min ")
                        if (s > 0) {
                            append("$s s ")
                        }
                        append("verbleibend")
                    } else {
                        append("weniger als eine Minute")
                    }
                } else {
                    append("Inaktiv")
                }
            }
            Text(
                text = remainingText,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            Text(
                text = "Dauer wählen",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            minutesOptions.chunked(3).forEachIndexed { rowIndex, chunk ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    chunk.forEachIndexed { colIndex, minutes ->
                        val isFirst = rowIndex == 0 && colIndex == 0
                        Button(
                            onClick = { onMinutesSelected(minutes) },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(if (isFirst) focusRequester else FocusRequester())
                        ) {
                            Text(text = "$minutes min")
                        }
                    }
                }
            }

            Button(
                onClick = { onMinutesSelected(0) },
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            ) {
                Text(text = "Aus")
            }

            Spacer(modifier = Modifier.height(16.dp))

            val actionText = if (isRunning) "Stoppen" else "Starten"
            Button(
                onClick = { onStartStop() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Text(text = actionText)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onDismissRequest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Abbrechen")
            }
        }
    }
}
