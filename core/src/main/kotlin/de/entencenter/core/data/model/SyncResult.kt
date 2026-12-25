package de.entencenter.core.data.model

sealed class SyncResult {
    data class Success(val syncedCount: Int) : SyncResult()
    data class Error(val errorMessage: String, val syncedCount: Int = 0) : SyncResult()
    data class Conflict(val conflicts: List<SyncConflict>, val syncedCount: Int = 0) : SyncResult()
}
