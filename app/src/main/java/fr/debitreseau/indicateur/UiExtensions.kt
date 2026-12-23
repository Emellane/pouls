package fr.debitreseau.indicateur

import android.content.Context
import android.widget.TextView

/** Convertit des dp en pixels selon la densité de l'écran. */
internal fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

/** N'écrit dans le TextView que si le texte change vraiment (évite un re-layout inutile). */
internal fun TextView?.setTextIfChanged(value: String) {
    if (this != null && text.toString() != value) text = value
}
