package fr.debitreseau.indicateur

import java.util.Locale

/**
 * Formate un débit (en octets par seconde) pour l'affichage :
 *  - mode octets : « 12,4 Mo/s », « 850 Ko/s », « 512 o/s » (base 1024) ;
 *  - mode bits   : « 99,2 Mb/s », « 8,0 Mb/s », « 400 bit/s » (base 1000).
 *
 * En dessous de l'unité de base, la valeur est arrondie à l'entier.
 * Au-dessus, on affiche une décimale sous 100 et aucune au-delà.
 */
object SpeedFormatter {

    private const val NBSP = '\u00A0'
    private val BYTE_UNITS = arrayOf("o/s", "Ko/s", "Mo/s", "Go/s", "To/s")
    private val BIT_UNITS = arrayOf("bit/s", "kb/s", "Mb/s", "Gb/s", "Tb/s")

    fun format(bytesPerSecond: Double, useBits: Boolean, locale: Locale = Locale.FRENCH): String {
        val safe = if (bytesPerSecond.isFinite() && bytesPerSecond > 0.0) bytesPerSecond else 0.0
        return if (useBits) {
            scale(safe * 8.0, 1000.0, BIT_UNITS, locale)
        } else {
            scale(safe, 1024.0, BYTE_UNITS, locale)
        }
    }

    private fun scale(value: Double, base: Double, units: Array<String>, locale: Locale): String {
        if (value <= 0.0) return "0$NBSP${units[0]}"

        var v = value
        var unit = 0
        while (v >= base && unit < units.lastIndex) {
            v /= base
            unit++
        }

        if (unit == 0) {
            // Débit inférieur à l'unité de base : entier dans l'unité de base.
            // Si l'arrondi atteint la base (ex. 999,6 o/s), on passe à l'unité suivante.
            if (Math.round(v) >= base) {
                v = 1.0
                unit = 1
            } else {
                return "${Math.round(v)}$NBSP${units[0]}"
            }
        }

        while (true) {
            val decimals = if (v < 100.0) 1 else 0
            val rounding = 0.5 / Math.pow(10.0, decimals.toDouble())
            // Après arrondi, « 1023,7 Ko/s » deviendrait « 1024 Ko/s » : on monte d'une unité.
            if (v + rounding >= base && unit < units.lastIndex) {
                v /= base
                unit++
                continue
            }
            return String.format(locale, "%.${decimals}f", v) + NBSP + units[unit]
        }
    }
}
