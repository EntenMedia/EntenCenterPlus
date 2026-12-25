package de.entencenter.tv.ui.livetv

import androidx.compose.foundation.clickable.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.tv.material3.TextButton
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.model.Program
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.coerceAtLeast
import kotlin.math.coerceIn

@Composable
fun EpgOverlay(
    channel: Channel?,
    currentProgram: Program?,
    nextProgram: Program?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (isActive) {
            delay(1000)
            nowMillis = System.currentTimeMillis()
        }
    }

    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.GERMAN)
        .withZone(ZoneId.systemDefault())

    val progress: Float = if (currentProgram != null) {
        val start = currentProgram.startTime.toEpochMilli()
        val end = currentProgram.endTime.toEpochMilli()
        if (end > start) {
            ((nowMillis - start).toFloat() / (end - start)).coerceIn(0f, 1f)
        } else {
            0f
        }
    } else {
        0f
    }

    val remainingMinutes: Long = if (currentProgram != null) {
        val remaining = (currentProgram.endTime.toEpochMilli() - nowMillis) / (1000 * 60)
        remaining.coerceAtLeast(0)
    } else {
        0
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xDD000000))
                .clickable(onClick = onClose)
        )

        Box(
            modifier = Modifier
                .padding(32.dp)
                .fillMaxWidth(0.85f)
                .background(MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(Color(0x33FFFFFF))
                    )
                    Column {
                        Text(
                            text = channel?.name ?: "Unbekannter Sender",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = channel?.providerId ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = onClose) {
                        Text(text = "Schließen")
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                currentProgram?.let { program ->
                    Column {
                        Text(
                            text = "Jetzt",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = program.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        program.description?.let { description ->
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text =
                                    "${timeFormatter.format(program.startTime)} – ${timeFormatter.format(program.endTime)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Noch $remainingMinutes Min.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .padding(top = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(progress)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f - progress)
                                    .background(Color(0x33FFFFFF))
                            )
                        }
                    }
                }

                nextProgram?.let { next ->
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Als Nächstes",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = timeFormatter.format(next.startTime),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = next.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
