package de.entencenter.mobile.ui.recording

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Divider
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.entencenter.core.data.model.NasDevice
import de.entencenter.core.data.model.RecordingQuality
import de.entencenter.core.data.model.UserProfile
import de.entencenter.core.data.repository.NasRepository
import de.entencenter.core.data.repository.RecordingQuotaRepository
import de.entencenter.core.data.repository.UserProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class RecordingQuota(
    val nasId: String,
    val profileId: String,
    val quotaTotalGb: Double,
    val quotaUsedGb: Double,
    val retentionDays: Int,
    val quality: RecordingQuality
)

val RecordingQuality.displayName: String
    get() = when (this) {
        RecordingQuality.HD_720P -> "720p (HD)"
        RecordingQuality.FULL_HD_1080P -> "1080p (Full HD)"
        RecordingQuality.UHD_4K -> "4K (UHD)"
        RecordingQuality.ORIGINAL -> "Originalqualität"
    }

data class QuotaEntry(
    val profile: UserProfile,
    val quota: RecordingQuota?
)

data class QuotaUiState(
    val nasDevices: List<NasDevice> = emptyList(),
    val quotasByNas: Map<String, List<QuotaEntry>> = emptyMap(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val isAdmin: Boolean = false
)

@HiltViewModel
class QuotaViewModel @Inject constructor(
    private val nasRepository: NasRepository,
    private val userProfileRepository: UserProfileRepository,
    private val recordingQuotaRepository: RecordingQuotaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuotaUiState())
    val uiState: StateFlow<QuotaUiState> = _uiState.asStateFlow()

    private val quotas = mutableMapOf<String, MutableList<QuotaEntry>>()

    init {
        loadQuotas()
    }

    fun loadQuotas() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val nasDevices = nasRepository.getNasDevices()
                val result = mutableMapOf<String, List<QuotaEntry>>()
                var adminFound = false
                quotas.clear()
                for (nas in nasDevices) {
                    val profiles = userProfileRepository.getProfilesForNas(nas.id)
                    if (profiles.any { it.isAdmin }) adminFound = true
                    val nasQuotas = recordingQuotaRepository.getQuotasForNas(nas.id)
                    val quotaMap = nasQuotas.associateBy { it.profileId }
                    val entries = profiles.map { profile ->
                        val quota = quotaMap[profile.id]
                        QuotaEntry(profile, quota)
                    }.toMutableList()
                    quotas[nas.id] = entries
                    result[nas.id] = entries.toList()
                }
                _uiState.update {
                    it.copy(
                        nasDevices = nasDevices,
                        quotasByNas = result,
                        isLoading = false,
                        isAdmin = adminFound
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Fehler beim Laden der Kontingente"
                    )
                }
            }
        }
    }

    fun saveQuota(
        nasId: String,
        profileId: String,
        quotaTotalGb: Double,
        retentionDays: Int,
        quality: RecordingQuality
    ) {
        viewModelScope.launch {
            try {
                val existingProfile = userProfileRepository.getProfilesForNas(nasId)
                    .firstOrNull { it.id == profileId }
                if (existingProfile == null) throw IllegalArgumentException("Profil nicht gefunden")

                val existingQuota = quotas[nasId]?.firstOrNull { it.profile.id == profileId }?.quota
                val quota = RecordingQuota(
                    nasId = nasId,
                    profileId = profileId,
                    quotaTotalGb = quotaTotalGb,
                    quotaUsedGb = existingQuota?.quotaUsedGb ?: 0.0,
                    retentionDays = retentionDays,
                    quality = quality
                )
                recordingQuotaRepository.saveQuota(quota)

                val entryList = quotas.getOrPut(nasId) { mutableListOf() }
                val existingEntry = entryList.firstOrNull { it.profile.id == profileId }
                if (existingEntry != null) {
                    existingEntry.quota = quota
                } else {
                    entryList.add(QuotaEntry(existingProfile, quota))
                }

                _uiState.update {
                    it.copy(quotasByNas = quotas.mapValues { it.value.toList() })
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Fehler beim Speichern des Kontingents")
                }
            }
        }
    }
}

