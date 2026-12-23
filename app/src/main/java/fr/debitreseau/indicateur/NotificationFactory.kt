package fr.debitreseau.indicateur

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.RemoteViews

/**
 * Construit la notification permanente de l'indicateur (vues compacte et dépliée)
 * et gère son canal de notification.
 *
 * Les couleurs viennent des ressources (`values/colors.xml` pour un volet clair,
 * `values-night/colors.xml` pour un volet sombre) : variantes plus profondes sur
 * volet clair pour garder un contraste suffisant.
 */
internal class NotificationFactory(private val context: Context) {

    companion object {
        /**
         * Canal « v3 » : importance DEFAULT (la notification figure dans la liste principale,
         * en tête du volet, y compris sur One UI) mais visibilité PRIVATE (les débits sont
         * masqués sur l'écran verrouillé). Le canal reste muet : aucun son, aucune vibration,
         * aucun pop-up (réservé à l'importance HIGH).
         */
        const val CHANNEL_ID = "debit_reseau_indicateur_v3"

        /** Anciens canaux (v1 : importance LOW ; v2 : visible sur l'écran verrouillé), supprimés au démarrage. */
        private val LEGACY_CHANNEL_IDS = listOf("debit_reseau_indicateur", "debit_reseau_indicateur_v2")

        private const val PI_FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    }

    private val packageName = context.packageName
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    // Intents et action de notification mis en cache : construits une seule fois par service
    // au lieu d'être recréés (avec un appel binder au système) à chaque mise à jour du texte.
    private val contentPendingIntent: PendingIntent by lazy {
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP,
            ),
            PI_FLAGS,
        )
    }
    private val stopPendingIntent: PendingIntent by lazy {
        PendingIntent.getService(
            context,
            1,
            Intent(context, SpeedService::class.java).setAction(SpeedService.ACTION_STOP),
            PI_FLAGS,
        )
    }
    private val repostPendingIntent: PendingIntent by lazy {
        PendingIntent.getService(
            context,
            2,
            Intent(context, SpeedService::class.java).setAction(SpeedService.ACTION_REPOST),
            PI_FLAGS,
        )
    }
    private val stopAction: Notification.Action by lazy {
        Notification.Action.Builder(
            Icon.createWithResource(context, R.drawable.ic_stop),
            context.getString(R.string.action_stop),
            stopPendingIntent,
        ).build()
    }

    /** Crée le canal courant et supprime les anciens canaux devenus obsolètes. */
    fun createChannel() {
        LEGACY_CHANNEL_IDS.forEach { notificationManager.deleteNotificationChannel(it) }

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.channel_description)
            setShowBadge(false)
            // Les débits ne sont pas affichés sur l'écran verrouillé (masqués jusqu'au déverrouillage).
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    /** Construit la notification à partir des textes formatés et de la fréquence courante. */
    fun build(downText: String, upText: String, intervalMs: Long): Notification {
        val valueColor = context.getColor(R.color.notif_value)
        val downColor = context.getColor(R.color.notif_down)
        val upColor = context.getColor(R.color.notif_up)
        val hintColor = context.getColor(R.color.notif_hint)

        val compact = RemoteViews(packageName, R.layout.notification_speed).apply {
            setTextViewText(R.id.notif_down, downText)
            setTextViewText(R.id.notif_up, upText)
            setTextColor(R.id.notif_down_arrow, downColor)
            setTextColor(R.id.notif_up_arrow, upColor)
            setTextColor(R.id.notif_down, valueColor)
            setTextColor(R.id.notif_up, valueColor)
        }

        val expanded = RemoteViews(packageName, R.layout.notification_speed_big).apply {
            setTextViewText(R.id.notif_big_down, downText)
            setTextViewText(R.id.notif_big_up, upText)
            setTextColor(R.id.notif_big_down_arrow, downColor)
            setTextColor(R.id.notif_big_up_arrow, upColor)
            setTextColor(R.id.notif_big_down, valueColor)
            setTextColor(R.id.notif_big_up, valueColor)
            setTextViewText(R.id.notif_big_hint, context.getString(R.string.notif_hint, intervalMs / 1000))
            setTextColor(R.id.notif_big_hint, hintColor)
        }

        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_speed)
            .setContentTitle(context.getString(R.string.notif_title))
            .setContentText(context.getString(R.string.notif_text, downText, upText))
            .setContentIntent(contentPendingIntent)
            .setDeleteIntent(repostPendingIntent)
            .setOngoing(true)
            // Muet : le canal DEFAULT n'a ni son ni vibration, et le pop-up (heads-up)
            // est réservé à l'importance HIGH.
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setAutoCancel(false)
            .setLocalOnly(true)
            .setCategory(Notification.CATEGORY_STATUS)
            // Écran verrouillé : contenu masqué (les valeurs ne s'affichent qu'après déverrouillage).
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setStyle(Notification.DecoratedCustomViewStyle())
            .setCustomContentView(compact)
            .setCustomBigContentView(expanded)
            .addAction(stopAction)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        }
        return builder.build()
    }
}
