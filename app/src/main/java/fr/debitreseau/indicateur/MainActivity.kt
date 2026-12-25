package fr.debitreseau.indicateur

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/**
 * Écran unique, en thème sombre :
 *  - carte principal avec aperçu en direct (grands chiffres + mini-graphe) ;
 *  - interrupteur d'activation de l'indicateur ;
 *  - pastille flottante optionnelle (permission « Afficher par-dessus les autres applications ») ;
 *  - réglages en segments : fréquence (1 / 2 / 5 s), unité (Mo/s ou Mb/s) ;
 *  - relance au démarrage.
 *
 * L'aperçu n'échantillonne que lorsque l'écran de l'application est visible.
 */
class MainActivity : Activity() {

    companion object {
        private const val REQ_POST_NOTIFICATIONS = 42
        private const val DOT_INACTIVE_ALPHA = 0.35f
    }

    private lateinit var prefs: AppPrefs
    private lateinit var enableCard: CheckableCardLayout
    private lateinit var overlayCard: CheckableCardLayout
    private lateinit var autostartCard: CheckableCardLayout
    private lateinit var switchEnabled: Switch
    private lateinit var switchOverlay: Switch
    private lateinit var switchAutostart: Switch
    private lateinit var seg1s: TextView
    private lateinit var seg2s: TextView
    private lateinit var seg5s: TextView
    private lateinit var segBytes: TextView
    private lateinit var segBits: TextView
    private lateinit var intervalCaption: TextView
    private lateinit var unitCaption: TextView
    private lateinit var previewUnit: TextView
    private lateinit var previewDown: TextView
    private lateinit var previewUp: TextView
    private lateinit var enableStatus: TextView
    private lateinit var badgeText: TextView
    private lateinit var footerText: TextView
    private lateinit var notesToggle: TextView
    private lateinit var notesBody: View
    private lateinit var rootView: ScrollView
    private lateinit var contentView: LinearLayout
    private lateinit var liveDot: View
    private lateinit var preview: PreviewController

    private var dotPulse: ObjectAnimator? = null
    // Effets d'ouverture : une seule fois par lancement à froid.
    private var launchEffectsPending = false
    private var launchEffectsRunning = false
    private val launchStart = Runnable { startLaunchEffects() }

    private var notesExpanded = false
    private var updatingUi = false
    private var resumed = false
    private var stateReceiverRegistered = false
    private val overlayFlow = OverlayEnableFlow()

