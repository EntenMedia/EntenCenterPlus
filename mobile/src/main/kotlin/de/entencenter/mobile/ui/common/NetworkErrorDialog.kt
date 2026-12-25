package de.entencenter.mobile.ui.common

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import de.entencenter.core.network.nas.NasException

@Composable
fun NetworkErrorDialog(
    show: Boolean = true,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    error: Throwable,
    title: String? = null
) {
    if (!show) return

    val displayTitle = title
        ?: when (error) {
            is NasException -> "NAS-Fehler"
            else -> "Netzwerkfehler"
        }
    val displayMessage = error.message ?: "Ein unbekannter Fehler ist aufgetreten."

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.error
            )
        },
        text = {
            Text(
                text = displayMessage,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(
                onClick = onRetry,
                colors = TextButtonDefaults.textButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Text(text = "Wiederholen")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onOpenSettings,
                colors = TextButtonDefaults.textButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            ) {
                Text(text = "Einstellungen")
            }
        }
    )
}
