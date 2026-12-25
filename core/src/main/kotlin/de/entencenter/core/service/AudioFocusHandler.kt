package de.entencenter.core.service

import android.content.Context
import android.media.AudioManager
import android.media.AudioManager.OnAudioFocusChangeListener

/**
 * Listener für Audio-Fokus-Änderungen. Die Callbacks werden auf dem Thread aufgerufen,
 * auf dem [AudioManager] die Fokus-Änderung meldet (in der Regel der Main-Thread).
 */
interface AudioFocusHandlerListener {

    /** Fokus wurde erhalten – Wiedergabe kann mit voller Lautstärke starten oder fortgesetzt werden. */
    fun onAudioFocusGained()

    /**
     * Fokus wurde dauerhaft verloren (z. B. Anruf oder andere App übernimmt Fokus).
     * Wiedergabe sollte pausiert werden. [canDuck] ist hier immer false.
     */
    fun onAudioFocusLost(canDuck: Boolean)

    /**
     * Fokus wurde vorübergehend verloren (z. B. kurze Ansage).
     * Wenn [canDuck] true ist, kann die Lautstärke gesenkt statt pausiert werden.
     */
    fun onAudioFocusLostTransient(canDuck: Boolean)

    /**
     * Fokus wurde vorübergehend verloren mit Erlaubnis zum Ducking (Lautstärke absenken).
     */
    fun onAudioFocusLostTransientCanDuck()
}

/**
 * Verwaltet den Audio-Fokus über [AudioManager] für Anrufe, Benachrichtigungen
 * und andere Apps. Arbeitet ab API 24 und delegiert Fokus-Änderungen an einen
 * [AudioFocusHandlerListener].
 */
class AudioFocusHandler private constructor(
    private val context: Context,
    private val listener: AudioFocusHandlerListener
) {

    private val audioManager: AudioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var focusListener: OnAudioFocusChangeListener? = null
    private var hasFocus = false

    companion object {
        @Volatile
        private var INSTANCE: AudioFocusHandler? = null

        fun getInstance(
            context: Context,
            listener: AudioFocusHandlerListener
        ): AudioFocusHandler {
            return INSTANCE ?: synchronized(this) {
                AudioFocusHandler(context.applicationContext, listener).also {
                    INSTANCE = it
                }
            }
        }

        fun resetInstance() {
            INSTANCE = null
        }
    }

    /**
     * Fordert den Audio-Fokus an. Gibt true zurück, wenn der Fokus sofort gewährt wurde.
     */
    fun requestFocus(): Boolean {
        if (hasFocus) return true

        focusListener = object : OnAudioFocusChangeListener {
            override fun onAudioFocusChange(focusChange: Int) {
                onFocusChangeInternal(focusChange)
            }
        }

        val result = audioManager.requestAudioFocus(
            focusListener,
            AudioManager.STREAM_MUSIC,
            AudioManager.AUDIOFOCUS_GAIN
        )

        hasFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasFocus
    }

    /**
     * Gibt den Audio-Fokus wieder auf. Gibt true zurück, wenn der Fokus erfolgreich freigegeben wurde.
     */
    fun abandonFocus(): Boolean {
        if (!hasFocus || focusListener == null) return false

        val result = audioManager.abandonAudioFocus(focusListener)
        if (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            hasFocus = false
            focusListener = null
            return true
        }
        return false
    }

    fun hasAudioFocus(): Boolean = hasFocus

    private fun onFocusChangeInternal(focusChange: Int) {
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasFocus = true
                listener.onAudioFocusGained()
            }

            AudioManager.AUDIOFOCUS_LOSS -> {
                hasFocus = false
                listener.onAudioFocusLost(false)
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasFocus = false
                listener.onAudioFocusLostTransient(false)
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                hasFocus = false
                listener.onAudioFocusLostTransientCanDuck()
            }

            else -> {
                // Unbekannte Fokus-Änderung ignorieren
            }
        }
    }
}
