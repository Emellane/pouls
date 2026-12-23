package fr.debitreseau.indicateur

/**
 * Calcule les débits descendant et montant à partir des compteurs cumulés de
 * [android.net.TrafficStats] et de l'horloge monotone (`SystemClock.elapsedRealtime`).
 *
 * Un lissage exponentiel (EMA) évite le clignotement des chiffres :
 * `débit = lissage × débit instantané + (1 − lissage) × débit précédent`.
 *
 * Classe pure (aucune dépendance Android) pour être testable sur la JVM.
 */
class SpeedCalculator(private val smoothing: Double = 0.5) {

    var downBytesPerSecond: Double = 0.0
        private set

    var upBytesPerSecond: Double = 0.0
        private set

    private var hasBaseline = false
    private var hasInstant = false
    private var lastRx = 0L
    private var lastTx = 0L
    private var lastTimeMs = 0L

    /** Oublie tout : le prochain échantillon servira de nouvelle ligne de base. */
    fun reset() {
        hasBaseline = false
        hasInstant = false
        lastRx = 0L
        lastTx = 0L
        lastTimeMs = 0L
        downBytesPerSecond = 0.0
        upBytesPerSecond = 0.0
    }

    /**
     * @param rxBytes compteur cumulé d'octets reçus (valeur négative = non pris en charge)
     * @param txBytes compteur cumulé d'octets envoyés
     * @param nowMs   horloge monotone en millisecondes
     */
    fun sample(rxBytes: Long, txBytes: Long, nowMs: Long) {
        val rx = if (rxBytes > 0L) rxBytes else 0L
        val tx = if (txBytes > 0L) txBytes else 0L

        if (!hasBaseline) {
            lastRx = rx
            lastTx = tx
            lastTimeMs = nowMs
            hasBaseline = true
            return
        }

        val dtMs = nowMs - lastTimeMs
        if (dtMs <= 0L) return

        // Un compteur qui diminue (réinitialisation, redémarrage d'interface) vaut zéro octet.
        val deltaRx = if (rx >= lastRx) rx - lastRx else 0L
        val deltaTx = if (tx >= lastTx) tx - lastTx else 0L
        lastRx = rx
        lastTx = tx
        lastTimeMs = nowMs

        val instantDown = deltaRx * 1000.0 / dtMs
        val instantUp = deltaTx * 1000.0 / dtMs

        if (!hasInstant || dtMs > LONG_GAP_MS) {
            // Premier intervalle (ou long trou après une pause) : pas de lissage.
            downBytesPerSecond = instantDown
            upBytesPerSecond = instantUp
            hasInstant = true
        } else {
            downBytesPerSecond = smoothing * instantDown + (1.0 - smoothing) * downBytesPerSecond
            upBytesPerSecond = smoothing * instantUp + (1.0 - smoothing) * upBytesPerSecond
        }
    }

    private companion object {
        /** Au-delà de 10 s entre deux mesures, on repart de la valeur instantanée. */
        const val LONG_GAP_MS = 10_000L
    }
}
