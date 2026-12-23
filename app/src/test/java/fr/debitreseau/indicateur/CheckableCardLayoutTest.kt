package fr.debitreseau.indicateur

import android.content.Context
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Switch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Carte cliquable accessible : état coché, clic et annonce TalkBack. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@Suppress("DEPRECATION")
class CheckableCardLayoutTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    fun `l etat coche est stocke`() {
        val card = CheckableCardLayout(context)
        assertFalse(card.isChecked)

        card.isChecked = true
        assertTrue(card.isChecked)

        card.setChecked(false)
        assertFalse(card.isChecked)
    }

    @Test
    fun `toggle declenche le clic de la carte`() {
        val card = CheckableCardLayout(context)
        var clicks = 0
        card.setOnClickListener { clicks++ }

        card.toggle()
        card.toggle()

        assertEquals(2, clicks)
    }

    @Test
    fun `le noeud d accessibilite se presente comme un interrupteur coche`() {
        val card = CheckableCardLayout(context)
        card.isChecked = true
        val info = AccessibilityNodeInfo.obtain()
        @Suppress("DEPRECATION")
        card.onInitializeAccessibilityNodeInfo(info)

        assertTrue(info.isCheckable)
        assertTrue(info.isChecked)
        assertEquals(Switch::class.java.name, info.className.toString())
        assertEquals(context.getString(R.string.a11y_state_on), info.stateDescription.toString())

        card.isChecked = false
        val unchecked = AccessibilityNodeInfo.obtain()
        @Suppress("DEPRECATION")
        card.onInitializeAccessibilityNodeInfo(unchecked)
        assertTrue(unchecked.isCheckable)
        assertFalse(unchecked.isChecked)
        assertEquals(context.getString(R.string.a11y_state_off), unchecked.stateDescription.toString())
    }

    @Test
    fun `l evenement d accessibilite porte l etat coche et le role interrupteur`() {
        val card = CheckableCardLayout(context)
        card.isChecked = true
        val event = AccessibilityEvent.obtain()

        card.onInitializeAccessibilityEvent(event)

        assertTrue(event.isChecked)
        assertEquals(Switch::class.java.name, event.className.toString())
    }
}
