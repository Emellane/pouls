package fr.debitreseau.indicateur

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.widget.FrameLayout
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Notification et canal sous Robolectric : textes, couleurs issues des ressources,
 * action « Arrêter », intents immuables et canal privé/muet.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@Suppress("DEPRECATION")
class NotificationFactoryTest {

    private val context: Application = RuntimeEnvironment.getApplication()

    @Test
    fun `createChannel cree le canal v3 muet et prive et supprime les anciens`() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel("debit_reseau_indicateur", "v1", NotificationManager.IMPORTANCE_LOW),
        )
        manager.createNotificationChannel(
            NotificationChannel("debit_reseau_indicateur_v2", "v2", NotificationManager.IMPORTANCE_LOW),
        )

        NotificationFactory(context).createChannel()

        assertNull(manager.getNotificationChannel("debit_reseau_indicateur"))
        assertNull(manager.getNotificationChannel("debit_reseau_indicateur_v2"))
        val channel = manager.getNotificationChannel(NotificationFactory.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel!!.importance)
        assertEquals(Notification.VISIBILITY_PRIVATE, channel.lockscreenVisibility)
        assertNull(channel.sound)
        assertFalse(channel.shouldVibrate())
        assertFalse(channel.shouldShowLights())
        assertFalse(channel.canShowBadge())
        assertEquals(context.getString(R.string.channel_name), channel.name)
        assertEquals(context.getString(R.string.channel_description), channel.description)
    }

    @Test
    fun `la notification porte les textes, l action arreter et des intents immuables`() {
        val downText = "1,5\u00A0Mo/s"
        val upText = "256\u00A0Ko/s"
        val notification = NotificationFactory(context).build(downText, upText, intervalMs = 2_000L)

        assertEquals(NotificationFactory.CHANNEL_ID, notification.channelId)
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertTrue(notification.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0)
        assertEquals(Notification.VISIBILITY_PRIVATE, notification.visibility)
        assertEquals(Notification.CATEGORY_STATUS, notification.category)
        assertEquals(
            context.getString(R.string.notif_title),
            notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString(),
        )
        assertEquals(
            context.getString(R.string.notif_text, downText, upText),
            notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString(),
        )

        assertNotNull(notification.contentIntent)
        assertNotNull(notification.deleteIntent)
        assertEquals(1, notification.actions.size)
        val stopAction = notification.actions[0]
        assertEquals(context.getString(R.string.action_stop), stopAction.title.toString())

        val content = shadowOf(notification.contentIntent)
        assertEquals(MainActivity::class.java.name, content.savedIntent.component?.className)
        assertTrue(content.isImmutable)
        assertTrue(content.flags and PendingIntent.FLAG_UPDATE_CURRENT != 0)
        assertTrue(content.savedIntent.flags and Intent.FLAG_ACTIVITY_SINGLE_TOP != 0)
        assertTrue(content.savedIntent.flags and Intent.FLAG_ACTIVITY_CLEAR_TOP != 0)

        val delete = shadowOf(notification.deleteIntent)
        assertEquals(SpeedService::class.java.name, delete.savedIntent.component?.className)
        assertEquals(SpeedService.ACTION_REPOST, delete.savedIntent.action)
        assertTrue(delete.isImmutable)

        val stop = shadowOf(stopAction.actionIntent)
        assertEquals(SpeedService::class.java.name, stop.savedIntent.component?.className)
        assertEquals(SpeedService.ACTION_STOP, stop.savedIntent.action)
        assertTrue(stop.isImmutable)
    }

    @Test
    fun `la vue compacte affiche les debits avec les couleurs de notification de jour`() {
        val downText = "1,5\u00A0Mo/s"
        val upText = "256\u00A0Ko/s"
        val notification = NotificationFactory(context).build(downText, upText, intervalMs = 1_000L)

        val compact = notification.contentView
        assertNotNull(compact)
        val view = compact!!.apply(context, FrameLayout(context))

        assertEquals(downText, view.findViewById<TextView>(R.id.notif_down).text.toString())
        assertEquals(upText, view.findViewById<TextView>(R.id.notif_up).text.toString())
        assertEquals(0xFF2A344A.toInt(), view.findViewById<TextView>(R.id.notif_down).currentTextColor)
        assertEquals(0xFF2A344A.toInt(), view.findViewById<TextView>(R.id.notif_up).currentTextColor)
        assertEquals(0xFF1C6A92.toInt(), view.findViewById<TextView>(R.id.notif_down_arrow).currentTextColor)
        assertEquals(0xFFB0492D.toInt(), view.findViewById<TextView>(R.id.notif_up_arrow).currentTextColor)

        val expanded = notification.bigContentView
        assertNotNull(expanded)
        val big = expanded!!.apply(context, FrameLayout(context))

        assertEquals(downText, big.findViewById<TextView>(R.id.notif_big_down).text.toString())
        assertEquals(upText, big.findViewById<TextView>(R.id.notif_big_up).text.toString())
        assertEquals(0xFF2A344A.toInt(), big.findViewById<TextView>(R.id.notif_big_down).currentTextColor)
        assertEquals(0xFF1C6A92.toInt(), big.findViewById<TextView>(R.id.notif_big_down_arrow).currentTextColor)
        assertEquals(0xFFB0492D.toInt(), big.findViewById<TextView>(R.id.notif_big_up_arrow).currentTextColor)
        assertEquals(
            context.getString(R.string.notif_hint, 1_000L / 1000),
            big.findViewById<TextView>(R.id.notif_big_hint).text.toString(),
        )
        assertEquals(0xFF56617E.toInt(), big.findViewById<TextView>(R.id.notif_big_hint).currentTextColor)
    }

    @Test
    @Config(sdk = [35], qualifiers = "night")
    fun `en volet sombre les couleurs de notification viennent de values-night`() {
        assertEquals(0xFFF7F4FF.toInt(), context.getColor(R.color.notif_value))
        assertEquals(0xFF9BDEF6.toInt(), context.getColor(R.color.notif_down))
        assertEquals(0xFFFFB9A2.toInt(), context.getColor(R.color.notif_up))
        assertEquals(0xFFCDD4E8.toInt(), context.getColor(R.color.notif_hint))

        val notification = NotificationFactory(context).build("1,0\u00A0Mo/s", "0\u00A0o/s", intervalMs = 5_000L)
        val compact = notification.contentView
        assertNotNull(compact)
        val view = compact!!.apply(context, FrameLayout(context))

        assertEquals(0xFFF7F4FF.toInt(), view.findViewById<TextView>(R.id.notif_down).currentTextColor)
        assertEquals(0xFF9BDEF6.toInt(), view.findViewById<TextView>(R.id.notif_down_arrow).currentTextColor)
        assertEquals(0xFFFFB9A2.toInt(), view.findViewById<TextView>(R.id.notif_up_arrow).currentTextColor)

        val expanded = notification.bigContentView
        assertNotNull(expanded)
        val big = expanded!!.apply(context, FrameLayout(context))
        assertEquals(
            context.getString(R.string.notif_hint, 5_000L / 1000),
            big.findViewById<TextView>(R.id.notif_big_hint).text.toString(),
        )
        assertEquals(0xFFCDD4E8.toInt(), big.findViewById<TextView>(R.id.notif_big_hint).currentTextColor)
    }
}
