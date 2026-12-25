package de.entencenter.mobile.ui.notification

import android.app.Application
import androidx.hilt.lifecycle.HiltViewModel
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationViewModel @Inject constructor(
    application: Application,
    private val notificationRepository: NotificationRepository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(NotificationUiState())
    val uiState: StateFlow<NotificationUiState> = _uiState.asStateFlow()

    val unreadCount: StateFlow<Int> = _uiState
        .map { it.unreadCount }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    init {
        viewModelScope.launch {
            notificationRepository.getNotifications().collect { notifications ->
                _uiState.update { current ->
                    current.copy(notifications = notifications, isLoading = false)
                }
            }
        }

        viewModelScope.launch {
            notificationRepository.getUnreadCount().collect { count ->
                _uiState.update { current ->
                    current.copy(unreadCount = count)
                }
            }
        }

        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { current ->
                current.copy(isLoading = true, error = null)
            }
            try {
                notificationRepository.refresh()
            } catch (e: Exception) {
                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        error = e.message ?: "Benachrichtigungen konnten nicht geladen werden"
                    )
                }
            }
        }
    }

    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            try {
                notificationRepository.markAsRead(notificationId)
            } catch (e: Exception) {
                _uiState.update { current ->
                    current.copy(error = e.message ?: "Benachrichtigung konnte nicht als gelesen markiert werden")
                }
            }
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            try {
                notificationRepository.markAllAsRead()
            } catch (e: Exception) {
                _uiState.update { current ->
                    current.copy(error = e.message ?: "Benachrichtigungen konnten nicht als gelesen markiert werden")
                }
            }
        }
    }

    fun deleteNotification(notificationId: String) {
        viewModelScope.launch {
            try {
                notificationRepository.deleteNotification(notificationId)
            } catch (e: Exception) {
                _uiState.update { current ->
                    current.copy(error = e.message ?: "Benachrichtigung konnte nicht gelöscht werden")
                }
            }
        }
    }
}

interface NotificationRepository {
    fun getNotifications(): Flow<List<NotificationItem>>
    fun getUnreadCount(): Flow<Int>
    suspend fun markAsRead(notificationId: String)
    suspend fun markAllAsRead()
    suspend fun deleteNotification(notificationId: String)
    suspend fun refresh()
}

data class NotificationItem(
    val id: String,
    val title: String,
    val message: String,
    val timestamp: Long,
    val type: NotificationType,
    val isRead: Boolean = false,
    val deepLink: String? = null,
    val imageUrl: String? = null
)

data class NotificationUiState(
    val notifications: List<NotificationItem> = emptyList(),
    val unreadCount: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null
)

enum class NotificationType {
    SERIES_START,
    FILM_START,
    NEW_NAS_CONTENT,
    ADMIN_MESSAGE,
    SYSTEM
}
