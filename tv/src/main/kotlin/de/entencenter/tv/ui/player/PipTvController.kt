package de.entencenter.tv.ui.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Rational
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Steuert den Bild-in-Bild-Modus (PiP) speziell für Android TV / Google TV.
 *
 * Der Controller prüft die PiP-Unterstützung des Geräts, übergibt beim Wechsel ein
 * Fernseh-typisches Seitenverhältnis (16:9) und hält den PiP-Zustand vor. Die UI kann
 * über [setOnPipModeChangedListener] auf Änderungen reagieren und den Player entsprechend
 * anhalten oder fortsetzen.
 */
class PipTvController private constructor(
    private val context: Context
) {

    private var activity: Activity? = null

    private val _isPipSupported = MutableStateFlow(false)
    val isPipSupported: StateFlow<Boolean> = _isPipSupported.asStateFlow()

    private val _isInPipMode = MutableStateFlow(false)
    val isInPipMode: StateFlow<Boolean> = _isInPipMode.asStateFlow()

    private var onPipModeChangedListener: ((Boolean) -> Unit)? = null

    init {
        _isPipSupported.value = isPictureInPictureSupported()
    }

    /**
     * Bindet die aktuelle Activity an den Controller. Erforderlich, bevor
     * [enterPictureInPicture] aufgerufen werden kann.
     */
    fun bindActivity(activity: Activity) {
        this.activity = activity
    }

    /**
     * Löst die Bindung zur Activity auf.
     */
    fun unbindActivity() {
        activity = null
    }

    /**
     * Gibt zurück, ob das aktuelle Gerät PiP unterstützt (API 24+ und
     * [PackageManager.FEATURE_PICTURE_IN_PICTURE]).
     */
    private fun isPictureInPictureSupported(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return false
        }
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    /**
     * Wechselt in den PiP-Modus. Auf Android TV wird das Fenster verkleinert und der
     * Player läuft im Hintergrund weiter. Gibt zurück, ob der Wechsel eingeleitet wurde.
     */
    fun enterPictureInPicture(): Boolean {
        if (!isPipSupported.value) return false
        val act = activity ?: return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            act.enterPictureInPicture(params)
        } else {
            act.enterPictureInPicture()
        }

        _isInPipMode.value = true
        onPipModeChangedListener?.invoke(true)
        return true
    }

    /**
     * Signalisiert dem Controller, dass die App den PiP-Modus verlassen hat. Der interne
     * Zustand wird zurückgesetzt und Listener benachrichtigt.
     */
    fun exitPictureInPicture() {
        _isInPipMode.value = false
        onPipModeChangedListener?.invoke(false)
    }

    /**
     * Gibt zurück, ob sich die App aktuell im PiP-Modus befindet.
     */
    fun isInPictureInPictureMode(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            activity?.isInPictureInPictureMode ?: _isInPipMode.value
        } else {
            _isInPipMode.value
        }
    }

    /**
     * Registriert einen Listener für PiP-Zustandsänderungen.
     */
    fun setOnPipModeChangedListener(listener: (Boolean) -> Unit) {
        onPipModeChangedListener = listener
    }

    /**
     * Entfernt den registrierten Listener.
     */
    fun clearOnPipModeChangedListener() {
        onPipModeChangedListener = null
    }

    companion object {
        @Volatile
        private var INSTANCE: PipTvController? = null

        fun getInstance(context: Context): PipTvController {
            return INSTANCE ?: synchronized(this) {
                PipTvController(context.applicationContext).also { INSTANCE = it }
            }
        }

        fun resetInstance() {
            INSTANCE = null
        }
    }
}
