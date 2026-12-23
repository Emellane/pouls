package fr.debitreseau.indicateur

import android.content.Context
import android.content.Intent

/**
 * Façade unique vers le service de l'indicateur : démarrage, arrêt et rafraîchissement.
 * L'activité et le récepteur de démarrage ne manipulent plus directement les intents du service.
 */
internal object IndicatorController {

    /** Vrai tant que le service est réellement en premier plan. */
    val isRunning: Boolean
        get() = SpeedService.isRunning

    /** Demande le démarrage (ou la relance) de l'indicateur. */
    fun start(context: Context) {
        context.startForegroundService(
            Intent(context, SpeedService::class.java).setAction(SpeedService.ACTION_START),
        )
    }

    /** Demande l'arrêt de l'indicateur (et de la pastille). */
    fun stop(context: Context) {
        context.startService(
            Intent(context, SpeedService::class.java).setAction(SpeedService.ACTION_STOP),
        )
    }

    /** Demande au service, s'il tourne, de réappliquer immédiatement fréquence, unité et pastille. */
    fun refreshIfRunning(context: Context) {
        if (!isRunning) return
        context.startService(
            Intent(context, SpeedService::class.java).setAction(SpeedService.ACTION_REFRESH),
        )
    }
}

/**
 * Décide, sans dépendance Android, si une diffusion système doit relancer l'indicateur :
 *  - après un redémarrage (BOOT_COMPLETED) : seulement si l'utilisateur veut l'indicateur
 *    et a laissé la relance automatique active ;
 *  - après une mise à jour de l'application (MY_PACKAGE_REPLACED) : dès que l'utilisateur
 *    veut l'indicateur, pour ne pas le laisser coupé après la mise à jour.
 */
internal object BootStartPolicy {
    fun shouldStart(action: String?, indicatorRequested: Boolean, autostart: Boolean): Boolean {
        if (!indicatorRequested) return false
        return when (action) {
            Intent.ACTION_BOOT_COMPLETED -> autostart
            Intent.ACTION_MY_PACKAGE_REPLACED -> true
            else -> false
        }
    }
}
