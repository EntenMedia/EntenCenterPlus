package de.entencenter.tv.ui.notification

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.entencenter.core.data.model.Notification
import de.entencenter.tv.ui.common.EmptyState
import de.entencenter.tv.ui.common.ErrorState
import de.entencenter.tv.ui.common.LoadingState

@Composable
fun NotificationScreen(
    viewModel: NotificationViewModel = hiltViewModel(),
    onClose: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.isLoading) {
        LoadingState(
            onRetry = { viewModel.refresh() }
        )
    } else if (uiState.error != null) {
        ErrorState(
            message = uiState.error ?: "",
            onRetry = { viewModel.refresh() },
            onClose = onClose
        )
    } else {
        NotificationContent(
            viewModel = viewModel,
            notifications = uiState.notifications,
            onDismiss = { id ->
                uiState.notifications.firstOrNull { it.id == id }?.let { viewModel.dismiss(it) }
            },
            onMarkRead = { id ->
                uiState.notifications.firstOrNull { it.id == id }?.let { viewModel.markAsRead(it) }
            },
            onClick = { notification ->
                viewModel.open(notification)
                onClose()
            },
            onClose = onClose
        )
    }
}

@Composable
private fun NotificationContent(
    viewModel: NotificationViewModel,
    notifications: List<Notification>,
    onDismiss: (String) -> Unit,
    onMarkRead: (String) -> Unit,
    onClick: (Notification) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        TopAppBar(
            title = {
                Text(text = "Benachrichtigungen", style = MaterialTheme.typography.large)
            },
            navigationIcon = {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Zurück"
                    )
                }
            },
            actions = {
                IconButton(onClick = { viewModel.refresh() }) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Aktualisieren"
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (notifications.isEmpty()) {
            EmptyState(
                title = "Keine Benachrichtigungen",
                description = "Es liegen derzeit keine neuen Benachrichtigungen vor.",
                onClose = onClose
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = notifications,
                    key = { it.id }
                ) { notification ->
                    NotificationRow(
                        notification = notification,
                        onDismiss = { onDismiss(notification.id) },
                        onMarkRead = { onMarkRead(notification.id) },
                        onClick = { onClick(notification) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(
    notification: Notification,
    onDismiss: () -> Unit,
    onMarkRead: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (notification.isRead) Color.Transparent else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
        )
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            Checkbox(
                checked = notification.isRead,
                onCheckedChange = { onMarkRead() },
                modifier = Modifier.align(Alignment.CenterVertically)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = notification.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = notification.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = androidx.compose.foundation.layout.Overflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = formatTime(notification.timestampMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Benachrichtigung entfernen"
                )
            }
        }
    }
}

private fun formatTime(timestampMs: Long): String {
    return java.text.SimpleDateFormat("HH:mm", java.util.Locale.GERMANY).format(java.util.Date(timestampMs))
}
