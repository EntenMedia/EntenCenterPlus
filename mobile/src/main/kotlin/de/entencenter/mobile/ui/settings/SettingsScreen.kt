package de.entencenter.mobile.ui.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.stickyHeader
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardType
import androidx.compose.foundation.text.VisualTransformation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.LocalLifecycleOwner
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.launch

private val Context.dataStore: DataStore<Preferences>
    get() = preferencesDataStore(name = "entencenter_settings")

private val FSK_LEVEL = intPreferencesKey("fsk_level")
private val SUBTITLES = booleanPreferencesKey("subtitles_enabled")
private val PIP = booleanPreferencesKey("pip_enabled")
private val NIGHT_MODE = stringPreferencesKey("night_mode")
private val CROSSFADE = booleanPreferencesKey("crossfade_enabled")
private val EQUALIZER = booleanPreferencesKey("equalizer_enabled")

private const val ESP_NAME = "entencenter_nas_credentials"
private const val ESP_NAS_HOST = "nas_host"
private const val ESP_NAS_PORT = "nas_port"
private const val ESP_NAS_USER = "nas_user"
private const val ESP_NAS_PASS = "nas_pass"

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val dataStore = context.dataStore
    val lifecycleOwner = LocalLifecycleOwner.current

    val encryptedPrefs: SharedPreferences = remember(context) {
        EncryptedSharedPreferences.create(
            ESP_NAME,
            MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build(),
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    var nasHost by remember { mutableStateOf(encryptedPrefs.getString(ESP_NAS_HOST, "")) }
    var nasPort by remember { mutableStateOf(encryptedPrefs.getInt(ESP_NAS_PORT, 445)) }
    var nasUser by remember { mutableStateOf(encryptedPrefs.getString(ESP_NAS_USER, "")) }
    var nasPass by remember { mutableStateOf(encryptedPrefs.getString(ESP_NAS_PASS, "")) }

    var fskLevel by rememberDataStoreState(dataStore, FSK_LEVEL, 0)
    var subtitles by rememberDataStoreState(dataStore, SUBTITLES, true)
    var pip by rememberDataStoreState(dataStore, PIP, true)
    var nightMode by rememberDataStoreState(dataStore, NIGHT_MODE, "system")
    var crossfade by rememberDataStoreState(dataStore, CROSSFADE, false)
    var equalizer by rememberDataStoreState(dataStore, EQUALIZER, false)

    fun saveNas() {
        val editor = encryptedPrefs.edit()
        editor.putString(ESP_NAS_HOST, nasHost)
        editor.putInt(ESP_NAS_PORT, nasPort)
        editor.putString(ESP_NAS_USER, nasUser)
        editor.putString(ESP_NAS_PASS, nasPass)
        editor.apply()
    }

    fun saveFsk() {
        lifecycleOwner.lifecycleScope.launch {
            dataStore.edit { preferences ->
                preferences[FSK_LEVEL] = fskLevel
            }
        }
    }

    fun saveSubtitles(checked: Boolean) {
        lifecycleOwner.lifecycleScope.launch {
            dataStore.edit { preferences ->
                preferences[SUBTITLES] = checked
            }
        }
    }

    fun savePip(checked: Boolean) {
        lifecycleOwner.lifecycleScope.launch {
            dataStore.edit { preferences ->
                preferences[PIP] = checked
            }
        }
    }

    fun saveCrossfade(checked: Boolean) {
        lifecycleOwner.lifecycleScope.launch {
            dataStore.edit { preferences ->
                preferences[CROSSFADE] = checked
            }
        }
    }

    fun saveEqualizer(checked: Boolean) {
        lifecycleOwner.lifecycleScope.launch {
            dataStore.edit { preferences ->
                preferences[EQUALIZER] = checked
            }
        }
    }

    fun saveNightMode(mode: String) {
        lifecycleOwner.lifecycleScope.launch {
            dataStore.edit { preferences ->
                preferences[NIGHT_MODE] = mode
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Einstellungen") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp)
        ) {
            stickyHeader {
                SectionTitle(text = "NAS & Verbindungen")
            }
            item {
                SettingTextField(
                    title = "NAS-Host / IP",
                    value = nasHost,
                    onValueChange = { nasHost = it }
                )
            }
            item {
                SettingTextField(
                    title = "Port",
                    value = nasPort.toString(),
                    onValueChange = { nasPort = it.toIntOrNull() ?: 445 },
                    keyboardType = KeyboardType.Number
                )
            }
            item {
                SettingTextField(
                    title = "Benutzername",
                    value = nasUser,
                    onValueChange = { nasUser = it }
                )
            }
            item {
                SettingTextField(
                    title = "Passwort",
                    value = nasPass,
                    onValueChange = { nasPass = it },
                    password = true
                )
            }
            item {
                Button(
                    onClick = saveNas,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "NAS-Einstellungen speichern")
                }
            }

            stickyHeader {
                SectionTitle(text = "Profile & Jugendschutz (FSK)")
            }
            item {
                FskSelection(
                    selected = fskLevel,
                    onSelected = { level ->
                        fskLevel = level
                        saveFsk()
                    }
                )
            }

            stickyHeader {
                SectionTitle(text = "Player & Wiedergabe")
            }
            item {
                SwitchRow(
                    title = "Untertitel anzeigen",
                    checked = subtitles,
                    onCheckedChange = { checked ->
                        subtitles = checked
                        saveSubtitles(checked)
                    }
                )
            }
            item {
                SwitchRow(
                    title = "Bild-in-Bild (PiP)",
                    checked = pip,
                    onCheckedChange = { checked ->
                        pip = checked
                        savePip(checked)
                    }
                )
            }
            item {
                SwitchRow(
                    title = "Crossfade zwischen Titeln",
                    checked = crossfade,
                    onCheckedChange = { checked ->
                        crossfade = checked
                        saveCrossfade(checked)
                    }
                )
            }
            item {
                SwitchRow(
                    title = "Equalizer aktivieren",
                    checked = equalizer,
                    onCheckedChange = { checked ->
                        equalizer = checked
                        saveEqualizer(checked)
                    }
                )
            }

            stickyHeader {
                SectionTitle(text = "Erscheinungsbild")
            }
            item {
                NightModeSelection(
                    selected = nightMode,
                    onSelected = { mode ->
                        nightMode = mode
                        saveNightMode(mode)
                    }
                )
            }

            stickyHeader {
                SectionTitle(text = "Über die App")
            }
            item {
                TextButton(onClick = {}) {
                    Text(text = "Version 1.0.0")
                }
            }
            item {
                TextButton(onClick = {}) {
                    Text(text = "Datenschutzhinweise (EU)")
                }
            }
            item {
                TextButton(onClick = {}) {
                    Text(text = "Open-Source-Lizenzen")
                }
            }
        }
    }
}

private fun <T> rememberDataStoreState(
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<T>,
    default: T
): MutableState<T> {
    val state = remember { mutableStateOf(default) }
    LaunchedEffect(dataStore, key) {
        dataStore.data.collect { preferences ->
            state.value = preferences[key] ?: default
        }
    }
    return state
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingTextField(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    password: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    var text by remember { mutableStateOf(value) }
    LaunchedEffect(value) {
        text = value
    }
    OutlinedTextField(
        value = text,
        onValueChange = { newValue ->
            text = newValue
            onValueChange(newValue)
        },
        label = { Text(text = title) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        visualTransformation = if (password) VisualTransformation.Password else null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType)
    )
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun FskSelection(
    selected: Int,
    onSelected: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Freigabe ohne Altersbeschränkung (FSK)",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        val levels = listOf(
            0 to "0 (freigegeben)",
            6 to "6 Jahre",
            12 to "12 Jahre",
            16 to "16 Jahre",
            18 to "18 Jahre"
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            levels.forEach { (level, label) ->
                RadioButton(
                    selected = selected == level,
                    onClick = { onSelected(level) },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = MaterialTheme.colorScheme.primary,
                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
        }
    }
}

@Composable
private fun NightModeSelection(
    selected: String,
    onSelected: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Design",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        val modes = listOf(
            "system" to "System",
            "light" to "Hell",
            "dark" to "Dunkel"
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            modes.forEach { (mode, label) ->
                RadioButton(
                    selected = selected == mode,
                    onClick = { onSelected(mode) },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = MaterialTheme.colorScheme.primary,
                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
        }
    }
}
