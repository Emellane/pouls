package fr.debitreseau.indicateur

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Relance l'indicateur après un redémarrage du téléphone (si l'option est active)
 * ou après une mise à jour de l'application (pour ne pas laisser l'indicateur coupé).
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = AppPrefs(context)
        if (!BootStartPolicy.shouldStart(intent.action, prefs.indicatorRequested, prefs.autostart)) return
        if (!context.notificationsAllowed()) return

        try {
            IndicatorController.start(context)
        } catch (_: Exception) {
            // Certains constructeurs bloquent le démarrage d'un service de premier plan au boot :
            // l'indicateur reprendra simplement à la prochaine ouverture de l'application.
        }
    }
}