    /** Reçu quand l'indicateur est arrêté depuis la notification (bouton « Arrêter »). */
    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == SpeedService.ACTION_STATE_CHANGED) syncUiFromPrefs()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = AppPrefs(this)
        setContentView(R.layout.activity_main)

        // Anti-tapjacking (Android 12+) : masque les fenêtres flottantes des autres applications
        // (y compris notre propre pastille) tant que l'écran de l'application est visible.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            window.setHideOverlayWindows(true)
        }

        bindViews()
        preview = PreviewController(
            prefs,
            findViewById(R.id.speed_graph),
            previewDown,
            previewUp,
            getString(R.string.speed_measuring),
        )
        setupEdgeToEdge()
        setupListeners()
        applyNotesState()

        // Lancement à froid uniquement : prépare les effets d'ouverture avant le premier dessin.
        // Si les animations sont désactivées dans le système, l'écran reste directement statique.
        if (savedInstanceState == null && ValueAnimator.areAnimatorsEnabled()) {
            prepareLaunchEffects()
        }
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        applySystemBarAppearance()
        // API < 30 : redemande les insets après avoir activé le dessin sous les barres système.
        findViewById<View>(R.id.root).requestApplyInsets()
        registerStateReceiver()
        ensureServiceIfEnabled()
        syncUiFromPrefs()
        consumePendingOverlayPermission()
        if (launchEffectsPending && !launchEffectsRunning) {
            launchEffectsPending = false
            launchEffectsRunning = true
            contentView.post(launchStart)
        }
        preview.start()
    }

    override fun onPause() {
        resumed = false
        preview.pause()
        stopDotPulse()
        cancelLaunchEffects()
        unregisterStateReceiver()
        super.onPause()
    }

    private fun registerStateReceiver() {
        if (stateReceiverRegistered) return
        val filter = IntentFilter(SpeedService.ACTION_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // API 33+ : le receveur n'accepte que les diffusions du système ou de l'application elle-même.
            registerReceiver(stateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiverInternal(stateReceiver, filter)
        }
        stateReceiverRegistered = true
    }

    /**
     * API < 33 : le drapeau RECEIVER_NOT_EXPORTED n'existe pas. On exige la permission
     * « signature » INTERNAL_STATE : seules les applications signées avec la même clé que
     * nous (donc nous-mêmes) peuvent émettre la diffusion d'état, en plus du setPackage.
     */
    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private fun registerReceiverInternal(receiver: BroadcastReceiver, filter: IntentFilter) {
        registerReceiver(receiver, filter, SpeedService.PERMISSION_INTERNAL_STATE, null)
    }

    private fun unregisterStateReceiver() {
        if (!stateReceiverRegistered) return
        try {
            unregisterReceiver(stateReceiver)
        } catch (_: IllegalArgumentException) {
            // Déjà désenregistré.
        }
        stateReceiverRegistered = false
    }

    // ------------------------------------------------------------------ vues

    private fun bindViews() {
        rootView = findViewById(R.id.root)
        contentView = findViewById(R.id.content)
        liveDot = findViewById(R.id.live_dot)
        badgeText = findViewById(R.id.live_badge_text)
        enableCard = findViewById(R.id.row_enable)
        overlayCard = findViewById(R.id.row_overlay)
        autostartCard = findViewById(R.id.row_autostart)
        switchEnabled = findViewById(R.id.switch_enabled)
        switchOverlay = findViewById(R.id.switch_overlay)
        switchAutostart = findViewById(R.id.switch_autostart)
        seg1s = findViewById(R.id.seg_1s)
        seg2s = findViewById(R.id.seg_2s)
        seg5s = findViewById(R.id.seg_5s)
        segBytes = findViewById(R.id.seg_bytes)
        segBits = findViewById(R.id.seg_bits)
        intervalCaption = findViewById(R.id.interval_caption)
        unitCaption = findViewById(R.id.unit_caption)
        previewUnit = findViewById(R.id.preview_unit)
        previewDown = findViewById(R.id.preview_down)
        previewUp = findViewById(R.id.preview_up)
        enableStatus = findViewById(R.id.enable_status)
        footerText = findViewById(R.id.footer)
        notesToggle = findViewById(R.id.notes_toggle)
        notesBody = findViewById(R.id.notes_body)
        footerText.text = getString(R.string.footer, appVersionName())
    }

    @Suppress("DEPRECATION")
    private fun appVersionName(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
                .versionName.orEmpty()
        } else {
            packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        }

    /** Branche une carte cliquable sur son interrupteur et synchronise l'état coché (TalkBack). */
    private fun bindCheckableCard(
        card: CheckableCardLayout,
        toggle: Switch,
        onChecked: (Boolean) -> Unit,
    ) {
        card.setOnClickListener { toggle.toggle() }
        toggle.setOnCheckedChangeListener { _, isChecked ->
            if (updatingUi) return@setOnCheckedChangeListener
            card.isChecked = isChecked
            onChecked(isChecked)
        }
    }

    private fun setupListeners() {
        // Toute la carte « Notification de débit » est cliquable, pas seulement l'interrupteur.
        bindCheckableCard(enableCard, switchEnabled) { isChecked ->
            if (isChecked) onEnableRequested() else disableIndicator()
        }

        // Pastille flottante : toute la carte est cliquable.
        bindCheckableCard(overlayCard, switchOverlay) { isChecked ->
            if (isChecked) onOverlayEnableRequested() else disableOverlay()
        }

        // Sélecteurs en segments (remplacent les cases radio : plus compacts, plus lisibles).
        seg1s.setOnClickListener { selectInterval(AppPrefs.INTERVAL_1S) }
        seg2s.setOnClickListener { selectInterval(AppPrefs.INTERVAL_2S) }
        seg5s.setOnClickListener { selectInterval(AppPrefs.INTERVAL_5S) }
        segBytes.setOnClickListener { selectUnit(useBits = false) }
        segBits.setOnClickListener { selectUnit(useBits = true) }

        // Relance au démarrage : carte complète cliquable, état coché synchronisé pour TalkBack.
        bindCheckableCard(autostartCard, switchAutostart) { isChecked ->
            prefs.autostart = isChecked
        }

        notesToggle.setOnClickListener { setNotesExpanded(!notesExpanded) }
    }

    /** Notes explicatives repliables (repliées par défaut pour alléger le bas de l'écran). */
    private fun setNotesExpanded(expanded: Boolean) {
        if (notesExpanded == expanded) return
        notesExpanded = expanded
        applyNotesState()
    }

    private fun applyNotesState() {
        notesBody.visibility = if (notesExpanded) View.VISIBLE else View.GONE
        notesToggle.setTextIfChanged(
            getString(if (notesExpanded) R.string.notes_title_expanded else R.string.notes_title_collapsed),
        )
        notesToggle.contentDescription = getString(
            if (notesExpanded) R.string.notes_a11y_hide else R.string.notes_a11y_show,
        )
    }

    private fun setupEdgeToEdge() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        }

        val root = findViewById<ScrollView>(R.id.root)
        val content = findViewById<LinearLayout>(R.id.content)
        // Marges lues dans les ressources : values-sw600dp élargit les côtés sur grands écrans.
        val baseH = resources.getDimensionPixelSize(R.dimen.content_padding_h)
        val baseTop = resources.getDimensionPixelSize(R.dimen.content_padding_top)
        val baseBottom = resources.getDimensionPixelSize(R.dimen.content_padding_bottom)

        root.setOnApplyWindowInsetsListener { _, insets ->
            val left: Int
            val top: Int
            val right: Int
            val bottom: Int
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
                )
                left = bars.left
                top = bars.top
                right = bars.right
                bottom = bars.bottom
            } else {
                @Suppress("DEPRECATION")
                left = insets.systemWindowInsetLeft
                @Suppress("DEPRECATION")
                top = insets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                right = insets.systemWindowInsetRight
                @Suppress("DEPRECATION")
                bottom = insets.systemWindowInsetBottom
            }
            content.setPadding(baseH + left, baseTop + top, baseH + right, baseBottom + bottom)
            insets
        }
    }

    /** L'application est en thème sombre : icônes des barres système toujours claires. */
    private fun applySystemBarAppearance() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            window.insetsController?.setSystemBarsAppearance(0, mask)
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }

        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.O) {
            // Android 8.0 ne sait pas afficher d'icônes claires sur une barre de navigation claire.
            window.navigationBarColor = 0x40000000
        }
    }

    // ------------------------------------------------------------------ effets d'ouverture

    /**
     * Prépare, avant le premier dessin, l'état de départ des effets d'ouverture :
     * volet principal translucide et très légèrement réduit, sections masquées.
     * Rien n'est animé si les animations système sont désactivées.
     */
    private fun prepareLaunchEffects() {
        rootView.alpha = 0f
        rootView.scaleX = 0.985f
        rootView.scaleY = 0.985f
        for (i in 0 until contentView.childCount) {
            val child = contentView.getChildAt(i)
            child.alpha = 0f
            child.translationY = dp(14).toFloat()
        }
        resetLiveDot()
        launchEffectsPending = true
    }

    /** Fondu + léger zoom du volet, puis révélation échelonnée des sections. */
    private fun startLaunchEffects() {
        if (!resumed || !ValueAnimator.areAnimatorsEnabled()) {
            resetLaunchEffects()
            return
        }
        rootView.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(220L)
            .setInterpolator(DecelerateInterpolator())
            .start()
        for (i in 0 until contentView.childCount) {
            contentView.getChildAt(i).animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(40L + i * 45L)
                .setDuration(320L)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
    }

    /** Interrompt les effets d'ouverture en cours (mise en pause ou destruction). */
    private fun cancelLaunchEffects() {
        contentView.removeCallbacks(launchStart)
        if (!launchEffectsPending && !launchEffectsRunning) return
        rootView.animate().cancel()
        for (i in 0 until contentView.childCount) {
            contentView.getChildAt(i).animate().cancel()
        }
        resetLaunchEffects()
    }

    /** État final statique (animations désactivées, pause en pleine ouverture...). */
    private fun resetLaunchEffects() {
        launchEffectsPending = false
        launchEffectsRunning = false
        rootView.alpha = 1f
        rootView.scaleX = 1f
        rootView.scaleY = 1f
        for (i in 0 until contentView.childCount) {
            val child = contentView.getChildAt(i)
            child.alpha = 1f
            child.translationY = 0f
        }
    }

    /** Pulsation douce du point menthe quand l'indicateur est actif, uniquement écran visible. */
    private fun startDotPulse() {
        stopDotPulse()
        if (!resumed || !prefs.indicatorRequested || !ValueAnimator.areAnimatorsEnabled()) return
        val pulse = ObjectAnimator.ofPropertyValuesHolder(
            liveDot,
            PropertyValuesHolder.ofFloat(View.ALPHA, 1f, DOT_INACTIVE_ALPHA),
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 0.8f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 0.8f),
        )
        pulse.duration = 900L
        pulse.repeatCount = ValueAnimator.INFINITE
        pulse.repeatMode = ValueAnimator.REVERSE
        pulse.interpolator = AccelerateDecelerateInterpolator()
        pulse.start()
        dotPulse = pulse
    }

    private fun stopDotPulse() {
        dotPulse?.cancel()
        dotPulse = null
        resetLiveDot()
    }

    private fun resetLiveDot() {
        // Point plein et animé quand l'indicateur tourne, point statique atténué sinon.
        liveDot.alpha = if (prefs.indicatorRequested) 1f else DOT_INACTIVE_ALPHA
        liveDot.scaleX = 1f
        liveDot.scaleY = 1f
    }

    // ------------------------------------------------------------------ synchronisation UI

    private fun syncUiFromPrefs() {
        // Si les notifications ont été désactivées entre-temps, on montre l'indicateur comme arrêté.
        if (prefs.indicatorRequested && !notificationsAllowed()) {
            stopIndicatorAndOverlay()
        }

        // Pastille demandée mais devenue impossible (permission retirée, indicateur arrêté) :
        // on remet le réglage à zéro et on retire la pastille si le service tourne encore.
        if (prefs.overlayEnabled && (!prefs.indicatorRequested || !Settings.canDrawOverlays(this))) {
            prefs.overlayEnabled = false
            IndicatorController.refreshIfRunning(this)
        }

        updatingUi = true
        switchEnabled.isChecked = prefs.indicatorRequested
        switchOverlay.isChecked = prefs.overlayEnabled
        switchAutostart.isChecked = prefs.autostart
        enableCard.isChecked = prefs.indicatorRequested
        overlayCard.isChecked = prefs.overlayEnabled
        autostartCard.isChecked = prefs.autostart
        updatingUi = false

        updateEnableStatus()
        updateBadge()
        updateSegmentSelection()
    }

    /** Sous-titre persistant de la carte principale : cause du blocage ou promesse normale. */
    private fun updateEnableStatus() {
        val allowed = notificationsAllowed()
        val statusRes = when {
            !hasNotificationPermission() -> R.string.enable_required_status
            !allowed -> R.string.enable_disabled_status
            else -> R.string.enable_subtitle
        }
        val status = getString(statusRes)
        enableStatus.setTextIfChanged(status)
        enableStatus.setTextColor(getColor(if (allowed) R.color.text_secondary else R.color.up))
        // Un seul libellé accessible pour la carte, mis à jour avec le statut.
        enableCard.contentDescription = getString(R.string.enable_title) + ", " + status
    }

    /** Badge d'en-tête piloté par l'état réel ; le point ne pulse que si l'indicateur tourne. */
    private fun updateBadge() {
        val active = prefs.indicatorRequested
        badgeText.setTextIfChanged(
            getString(if (active) R.string.live_badge_active else R.string.live_badge_stopped),
        )
        if (resumed && active) startDotPulse() else stopDotPulse()
    }

    private fun updateSegmentSelection() {
        setSegmentState(seg1s, prefs.intervalMs == AppPrefs.INTERVAL_1S)
        setSegmentState(seg2s, prefs.intervalMs == AppPrefs.INTERVAL_2S)
        setSegmentState(seg5s, prefs.intervalMs == AppPrefs.INTERVAL_5S)
        setSegmentState(segBytes, !prefs.useBits)
        setSegmentState(segBits, prefs.useBits)

        intervalCaption.setTextIfChanged(
            getString(
                when (prefs.intervalMs) {
                    AppPrefs.INTERVAL_2S -> R.string.interval_caption_balanced
                    AppPrefs.INTERVAL_5S -> R.string.interval_caption_eco
                    else -> R.string.interval_caption_realtime
                },
            ),
        )
        unitCaption.setTextIfChanged(
            getString(if (prefs.useBits) R.string.unit_caption_bits else R.string.unit_caption_bytes),
        )
        previewUnit.setTextIfChanged(getString(if (prefs.useBits) R.string.segment_bits else R.string.segment_bytes))
    }

    /** État sélectionné du segment : visuel + annonce TalkBack (API 30+ : stateDescription). */
    private fun setSegmentState(segment: TextView, selected: Boolean) {
        segment.isSelected = selected
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            segment.stateDescription = getString(
                if (selected) R.string.a11y_selected else R.string.a11y_not_selected,
            )
        }
    }

    private fun setSwitchEnabled(checked: Boolean) {
        updatingUi = true
        switchEnabled.isChecked = checked
        enableCard.isChecked = checked
        updatingUi = false
        updateEnableStatus()
        updateBadge()
    }

    private fun setSwitchOverlay(checked: Boolean) {
        updatingUi = true
        switchOverlay.isChecked = checked
        overlayCard.isChecked = checked
        updatingUi = false
    }

    private fun selectInterval(intervalMs: Long) {
        if (prefs.intervalMs == intervalMs) return
        prefs.intervalMs = intervalMs
        updateSegmentSelection()
        onSettingsChanged()
    }

    private fun selectUnit(useBits: Boolean) {
        if (prefs.useBits == useBits) return
        prefs.useBits = useBits
        updateSegmentSelection()
        onSettingsChanged()
    }

    private fun onSettingsChanged() {
        // Recale l'aperçu sur la nouvelle fréquence et met à jour les textes.
        preview.onSettingsChanged()
        // Prévient le service s'il tourne pour qu'il applique immédiatement unité et fréquence.
        IndicatorController.refreshIfRunning(this)
    }

    // ------------------------------------------------------------------ activation

    private fun ensureServiceIfEnabled() {
        if (prefs.indicatorRequested && !IndicatorController.isRunning && notificationsAllowed()) {
            IndicatorController.start(this)
        }
    }

    private fun onEnableRequested() {
        if (notificationsAllowed()) {
            enableIndicator()
            return
        }
        if (!hasNotificationPermission()) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_POST_NOTIFICATIONS)
        } else {
            // Permission accordée mais notifications coupées dans les réglages du système.
            setSwitchEnabled(false)
            Toast.makeText(this, R.string.notifications_disabled_toast, Toast.LENGTH_LONG).show()
            openNotificationSettings()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_POST_NOTIFICATIONS) return

        val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
        val forOverlay = overlayFlow.onNotificationPermissionResult()
        if (granted && notificationsAllowed()) {
            // La pastille active déjà l'indicateur en même temps : un seul démarrage du service.
            if (forOverlay) enableOverlayAndIndicator() else enableIndicator()
        } else {
            setSwitchEnabled(false)
            setSwitchOverlay(false)
            Toast.makeText(this, R.string.permission_denied_toast, Toast.LENGTH_LONG).show()
            val canAskAgain = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
            if (!canAskAgain && !granted) openNotificationSettings()
        }
    }

    private fun enableIndicator() {
        prefs.indicatorRequested = true
        IndicatorController.start(this)
        setSwitchEnabled(true)
    }

    private fun disableIndicator() {
        stopIndicatorAndOverlay()
        setSwitchEnabled(false)
        setSwitchOverlay(false)
    }

    /** Désactive l'indicateur et la pastille dans les préférences, puis demande l'arrêt du service. */
    private fun stopIndicatorAndOverlay() {
        prefs.indicatorRequested = false
        prefs.overlayEnabled = false
        IndicatorController.stop(this)
    }

    // ------------------------------------------------------------------ pastille flottante

    /**
     * La pastille flottante a besoin de deux autorisations :
     *  1. « Afficher par-dessus les autres applications » (écran de réglages système) ;
     *  2. les notifications, car elle est portée par le même service de premier plan que l'indicateur.
     * Une fois les deux obtenues, l'indicateur est activé (s'il ne l'était pas) et la pastille s'affiche.
     */
    private fun onOverlayEnableRequested() {
        if (!Settings.canDrawOverlays(this)) {
            setSwitchOverlay(false)
            overlayFlow.awaitOverlayPermission()
            openOverlaySettings()
            return
        }
        continueEnableOverlay()
    }

    private fun continueEnableOverlay() {
        if (!notificationsAllowed()) {
            if (!hasNotificationPermission()) {
                overlayFlow.awaitNotificationPermission()
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_POST_NOTIFICATIONS)
                return
            }
            // Permission accordée mais notifications coupées dans les réglages du système.
            overlayFlow.cancel()
            setSwitchOverlay(false)
            Toast.makeText(this, R.string.notifications_disabled_toast, Toast.LENGTH_LONG).show()
            openNotificationSettings()
            return
        }
        enableOverlayAndIndicator()
    }

    private fun enableOverlayAndIndicator() {
        if (!prefs.indicatorRequested || !IndicatorController.isRunning) {
            prefs.indicatorRequested = true
            IndicatorController.start(this)
            setSwitchEnabled(true)
        }
        prefs.overlayEnabled = true
        setSwitchOverlay(true)
        // Service déjà lancé : il ajoute la pastille immédiatement ; sinon startIndicator()
        // lira overlayEnabled=true au démarrage et créera la pastille.
        IndicatorController.refreshIfRunning(this)
    }

    private fun disableOverlay() {
        prefs.overlayEnabled = false
        setSwitchOverlay(false)
        IndicatorController.refreshIfRunning(this)
    }

    /** Appelé à chaque retour sur l'écran : vérifie la permission accordée dans les réglages système. */
    private fun consumePendingOverlayPermission() {
        if (overlayFlow.state != OverlayEnableState.AWAITING_OVERLAY_PERMISSION) return
        if (!overlayFlow.onOverlayPermissionResult(Settings.canDrawOverlays(this))) {
            setSwitchOverlay(false)
            Toast.makeText(this, R.string.overlay_permission_denied_toast, Toast.LENGTH_LONG).show()
            return
        }
        continueEnableOverlay()
    }

    private fun openOverlaySettings() {
        try {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName"),
                ),
            )
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
            } catch (_: Exception) {
                overlayFlow.cancel()
                setSwitchOverlay(false)
                Toast.makeText(this, R.string.overlay_permission_denied_toast, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun openNotificationSettings() {
        try {
            startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
            )
        } catch (_: Exception) {
            try {
                startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:$packageName"),
                    ),
                )
            } catch (_: Exception) {
                // Aucun écran de réglages accessible : le message affiché suffit.
            }
        }
    }
}