@Composable
fun QuotaScreen() {
    val viewModel: QuotaViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    var showDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<QuotaEntry?>(null) }
    var selectedNasId by remember { mutableStateOf<String?>(null) }

    val quotaTotalGb by remember { mutableStateOf("") }
    val retentionDays by remember { mutableStateOf("") }
    var selectedQuality by remember { mutableStateOf<RecordingQuality>(RecordingQuality.FULL_HD_1080P) }

    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Aufnahmekontingente") }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            uiState.error?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    items = uiState.nasDevices,
                    key = { it.id }
                ) { nas ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = nas.name, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            val entries = uiState.quotasByNas[nas.id] ?: emptyList()
                            if (entries.isEmpty()) {
                                Text(text = "Keine Profile gefunden", style = MaterialTheme.typography.bodySmall)
                            } else {
                                entries.forEachIndexed { index, entry ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = entry.profile.name, style = MaterialTheme.typography.bodyMedium)
                                            val quota = entry.quota
                                            if (quota != null) {
                                                Text(
                                                    text = "${quota.quotaTotalGb} GB • ${quota.retentionDays} Tage • ${quota.quality.displayName}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            } else {
                                                Text(text = "Kein Kontingent gesetzt", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        if (uiState.isAdmin) {
                                            IconButton(
                                                onClick = {
                                                    selectedNasId = nas.id
                                                    editingEntry = entry
                                                    quotaTotalGb = entry.quota?.quotaTotalGb.toString() ?: ""
                                                    retentionDays = entry.quota?.retentionDays.toString() ?: ""
                                                    selectedQuality = entry.quota?.quality ?: RecordingQuality.FULL_HD_1080P
                                                    showDialog = true
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = androidx.compose.material3.Icons.Default.Edit,
                                                    contentDescription = "Kontingent bearbeiten"
                                                )
                                            }
                                        }
                                    }
                                    if (index < entries.lastIndex) {
                                        Divider()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog && editingEntry != null && selectedNasId != null) {
        QuotaDialog(
            nasId = selectedNasId,
            entry = editingEntry,
            quotaTotalGb = quotaTotalGb,
            retentionDays = retentionDays,
            selectedQuality = selectedQuality,
            onQualityChange = { selectedQuality = it },
            onDismiss = {
                showDialog = false
                editingEntry = null
                selectedNasId = null
            },
            onSave = { totalGbText, daysText, quality ->
                scope.launch {
                    val total = totalGbText.toDoubleOrNull() ?: 0.0
                    val days = daysText.toIntOrNull() ?: 30
                    viewModel.saveQuota(
                        nasId = selectedNasId!!,
                        profileId = editingEntry!!.profile.id,
                        quotaTotalGb = total,
                        retentionDays = days,
                        quality = quality
                    )
                    showDialog = false
                    editingEntry = null
                    selectedNasId = null
                }
            }
        )
    }
}

@Composable
fun QuotaDialog(
    nasId: String,
    entry: QuotaEntry,
    quotaTotalGb: String,
    retentionDays: String,
    selectedQuality: RecordingQuality,
    onQualityChange: (RecordingQuality) -> Unit,
    onDismiss: () -> Unit,
    onSave: (String, String, RecordingQuality) -> Unit
) {
    var localTotalGb by remember { mutableStateOf(quotaTotalGb) }
    var localRetentionDays by remember { mutableStateOf(retentionDays) }
    var localQuality by remember { mutableStateOf(selectedQuality) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Kontingent für ${entry.profile.name}") },
        text = {
            Column(modifier = Modifier.width(320.dp)) {
                TextField(
                    value = localTotalGb,
                    onValueChange = { localTotalGb = it },
                    label = { Text(text = "Gesamtkontingent (GB)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                TextField(
                    value = localRetentionDays,
                    onValueChange = { localRetentionDays = it },
                    label = { Text(text = "Aufbewahrung (Tage)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Qualität", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(onClick = { dropdownExpanded = !dropdownExpanded }) {
                        Icon(
                            imageVector = androidx.compose.material3.Icons.Default.ArrowDropDown,
                            contentDescription = "Qualität auswählen"
                        )
                    }
                }
                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false }
                ) {
                    RecordingQuality.values().forEach { quality ->
                        DropdownMenuItem(
                            text = { Text(text = quality.displayName) },
                            onClick = {
                                localQuality = quality
                                onQualityChange(quality)
                                dropdownExpanded = false
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(localTotalGb, localRetentionDays, localQuality)
            }) {
                Text(text = "Speichern")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Abbrechen")
            }
        }
    )
}
