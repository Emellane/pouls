package fr.debitreseau.indicateur

import kotlin.math.max

/**
 * Tampon circulaire pur des derniers débits de l'aperçu (octets/s) et de son échelle.
 * L'index 0 désigne l'échantillon le plus ancien conservé, [size] - 1 le plus récent.
 */
internal class GraphBuffer(val capacity: Int = DEFAULT_CAPACITY) {

    companion object {
        const val DEFAULT_CAPACITY = 40

        /** Marge au-dessus du pic pour que la courbe ne touche pas le haut du cadre. */
        private const val SCALE_HEADROOM = 1.12f

        /** Descente amortie de l'échelle par échantillon (8 %). */
        private const val SCALE_DECAY = 0.92f
    }

    init {
        require(capacity >= 2) { "capacité minimale : 2" }
    }

    private val downSamples = FloatArray(capacity)
    private val upSamples = FloatArray(capacity)
    private var head = 0

    /** Nombre d'échantillons actuellement conservés (au plus [capacity]). */
    var size = 0
        private set

    /** Échelle courante du tracé (octets/s), lissée entre deux échantillons. */
    var scaleMax = 1f
        private set

    /** Ajoute un point (débits en octets par seconde) et recalcule l'échelle. */
    fun add(downBytesPerSecond: Double, upBytesPerSecond: Double) {
        downSamples[head] = safe(downBytesPerSecond)
        upSamples[head] = safe(upBytesPerSecond)
        head = (head + 1) % capacity
        if (size < capacity) size++
        updateScale()
    }

    /** Efface l'historique (au démarrage de l'aperçu ou changement d'écran). */
    fun clear() {
        size = 0
        head = 0
        scaleMax = 1f
        downSamples.fill(0f)
        upSamples.fill(0f)
    }

    fun downAt(index: Int): Float = sampleAt(downSamples, index)

    fun upAt(index: Int): Float = sampleAt(upSamples, index)

    /** Un débit non fini ou négatif est traité comme nul. */
    private fun safe(value: Double): Float =
        if (value.isFinite() && value > 0.0) value.toFloat() else 0f

    private fun sampleAt(samples: FloatArray, index: Int): Float {
        require(index in 0 until size) { "index hors du tampon : $index" }
        val start = if (size < capacity) 0 else head
        return samples[(start + index) % capacity]
    }

    /**
     * Recalcule l'échelle : montée immédiate (le pic reste visible), descente amortie de 8 %
     * par échantillon pour que le tracé ne « saute » pas quand un pic sort de la fenêtre.
     */
    private fun updateScale() {
        var maxValue = 1f
        for (i in 0 until size) {
            maxValue = max(maxValue, max(downAt(i), upAt(i)))
        }
        val target = maxValue * SCALE_HEADROOM
        scaleMax = when {
            scaleMax <= 1f -> target
            target >= scaleMax -> target
            else -> max(target, scaleMax * SCALE_DECAY)
        }
    }
}
