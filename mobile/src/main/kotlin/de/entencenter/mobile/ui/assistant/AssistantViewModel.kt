package de.entencenter.mobile.ui.assistant

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

interface CredentialStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}

class EncryptedSharedPreferencesCredentialStore(private val preferences: SharedPreferences) : CredentialStore {
    override fun getString(key: String): String? = preferences.getString(key, null)
    override fun putString(key: String, value: String) {
        preferences.edit().putString(key, value).apply()
    }
    override fun remove(key: String) {
        preferences.edit().remove(key).apply()
    }
}

@HiltViewModel
class AssistantViewModel @Inject constructor(
    application: Application
) : AndroidViewModel(application) {

    private const val PREF_FILE = "entencenter_assistant"
    private const val CREDENTIAL_PREF_FILE = "entencenter_assistant_credentials"
    private const val KEY_ASSISTANT_ENABLED = "assistant_enabled"
    private const val KEY_CHAT_HISTORY = "assistant_chat_history"
    private const val KEY_API_KEY = "assistant_api_key"
    private const val KEY_VIEWING_BEHAVIOR = "assistant_viewing_behavior"

    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private val sharedPreferences: SharedPreferences by lazy {
        application.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
    }

    private val credentialStore: CredentialStore by lazy {
        val masterKey = MasterKey.Builder(application)
            .setKeyScheme(MasterKey.KeyScheme.AES256-GCM)
            .build()
        val encryptedPrefs = EncryptedSharedPreferences.create(
            CREDENTIAL_PREF_FILE,
            masterKey,
            application,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256-SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256-GCM
        )
        EncryptedSharedPreferencesCredentialStore(encryptedPrefs)
    }

    init {
        val enabled = sharedPreferences.getBoolean(KEY_ASSISTANT_ENABLED, true)
        val apiKey = credentialStore.getString(KEY_API_KEY)
        val messages = loadMessages()
        val summary = analyzeViewingBehavior()
        _uiState.value = AssistantUiState(
            messages = messages,
            isAssistantEnabled = enabled,
            apiKeyConfigured = apiKey.isNullOrBlank().not(),
            viewingBehaviorSummary = summary
        )
    }

    fun toggleAssistant(enabled: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_ASSISTANT_ENABLED, enabled).apply()
        _uiState.update { it.copy(isAssistantEnabled = enabled) }
    }

    fun saveApiKey(apiKey: String) {
        credentialStore.putString(KEY_API_KEY, apiKey)
        _uiState.update { it.copy(apiKeyConfigured = apiKey.isNotBlank()) }
    }

    fun removeApiKey() {
        credentialStore.remove(KEY_API_KEY)
        _uiState.update { it.copy(apiKeyConfigured = false) }
    }

    fun updateInputText(text: String) {
        _uiState.update { it.copy(inputText = text, error = null) }
    }

    fun sendMessage() {
        val text = _uiState.value.inputText.trim()
        if (text.isBlank() || _uiState.value.isLoading) return
        sendMessage(text)
    }

    fun sendMessage(text: String) {
        if (!_uiState.value.isAssistantEnabled) return

        val userMessage = AssistantMessage(
            id = UUID.randomUUID().toString(),
            type = MessageType.USER,
            text = text,
            timestamp = System.currentTimeMillis()
        )

        _uiState.update { state ->
            val newMessages = state.messages + userMessage
            state.copy(
                messages = newMessages,
                inputText = "",
                isLoading = true,
                error = null
            )
        }
        saveMessages()

        viewModelScope.launch {
            try {
                val reply = generateLocalResponse(text, _uiState.value.messages + userMessage)
                val assistantMessage = AssistantMessage(
                    id = UUID.randomUUID().toString(),
                    type = MessageType.ASSISTANT,
                    text = reply,
                    timestamp = System.currentTimeMillis()
                )
                _uiState.update { state ->
                    state.copy(
                        messages = state.messages + assistantMessage,
                        isLoading = false
                    )
                }
                saveMessages()
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(isLoading = false, error = e.message ?: "Fehler bei der lokalen Verarbeitung.")
                }
            }
        }
    }

    fun processVoiceInput(text: String) {
        sendMessage(text.trim())
    }

    fun clearChat() {
        _uiState.update { state -> state.copy(messages = emptyList(), error = null) }
        sharedPreferences.edit().remove(KEY_CHAT_HISTORY).apply()
    }

    fun refreshViewingBehavior() {
        val summary = analyzeViewingBehavior()
        _uiState.update { it.copy(viewingBehaviorSummary = summary, error = null) }
    }

    fun saveViewingBehavior(watchedCount: Int, favoriteCount: Int, topGenre: String) {
        val obj = JSONObject()
        obj.put("watchedCount", watchedCount)
        obj.put("favoriteCount", favoriteCount)
        obj.put("topGenre", topGenre)
        obj.put("updatedAt", System.currentTimeMillis())
        sharedPreferences.edit().putString(KEY_VIEWING_BEHAVIOR, obj.toString()).apply()
        refreshViewingBehavior()
    }

    private fun generateLocalResponse(userText: String, history: List<AssistantMessage>): String {
        val lower = userText.lowercase()
        val summary = analyzeViewingBehavior()

        return when {
            lower.contains("empfehl") || lower.contains("vorschlag") -> {
                "Basierend auf deinem Sehverhalten ($summary) kann ich dir gerne Empfehlungen aus deiner Mediathek geben. Welches Genre interessiert dich gerade?"
            }
            lower.contains("watchlist") || lower.contains("merkliste") -> {
                "Deine Watchlist enthält alle Titel, die du dir merken möchtest. Sag mir, welchen Film oder welche Serie ich hinzufügen soll."
            }
            lower.contains("gesehen") || lower.contains("fortschritt") -> {
                summary
            }
            lower.contains("musik") -> {
                "Ich kann dir helfen, Musik aus deiner NAS-Bibliothek zu finden oder abzuspielen. Welcher Künstler oder welches Genre suchst du?"
            }
            lower.contains("bild") || lower.contains("foto") || lower.contains("galerie") -> {
                "Deine Bilder und Galerien sind über die Mediathek erreichbar. Möchtest du eine Diashow starten oder ein bestimmtes Album ansehen?"
            }
            lower.contains("aufnahme") || lower.contains("livetv") || lower.contains("sender") -> {
                "Live-TV und Aufnahmen lassen sich über den Live-TV-Bereich steuern. Welcher Sender oder welche Sendung interessiert dich?"
            }
            lower.contains("hilfe") || lower.contains("was kannst du") || lower.contains("funktionen") -> {
                "Ich bin dein lokaler Assistent für EntenCenter+. Ich kann Fragen zu deiner Mediathek, deinem Sehverhalten, Watchlists und der Wiedergabe beantworten – alles lokal und ohne externe Dienste."
            }
            else -> {
                "Ich habe deine Anfrage erhalten. Da ich lokal arbeite, greife ich nur auf deine gespeicherten Mediathek-Daten zurück. Wie kann ich dir bei Filmen, Serien, Musik oder Bildern helfen?"
            }
        }
    }

    private fun analyzeViewingBehavior(): String {
        val json = sharedPreferences.getString(KEY_VIEWING_BEHAVIOR, null)
        if (json.isNullOrBlank()) return "Keine Sehverhaltensdaten verfügbar."
        return try {
            val obj = JSONObject(json)
            val watchedCount = obj.optInt("watchedCount", 0)
            val favoriteCount = obj.optInt("favoriteCount", 0)
            val topGenre = obj.optString("topGenre", "unbekannt")
            "Der Nutzer hat $watchedCount Titel als gesehen markiert, $favoriteCount Favoriten und schaut am häufigsten $topGenre."
        } catch (e: Exception) {
            "Sehverhaltensdaten konnten nicht ausgewertet werden."
        }
    }

    private fun loadMessages(): List<AssistantMessage> {
        val json = sharedPreferences.getString(KEY_CHAT_HISTORY, null)
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { index ->
                val item = arr.getJSONObject(index)
                AssistantMessage(
                    id = item.getString("id"),
                    type = MessageType.valueOf(item.getString("type")),
                    text = item.getString("text"),
                    timestamp = item.getLong("timestamp")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveMessages() {
        val arr = JSONArray()
        for (msg in _uiState.value.messages) {
            arr.put(JSONObject().apply {
                put("id", msg.id)
                put("type", msg.type.name)
                put("text", msg.text)
                put("timestamp", msg.timestamp)
            })
        }
        sharedPreferences.edit().putString(KEY_CHAT_HISTORY, arr.toString()).apply()
    }
}

data class AssistantUiState(
    val messages: List<AssistantMessage> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val inputText: String = "",
    val isAssistantEnabled: Boolean = true,
    val apiKeyConfigured: Boolean = false,
    val viewingBehaviorSummary: String = ""
)

data class AssistantMessage(
    val id: String,
    val type: MessageType,
    val text: String,
    val timestamp: Long
)
