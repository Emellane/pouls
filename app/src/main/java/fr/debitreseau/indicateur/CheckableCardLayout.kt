package fr.debitreseau.indicateur

import android.content.Context
import android.os.Build
import android.util.AttributeSet
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Checkable
import android.widget.LinearLayout
import android.widget.Switch

/**
 * Carte cliquable qui se présente à TalkBack comme un seul interrupteur :
 * l'état coché est synchronisé avec le réglage sous-jacent par l'appelant.
 */
class CheckableCardLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr), Checkable {

    private var checkedState = false

    override fun isChecked(): Boolean = checkedState

    override fun setChecked(checked: Boolean) {
        checkedState = checked
    }

    override fun toggle() {
        performClick()
    }

    @Suppress("DEPRECATION")
    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.isCheckable = true
        info.isChecked = checkedState
        info.className = Switch::class.java.name
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            info.stateDescription = context.getString(
                if (checkedState) R.string.a11y_state_on else R.string.a11y_state_off,
            )
        }
    }

    override fun onInitializeAccessibilityEvent(event: AccessibilityEvent) {
        super.onInitializeAccessibilityEvent(event)
        event.isChecked = checkedState
        event.className = Switch::class.java.name
    }
}
