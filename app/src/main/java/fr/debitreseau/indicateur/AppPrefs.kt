package fr.debitreseau.indicateur

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences

/** Réglages persistants de l'application (SharedPreferences). */
class AppPrefs(context: Context) {

    private val sp = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /**
     * Écrit immédiatement sur disque, contrairement à apply() qui est asynchrone :
     * la fréquence, l'unité et les autres réglages doivent survivre à un arrêt brutal
     * de l'application juste après leur modification.
     */
    @SuppressLint("ApplySharedPref")
    private fun persist(block: SharedPreferences.Editor.() -> Unit) {
        val editor = sp.edit()
        editor.block()
        editor.commit()
    }

    /**
     * L'utilisateur demande-t-il l'indicateur ? (sert aussi à la relance au démarrage)
     * La clé SharedPreferences historique `"enabled"` est conservée pour ne pas perdre le réglage.
     */
    var indicatorRequested: Boolean
        get() = sp.getBoolean(KEY_INDICATOR_REQUESTED, false)
        set(value) = persist { putBoolean(KEY_INDICATOR_REQUESTED, value) }

    /** Période de rafraîchissement en millisecondes : 1 000, 2 000 ou 5 000. */
    var intervalMs: Long
        get() = sanitizeIntervalMs(sp.getLong(KEY_INTERVAL, DEFAULT_INTERVAL))
        set(value) = persist { putLong(KEY_INTERVAL, sanitizeIntervalMs(value)) }

    /** false = octets/s (Mo/s), true = bits/s (Mb/s). */
    var useBits: Boolean
        get() = sp.getBoolean(KEY_USE_BITS, false)
        set(value) = persist { putBoolean(KEY_USE_BITS, value) }

    /** Relancer l'indicateur après un redémarrage du téléphone s'il était actif. */
    var autostart: Boolean
        get() = sp.getBoolean(KEY_AUTOSTART, true)
        set(value) = persist { putBoolean(KEY_AUTOSTART, value) }

    /** Afficher la pastille flottante (en plus de la notification) quand l'indicateur est actif. */
    var overlayEnabled: Boolean
        get() = sp.getBoolean(KEY_OVERLAY_ENABLED, false)
        set(value) = persist { putBoolean(KEY_OVERLAY_ENABLED, value) }

    /** Dernière position de la pastille (pixels depuis le coin haut-gauche), -1 = position par défaut. */
    var overlayX: Int
        get() = sp.getInt(KEY_OVERLAY_X, -1)
        set(value) = persist { putInt(KEY_OVERLAY_X, value) }

    var overlayY: Int
        get() = sp.getInt(KEY_OVERLAY_Y, -1)
        set(value) = persist { putInt(KEY_OVERLAY_Y, value) }

    companion object {
        const val INTERVAL_1S = 1_000L
        const val INTERVAL_2S = 2_000L
        const val INTERVAL_5S = 5_000L
        val ALLOWED_INTERVALS = setOf(INTERVAL_1S, INTERVAL_2S, INTERVAL_5S)
        const val DEFAULT_INTERVAL = INTERVAL_1S

        /** Ramène une fréquence non prise en charge à la valeur par défaut. */
        fun sanitizeIntervalMs(value: Long): Long = if (value in ALLOWED_INTERVALS) value else DEFAULT_INTERVAL

        private const val FILE = "debit_reseau_prefs"
        private const val KEY_INDICATOR_REQUESTED = "enabled"
        private const val KEY_INTERVAL = "interval_ms"
        private const val KEY_USE_BITS = "use_bits"
        private const val KEY_AUTOSTART = "autostart"
        private const val KEY_OVERLAY_ENABLED = "overlay_enabled"
        private const val KEY_OVERLAY_X = "overlay_x"
        private const val KEY_OVERLAY_Y = "overlay_y"
    }
}
