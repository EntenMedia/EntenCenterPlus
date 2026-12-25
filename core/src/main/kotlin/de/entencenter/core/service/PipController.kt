package de.entencenter.core.service

import android.annotation.RequiresApi
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Rational

/**
 * Steuert den Bild-in-Bild-Modus (Picture-in-Picture, PiP) für Android TV und Mobile.
 *
 * Die Implementierung kapselt die Android-System-API und prüft vorab, ob das
 * jeweilige Gerät PiP überhaupt unterstützt. Auf Android TV-Geräten ist PiP
 * häufig nicht verfügbar; in diesem Fall liefern alle Methoden sicher
 * [false] bzw. tun nichts.
 */
interface PipController {

    /** Gibt zurück, ob das aktuelle Gerät den PiP-Modus grundsätzlich unterstützt. */
    fun isSupported(context: Context): Boolean

    /**
     * Wechselt die übergebene Aktivität in den PiP-Modus mit Standardparametern.
     * Gibt [true] zurück, wenn der Wechsel angefordert wurde und das System
     * ihn voraussichtlich annimmt.
     */
    @RequiresApi(Build.VERSION_CODES.N)
    fun enterPictureInPicture(activity: Activity): Boolean

    /**
     * Wechselt die übergebene Aktivität in den PiP-Modus mit expliziten
     * [PictureInPictureParams].
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun enterPictureInPicture(activity: Activity, params: PictureInPictureParams): Boolean

    /** Aktualisiert die PiP-Parameter einer laufenden Aktivität. */
    @RequiresApi(Build.VERSION_CODES.O)
    fun setPictureInPictureParams(activity: Activity, params: PictureInPictureParams)

    /** Gibt zurück, ob sich die Aktivität gerade im PiP-Modus befindet. */
    @RequiresApi(Build.VERSION_CODES.N)
    fun isInPictureInPictureMode(activity: Activity): Boolean

    /**
     * Erzeugt Standard-[PictureInPictureParams] für ein 16:9-Video.
     * Das Seitenverhältnis kann über [aspectRatio] angepasst werden.
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun createDefaultParams(aspectRatio: Rational): PictureInPictureParams
}

/**
 * Standardimplementierung von [PipController] basierend auf den Android
 * System-APIs. Keine plattformspezifische UI-Logik, daher geeignet für
 * die gemeinsame Nutzung durch die Module tv und mobile.
 */
class PipControllerImpl : PipController {

    override fun isSupported(context: Context): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    @RequiresApi(Build.VERSION_CODES.N)
    override fun enterPictureInPicture(activity: Activity): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            activity.enterPictureInPicture(createDefaultParams(Rational(16, 9)))
        } else {
            activity.enterPictureInPicture()
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun enterPictureInPicture(activity: Activity, params: PictureInPictureParams): Boolean {
        return activity.enterPictureInPicture(params)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun setPictureInPictureParams(activity: Activity, params: PictureInPictureParams) {
        activity.setPictureInPictureParams(params)
    }

    @RequiresApi(Build.VERSION_CODES.N)
    override fun isInPictureInPictureMode(activity: Activity): Boolean {
        return activity.isInPictureInPictureMode
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun createDefaultParams(aspectRatio: Rational): PictureInPictureParams {
        return PictureInPictureParams.Builder()
            .setAspectRatio(aspectRatio)
            .build()
    }
}
