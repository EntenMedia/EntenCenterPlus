package de.entencenter.mobile.ui.notification

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.NotificationOff
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.collectAsStateWithLifecycle
import de.entencenter.mobile.ui.common.EmptyState
import de.entencenter.mobile.ui.common.ErrorState
import de.entencenter.mobile.ui.common.LoadingState
import de.entencenter.mobile.ui.theme.MobileTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationScreen(
    onNotificationClick: (NotificationItem) -> Unit = {},
    viewModel: NotificationViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    MobileTheme {
        Scaffold(
            topBar = {
                NotificationTopAppBar(
                    onMarkAllAsRead = { viewModel.markAllAsRead() },
                    onRefresh = { viewModel.refresh() }
                )
            },
            floatingActionButton = {
                if (state.notifications.any { !it.isRead }) {
                    ExtendedFloatingActionButton(
                        icon = { Icon(imageVector = CheckCircle, contentDescription = "Alle als gelesen markieren") },
                        text = { Text("Alle als gelesen") },
                        onClick = { viewModel.markAllAsRead() }
                    )
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            when {
                state.isLoading -> LoadingState(modifier = Modifier.fillMaxSize())
                state.error != null -> ErrorState(
                    message = state.error ?: "Unbekannter Fehler",
                    onRetry = { viewModel.refresh() },
                    modifier = Modifier.fillMaxSize()
                )
                state.notifications.isEmpty() -> EmptyState(
                    icon = { Icon(imageVector = NotificationOff, contentDescription = null) },
                    title = "Keine Benachrichtigungen",
                    description = "Es liegen derzeit keine neuen Benachrichtigungen vor.",
                    modifier = Modifier.padding(innerPadding)
                )
                else -> NotificationList(
                    notifications = state.notifications,
                    onItemClick = { item ->
                        viewModel.markAsRead(item.id)
                        onNotificationClick(item)
                    },
                    onDelete = { id -> viewModel.deleteNotification(id) },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun NotificationTopAppBar(
    onMarkAllAsRead: () -> Unit,
    onRefresh: () -> Unit
) {
    TopAppBar(
        title = { Text(text = "Benachrichtigungen") },
        actions = {
            IconButton(onClick = onRefresh) {
                Icon(imageVector = Refresh, contentDescription = "Aktualisieren")
            }
            IconButton(onClick = onMarkAllAsRead) {
                Icon(imageVector = CheckCircle, contentDescription = "Alle als gelesen markieren")
            }
        },
        colors = TopAppBarDefaults.mediumContainerTopAppBarColors()
    )
}

@Composable
private fun NotificationList(
    notifications: List<NotificationItem>,
    onItemClick: (NotificationItem) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(
            items = notifications,
            key = { it.id }
        ) { notification ->
            NotificationItemRow(
                notification = notification,
                onClick = { onItemClick(notification) },
                onDelete = { onDelete(notification.id) }
            )
        }
    }
}

@Composable
private fun NotificationItemRow(
    notification: NotificationItem,
    onClick: () -> Unit,
    onDelete: (String) -> Unit
) {
    val isRead = notification.isRead
    val containerColor = if (isRead) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.12f)
    }

    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = if (isRead) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NotificationTypeIcon(type = notification.type)

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = notification.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (isRead) FontWeight.Normal else FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = notification.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatTimeAgo(timestamp = notification.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(onClick = { onDelete(notification.id) }) {
                Icon(
                    imageVector = Delete,
                    contentDescription = "Benachrichtigung löschen",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun NotificationTypeIcon(type: NotificationType) {
    val (imageVector, tint) = when (type) {
        NotificationType.SERIES_START -> PlayCircleOutline to MaterialTheme.colorScheme.primary
        NotificationType.MOVIE_START -> PlayCircleOutline to MaterialTheme.colorScheme.primary
        NotificationType.NEW_NAS_CONTENT -> Folder to MaterialTheme.colorScheme.secondary
        NotificationType.ADMIN_MESSAGE -> Email to MaterialTheme.colorScheme.tertiary
    }

    Icon(
        imageVector = imageVector,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(24.dp)
    )
}

private fun formatTimeAgo(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diffMs = now - timestamp
    val diffMin = diffMs / (1000 * 60)
    val diffHour = diffMin / 60
    val diffDay = diffHour / 24

    return when {
        diffMin < 1 -> "gerade eben"
        diffMin < 60 -> "vor $diffMin Min."
        diffHour < 24 -> "vor $diffHour Std."
        diffDay < 7 -> "vor $diffDay Tagen"
        else -> {
            SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)
                .format(Date(timestamp))
        }
    }
}
