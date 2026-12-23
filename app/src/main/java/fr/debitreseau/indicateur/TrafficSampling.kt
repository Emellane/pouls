package fr.debitreseau.indicateur

import android.net.TrafficStats
import android.os.SystemClock

/** Délai du premier échantillon après démarrage, réveil ou retour sur l'écran : affichage rapide. */
internal const val FIRST_SAMPLE_DELAY_MS = 350L

/**
 * Prélève les compteurs cumulés de trafic et l'horloge monotone, puis met à jour [SpeedCalculator].
 * Partagé par l'aperçu de l'activité et le service pour garantir exactement le même échantillonnage.
 */
internal fun SpeedCalculator.sampleTraffic() {
    sample(
        TrafficStats.getTotalRxBytes(),
        TrafficStats.getTotalTxBytes(),
        SystemClock.elapsedRealtime(),
    )
}
