package fr.debitreseau.indicateur

import android.os.Handler
import android.os.Looper
import android.widget.TextView

/**
 * Aperçu local de l'écran d'accueil : n'échantillonne le débit que lorsque l'écran
 * de l'application est visible, alimente le mini-graphe et les deux grands chiffres.
 */
internal class PreviewController(
    private val prefs: AppPrefs,
    private val graph: SpeedGraphView,
    private val downView: TextView,
    private val upView: TextView,
    private val measuringText: String,
) {
    private val handler = Handler(Looper.getMainLooper())
    private val calculator = SpeedCalculator()
    private var downBps = 0.0
    private var upBps = 0.0
    private var measured = false
    private var active = false

    private val tick = object : Runnable {
        override fun run() {
            if (!active) return
            sample()
            measured = true
            graph.addSample(downBps, upBps)
            updateTexts()
            handler.postDelayed(this, prefs.intervalMs)
        }
    }

    /** (Re)démarre l'aperçu : remet le graphe à zéro et refait une mesure de ligne de base. */
    fun start() {
        handler.removeCallbacks(tick)
        active = true
        calculator.reset()
        downBps = 0.0
        upBps = 0.0
        measured = false
        graph.clear()
        graph.addSample(0.0, 0.0) // point de départ du tracé
        sample() // ligne de base : le premier vrai débit arrive dans ~350 ms
        updateTexts()
        graph.playReveal()
        handler.postDelayed(tick, FIRST_SAMPLE_DELAY_MS)
    }

    /** Arrête les mesures (écran masqué) : plus aucune tâche planifiée. */
    fun pause() {
        active = false
        handler.removeCallbacks(tick)
    }

    /** Réglages (unité, fréquence) modifiés : met à jour les textes et recale le prochain tick. */
    fun onSettingsChanged() {
        updateTexts()
        if (active) {
            handler.removeCallbacks(tick)
            handler.postDelayed(tick, FIRST_SAMPLE_DELAY_MS)
        }
    }

    private fun sample() {
        calculator.sampleTraffic()
        downBps = calculator.downBytesPerSecond
        upBps = calculator.upBytesPerSecond
    }

    private fun updateTexts() {
        if (!measured) {
            // Avant la première mesure : « Mesure… » plutôt qu'un « 0 o/s » trompeur.
            downView.setTextIfChanged(measuringText)
            upView.setTextIfChanged(measuringText)
            return
        }
        downView.setTextIfChanged(SpeedFormatter.format(downBps, prefs.useBits))
        upView.setTextIfChanged(SpeedFormatter.format(upBps, prefs.useBits))
    }
}
