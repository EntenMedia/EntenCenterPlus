package de.entencenter.tv.ui.recording

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.TvScaffold
import kotlinx.coroutines.flow.collectAsStateWithLifecycle
import de.entencenter.tv.ui.recording.RecordingViewModel

data class UserQuota(
    val userId: String,
    val userName: String,
    val usedBytes: Long,
    val totalBytes: Long,
    val recordingCount: Int,
    val nasId: String
) {
    val usedPercent: Float
        get() = if (totalBytes > 0) (usedBytes * 100f / totalBytes) else 0f

    val usedGb: String
        get() = "%.2f GB".format(usedBytes / 1024f / 1024f / 1024f)

    val totalGb: String
        get() = "%.2f GB".format(totalBytes / 1024f / 1024f / 1024f)
}

data class QuotaUiState(
    val nasId: String = "",
    val nasName: String = "NAS",
    val users: List<UserQuota> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@Composable
fun QuotaScreen(
    onNavigateUp: () -> Unit = {},
    viewModel: RecordingViewModel = hiltViewModel()
) {
    val uiState by viewModel.quotaState.collectAsStateWithLifecycle()

    BackHandler(onNavigateUp)

    TvScaffold(
        title = {
            Text(
                text = "Aufnahmekontingent",
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .padding(contentPadding)
                .fillMaxSize()
        ) {
            when {
                uiState.isLoading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(Modifier.size(48.dp))
                        Text(
                            text = "Kontingente werden geladen…",
                            modifier = Modifier.padding(top = 16.dp),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }

                uiState.error != null -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fehler beim Laden",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Text(
                            text = uiState.error ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                        Button(
                            onClick = { viewModel.refreshQuota() },
                            modifier = Modifier.width(120.dp)
                        ) {
                            Text(text = "Wiederholen")
                        }
                    }
                }

                uiState.users.isEmpty -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Keine Kontingentdaten",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Text(
                            text = "Für NAS '${uiState.nasName}' liegen keine Kontingentdaten vor.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                else -> {
                    Text(
                        text = "NAS: ${uiState.nasName}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxWeight(),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        items(
                            items = uiState.users,
                            key = { it.userId }
                        ) { quota ->
                            QuotaRow(
                                quota = quota,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .clickable(
                                        enabled = true,
                                        onClickLabel = quota.userName,
                                        onClick = {}
                                    )
                                    .focusable()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuotaRow(
    quota: UserQuota,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = quota.userName,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "${quota.recordingCount} Aufnahme(n)",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(
            modifier = Modifier.width(200.dp)
        ) {
            LinearProgressIndicator(
                progress = quota.usedPercent / 100f,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "${quota.usedGb} / ${quota.totalGb}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}
