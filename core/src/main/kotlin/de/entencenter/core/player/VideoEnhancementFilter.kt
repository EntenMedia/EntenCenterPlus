package de.entencenter.core.player

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.Log

class VideoEnhancementFilter(private val context: Context) {

    private const val TAG = "VideoEnhancementFilter"
    private const val PREF_NAME = "de.entencenter.core.player.video_enhancement"

    private const val KEY_ENABLED = "enabled"
    private const val KEY_MODE = "mode"
    private const val KEY_UPSCALE = "upscale"
    private const val KEY_SHARPENING = "sharpening"
    private const val KEY_NOISE_REDUCTION = "noise_reduction"
    private const val KEY_TARGET_RESOLUTION = "target_resolution"

    private const val MIN_RAM_MB_TV = 1536
    private const val MIN_RAM_MB_MOBILE = 2048
    private const val MIN_CPU_CORES = 4

    enum class EnhancementMode {
        OFF, BASIC, HIGH
    }

    data class Config(
        val enabled: Boolean = false,
        val mode: EnhancementMode = EnhancementMode.OFF,
        val upscale: Boolean = false,
        val sharpening: Boolean = false,
        val noiseReduction: Boolean = false,
        val targetResolution: Int = 1080
    )

    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun isSupported(): Boolean {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        val ramMb = memoryInfo.totalMem / (1024 * 1024)

        val isTv = context.packageManager.hasSystemFeature("android.software.leanback")
        val minRam = if (isTv) MIN_RAM_MB_TV else MIN_RAM_MB_MOBILE

        if (ramMb < minRam) {
            Log.d(TAG, "Nicht unterstützt: RAM $ramMb MB < $minRam MB")
            return false
        }
        if (Runtime.availableProcessors() < MIN_CPU_CORES) {
            Log.d(TAG, "Nicht unterstützt: CPU-Kerne < $MIN_CPU_CORES")
            return false
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            Log.d(TAG, "Nicht unterstützt: API < 24")
            return false
        }

        return true
    }

    fun isEnabled(): Boolean {
        if (!isSupported()) return false
        return prefs.getBoolean(KEY_ENABLED, false)
    }

    fun setEnabled(enabled: Boolean) {
        val editor = prefs.edit()
        editor.putBoolean(KEY_ENABLED, enabled)
        editor.apply()
    }

    fun getConfig(): Config {
        val mode = try {
            EnhancementMode.valueOf(prefs.getString(KEY_MODE, EnhancementMode.OFF.name))
        } catch (e: IllegalArgumentException) {
            EnhancementMode.OFF
        }
        return Config(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            mode = mode,
            upscale = prefs.getBoolean(KEY_UPSCALE, false),
            sharpening = prefs.getBoolean(KEY_SHARPENING, false),
            noiseReduction = prefs.getBoolean(KEY_NOISE_REDUCTION, false),
            targetResolution = prefs.getInt(KEY_TARGET_RESOLUTION, 1080)
        )
    }

    fun saveConfig(config: Config) {
        val editor = prefs.edit()
        editor.putBoolean(KEY_ENABLED, config.enabled)
        editor.putString(KEY_MODE, config.mode.name)
        editor.putBoolean(KEY_UPSCALE, config.upscale)
        editor.putBoolean(KEY_SHARPENING, config.sharpening)
        editor.putBoolean(KEY_NOISE_REDUCTION, config.noiseReduction)
        editor.putInt(KEY_TARGET_RESOLUTION, config.targetResolution)
        editor.apply()
    }

    fun shouldShowOption(): Boolean {
        return isSupported()
    }

    fun getPerformanceWarning(): String? {
        if (isSupported()) return null

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        val ramMb = memoryInfo.totalMem / (1024 * 1024)
        val isTv = context.packageManager.hasSystemFeature("android.software.leanback")
        val minRam = if (isTv) MIN_RAM_MB_TV else MIN_RAM_MB_MOBILE

        return when {
            ramMb < minRam -> "Bildverbesserung nicht verfügbar: Zu wenig RAM (${ramMb} MB, empfohlen: $minRam MB)."
            Runtime.availableProcessors() < MIN_CPU_CORES -> "Bildverbesserung nicht verfügbar: Zu wenige CPU-Kerne."
            else -> "Bildverbesserung auf diesem Gerät nicht unterstützt."
        }
    }

    fun isActive(): Boolean {
        return isEnabled()
    }

    fun resetToDefaults() {
        val editor = prefs.edit()
        editor.clear()
        editor.apply()
    }

    fun getRecommendedMode(): EnhancementMode {
        if (!isSupported()) return EnhancementMode.OFF
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        val ramMb = memoryInfo.totalMem / (1024 * 1024)

        return when {
            ramMb >= 4096 && Runtime.availableProcessors() >= 8 -> EnhancementMode.HIGH
            ramMb >= 3072 -> EnhancementMode.BASIC
            else -> EnhancementMode.OFF
        }
    }
}
