package de.entencenter.mobile.ui.player

import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import de.entencenter.core.service.PlayerConnection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PipMobileController private constructor(
    private val activity: ComponentActivity,
    private val context: Context,
    private val playerConnection: PlayerConnection?
) : DefaultLifecycleObserver {

    private val _isPictureInPictureSupported = MutableStateFlow(false)
    val isPictureInPictureSupported: StateFlow<Boolean> = _isPictureInPictureSupported.asStateFlow()

    private val _isInPictureInPictureMode = MutableStateFlow(false)
    val isInPictureInPictureMode: StateFlow<Boolean> = _isInPictureInPictureMode.asStateFlow()

    init {
        _isPictureInPictureSupported.value = isPictureInPictureAvailable()
        activity.lifecycle.addObserver(this)
    }

    fun enterPictureInPictureMode() {
        if (!isPictureInPictureAvailable()) return
        activity.enterPictureInPictureMode(buildPictureInPictureParams())
    }

    fun setAutoEnterPictureInPictureModeEnabled(enabled: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            activity.setAutoEnterPictureInPictureModeEnabled(enabled)
        }
    }

    fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean) {
        _isInPictureInPictureMode.value = isInPictureInPictureMode
    }

    private fun isPictureInPictureAvailable(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    @Suppress("DEPRECATION")
    private fun buildPictureInPictureParams(): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val width = activity.window.decorView.width
            val height = activity.window.decorView.height
            val aspectRatio = if (width > 0 && height > 0) {
                Rational(width, height)
            } else {
                Rational(16, 9)
            }
            builder.setAspectRatio(aspectRatio)
        }
        return builder.build()
    }

    override fun onDestroy(owner: LifecycleOwner) {
        super.onDestroy(owner)
        activity.lifecycle.removeObserver(this)
    }

    companion object {
        @Volatile
        private var INSTANCE: PipMobileController? = null

        fun getInstance(
            activity: ComponentActivity,
            context: Context,
            playerConnection: PlayerConnection? = null
        ): PipMobileController {
            return INSTANCE ?: synchronized(this) {
                PipMobileController(activity, context, playerConnection).also { INSTANCE = it }
            }
        }

        fun resetInstance() {
            INSTANCE = null
        }
    }
}
