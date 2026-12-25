package de.entencenter.tv.ui.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.components.SingletonComponent
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

enum class NotificationType {
    INFO, WARNING, ERROR, UPDATE, DOWNLOAD, PLAYBACK, SYSTEM
}

data class Notification(
    val id: String,
    val title: String,
    val message: String,
    val type: NotificationType,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

interface NotificationRepository {
    fun getNotifications(): Flow<List<Notification>>
    fun getUnreadCount(): Flow<Int>
    fun refreshNotifications()
    fun markAsRead(id: String)
    fun markAllAsRead()
    fun dismiss(id: String)
}

@Singleton
class InMemoryNotificationRepository @Inject constructor() : NotificationRepository {

    private val _notifications = MutableStateFlow<List<Notification>>(emptyList())

    override fun getNotifications(): Flow<List<Notification>> = _notifications.asStateFlow()

    override fun getUnreadCount(): Flow<Int> = _notifications.map { it.count { !it.isRead } }

    override fun refreshNotifications() {
    }

    override fun markAsRead(id: String) {
        _notifications.update { current ->
            current.map { notification ->
                if (notification.id == id) notification.copy(isRead = true) else notification
            }
        }
    }

    override fun markAllAsRead() {
        _notifications.update { current ->
            current.map { it.copy(isRead = true) }
        }
    }

    override fun dismiss(id: String) {
        _notifications.update { current ->
            current.filter { it.id != id }
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
object NotificationRepositoryModule {

    @Provides
    @Singleton
    fun provideNotificationRepository(repository: InMemoryNotificationRepository): NotificationRepository =
        repository
}

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    data class UiState(
        val notifications: List<Notification> = emptyList(),
        val unreadCount: Int = 0,
        val isLoading: Boolean = false,
        val error: String? = null,
        val selectedFilter: NotificationType? = null
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        loadNotifications()
    }

    fun loadNotifications() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val notifications = notificationRepository.getNotifications().first()
                val unreadCount = notificationRepository.getUnreadCount().first()
                _uiState.update {
                    it.copy(
                        notifications = notifications,
                        unreadCount = unreadCount,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Fehler beim Laden der Benachrichtigungen"
                    )
                }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                notificationRepository.refreshNotifications()
                loadNotifications()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Fehler beim Aktualisieren der Benachrichtigungen")
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun setFilter(filter: NotificationType?) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun markAsRead(notification: Notification) {
        viewModelScope.launch {
            try {
                notificationRepository.markAsRead(notification.id)
                _uiState.update { state ->
                    val updated = state.notifications.map { n ->
                        if (n.id == notification.id) n.copy(isRead = true) else n
                    }
                    state.copy(
                        notifications = updated,
                        unreadCount = updated.count { !it.isRead }
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Fehler beim Markieren als gelesen")
                }
            }
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            try {
                notificationRepository.markAllAsRead()
                _uiState.update { state ->
                    state.copy(
                        notifications = state.notifications.map { it.copy(isRead = true) },
                        unreadCount = 0
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Fehler beim Markieren aller als gelesen")
                }
            }
        }
    }

    fun dismiss(notification: Notification) {
        viewModelScope.launch {
            try {
                notificationRepository.dismiss(notification.id)
                _uiState.update { state ->
                    val updated = state.notifications.filter { it.id != notification.id }
                    state.copy(
                        notifications = updated,
                        unreadCount = updated.count { !it.isRead }
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Fehler beim Entfernen der Benachrichtigung")
                }
            }
        }
    }

    fun toggleRead(notification: Notification) {
        if (notification.isRead) {
            dismiss(notification)
        } else {
            markAsRead(notification)
        }
    }

    val filteredNotifications: StateFlow<List<Notification>> = _uiState.map { state ->
        state.selectedFilter?.let { filter ->
            state.notifications.filter { it.type == filter }
        } ?: state.notifications
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
}
