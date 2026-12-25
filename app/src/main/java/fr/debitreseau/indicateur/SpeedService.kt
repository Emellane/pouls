package fr.debitreseau.indicateur

import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.TextView

/**
 * Service de premier plan qui affiche le débit descendant et montant :
 *  1. dans une notification permanente, en tête du volet des notifications ;
 *  2. en option, dans une petite pastille flottante placée juste sous la barre d'état
 *     (fenêtre `TYPE_APPLICATION_OVERLAY`, permission « Afficher par-dessus les autres
 *     applications »), visible par-dessus toutes les applications et déplaçable du doigt.
 *
 * Choix d'efficacité énergétique :
 *  - aucun wakelock, aucune alarme, aucun accès réseau ;
 *  - lecture de deux compteurs noyau via TrafficStats (très peu coûteux) ;
 *  - aucun échantillonnage ni mise à jour quand l'écran est éteint ;
 *  - une seule tâche planifiée sur le Handler principal, à la fréquence choisie (1, 2 ou 5 s) ;
 *  - la notification n'est republiée que si son texte change réellement.
 */
class SpeedService : Service() {

    companion object {
        const val ACTION_START = "fr.debitreseau.indicateur.action.START"
        const val ACTION_STOP = "fr.debitreseau.indicateur.action.STOP"
        const val ACTION_REFRESH = "fr.debitreseau.indicateur.action.REFRESH"
        const val ACTION_REPOST = "fr.debitreseau.indicateur.action.REPOST"

        /** Diffusé à l'application quand l'indicateur démarre ou s'arrête (ex. action « Arrêter »). */
        const val ACTION_STATE_CHANGED = "fr.debitreseau.indicateur.action.STATE_CHANGED"

        /** Permission « signature » protégeant la diffusion d'état interne (voir le manifeste). */
        const val PERMISSION_INTERNAL_STATE = "fr.debitreseau.indicateur.permission.INTERNAL_STATE"

        const val NOTIFICATION_ID = 1001

        /** Pastille flottante : marge par rapport au bord droit et espace sous la barre d'état. */
        private const val OVERLAY_EDGE_MARGIN_DP = 8
        private const val OVERLAY_TOP_GAP_DP = 4

        /** Vrai tant que le service est réellement en premier plan (utilisé par l'activité). */
        @Volatile
        var isRunning: Boolean = false
            private set
    }

    private lateinit var prefs: AppPrefs
    private lateinit var notificationManager: NotificationManager
    private lateinit var notificationFactory: NotificationFactory
    private lateinit var powerManager: PowerManager
    private lateinit var windowManager: WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private val calculator = SpeedCalculator()

    private var downBps = 0.0
    private var upBps = 0.0
    private var screenOn = true
    private var receiverRegistered = false
    private var lastNotificationKey: String? = null

    // Pastille flottante (optionnelle)
    private var overlayView: View? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var overlayDown: TextView? = null
    private var overlayUp: TextView? = null

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!isRunning || !screenOn) return
            sampleNow()
            updateNotification(force = false)
            handler.postDelayed(this, prefs.intervalMs)
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> pauseSampling()
                Intent.ACTION_SCREEN_ON -> resumeSampling()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = AppPrefs(this)
        notificationManager = getSystemService(NotificationManager::class.java)
        notificationFactory = NotificationFactory(this)
        powerManager = getSystemService(PowerManager::class.java)
        windowManager = getSystemService(WindowManager::class.java)
        notificationFactory.createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int =
        if (dispatchAction(intent)) START_STICKY else START_NOT_STICKY

    /**
     * Traite l'action demandée. Retourne vrai si le service doit rester « sticky »
     * (redémarré par le système après un arrêt pour mémoire).
     */
    private fun dispatchAction(intent: Intent?): Boolean {
        when (intent?.action) {
            ACTION_STOP -> {
                stopIndicator()
                return false
            }
            ACTION_REFRESH -> {
                if (!isRunning) {
                    stopSelf()
                    return false
                }
                refreshSchedule()
            }
            ACTION_REPOST -> {
                if (!isRunning) {
                    stopSelf()
                    return false
                }
                // Notification balayée par l'utilisateur : on la réaffiche aussitôt.
                updateNotification(force = true)
                refreshSchedule()
            }
            else -> {
                // ACTION_START, ou redémarrage « sticky » par le système (intent null).
                if (intent == null && !prefs.indicatorRequested) {
                    stopSelf()
                    return false
                }
                startIndicator()
            }
        }
        return true
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        unregisterScreenReceiver()
        removeOverlay()
        isRunning = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (!isRunning) return
        // Thème clair/sombre changé : on réaccorde la notification.
        updateNotification(force = true)
        // Rotation / changement de taille d'écran : la pastille reste dans les limites visibles.
        clampOverlayToScreen()
    }

    // ------------------------------------------------------------------ cycle de vie

    private fun startIndicator() {
        prefs.indicatorRequested = true

        if (isRunning) {
            // Déjà lancé (double démarrage, réaffichage…) : on rafraîchit sans réinitialiser.
            updateNotification(force = true)
            refreshSchedule()
            return
        }

        val initialDownText = SpeedFormatter.format(downBps, prefs.useBits)
        val initialUpText = SpeedFormatter.format(upBps, prefs.useBits)
        enterForeground(notificationFactory.build(initialDownText, initialUpText, prefs.intervalMs))
        isRunning = true
        lastNotificationKey = notificationKey(initialDownText, initialUpText)

        registerScreenReceiver()
        screenOn = powerManager.isInteractive
        syncOverlayWithPrefs()
        if (screenOn) {
            calculator.reset()
            sampleNow() // ligne de base : le premier vrai débit arrive dans ~350 ms
            scheduleFirstTick()
        }
        notifyStateChanged()
    }

    /** Passe le service en premier plan avec le type « specialUse » déclaré au manifeste. */
    private fun enterForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopIndicator() {
        prefs.indicatorRequested = false
        prefs.overlayEnabled = false
        isRunning = false
        handler.removeCallbacks(tickRunnable)
        unregisterScreenReceiver()
        removeOverlay()
        calculator.reset()
        downBps = 0.0
        upBps = 0.0
        lastNotificationKey = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        notificationManager.cancel(NOTIFICATION_ID)
        notifyStateChanged()
        stopSelf()
    }

    /**
     * Prévient l'écran de l'application (s'il est visible) que l'indicateur s'est arrêté ou relancé.
     * La diffusion est limitée à notre paquet et protégée par une permission « signature » :
     * aucune autre application ne peut la lire ni en émettre une imitation.
     */
    private fun notifyStateChanged() {
        sendBroadcast(
            Intent(ACTION_STATE_CHANGED).setPackage(packageName),
            PERMISSION_INTERNAL_STATE,
        )
    }

    // ------------------------------------------------------------------ échantillonnage

    private fun sampleNow() {
        calculator.sampleTraffic()
        downBps = calculator.downBytesPerSecond
        upBps = calculator.upBytesPerSecond
    }

    private fun scheduleFirstTick() {
        handler.removeCallbacks(tickRunnable)
        if (isRunning && screenOn) handler.postDelayed(tickRunnable, FIRST_SAMPLE_DELAY_MS)
    }

    /** Réglages modifiés (unité, fréquence, pastille) : on republie et on recale la prochaine mesure. */
    private fun refreshSchedule() {
        handler.removeCallbacks(tickRunnable)
        if (!isRunning) return
        updateNotification(force = true)
        syncOverlayWithPrefs()
        if (screenOn) handler.postDelayed(tickRunnable, FIRST_SAMPLE_DELAY_MS)
    }

    private fun pauseSampling() {
        screenOn = false
        handler.removeCallbacks(tickRunnable)
        calculator.reset()
    }

    private fun resumeSampling() {
        if (!isRunning) return
        screenOn = true
        calculator.reset()
        sampleNow() // nouvelle ligne de base au réveil : pas de faux pic dû à la veille
        scheduleFirstTick()
    }

    // ------------------------------------------------------------------ pastille flottante

    /** Ajoute, met à jour ou retire la pastille flottante selon les réglages et la permission. */
    private fun syncOverlayWithPrefs() {
        if (!isRunning || !prefs.overlayEnabled) {
            removeOverlay()
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            // Permission retirée entre-temps : on désactive proprement l'option.
            prefs.overlayEnabled = false
            removeOverlay()
            notifyStateChanged()
            return
        }
        if (overlayView == null) {
            addOverlay()
        } else {
            updateOverlayTexts(
                SpeedFormatter.format(downBps, prefs.useBits),
                SpeedFormatter.format(upBps, prefs.useBits),
            )
        }
    }

    private fun updateOverlayTexts(downText: String, upText: String) {
        overlayDown.setTextIfChanged(downText)
        overlayUp.setTextIfChanged(upText)
    }

    private fun addOverlay() {
        removeOverlay()

        val view = LayoutInflater.from(this).inflate(R.layout.overlay_speed, null)
        val down = view.findViewById<TextView>(R.id.overlay_down)
        val up = view.findViewById<TextView>(R.id.overlay_up)
        down.text = SpeedFormatter.format(downBps, prefs.useBits)
        up.text = SpeedFormatter.format(upBps, prefs.useBits)

        // Mesure à taille libre pour connaître la largeur/hauteur de la pastille.
        view.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        val metrics = resources.displayMetrics
        // La pastille reste confinée entre le bas de la barre d'état/encoche et le haut de la
        // barre de navigation : elle ne peut jamais recouvrir les zones système.
        val verticalBounds = overlayVerticalBounds(view.measuredHeight)
        val defaultX = OverlayGeometry.defaultX(
            metrics.widthPixels,
            view.measuredWidth,
            dp(OVERLAY_EDGE_MARGIN_DP),
        )

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = OverlayGeometry.initialX(prefs.overlayX, defaultX, overlayMaxX(view.measuredWidth))
            y = OverlayGeometry.initialY(prefs.overlayY, verticalBounds)
            windowAnimations = 0
            title = getString(R.string.app_name)
        }

        view.setOnClickListener { openAppFromOverlay() }
        view.setOnTouchListener(OverlayTouchListener(params))

        try {
            windowManager.addView(view, params)
            overlayView = view
            overlayParams = params
            overlayDown = down
            overlayUp = up
        } catch (_: Exception) {
            // Fenêtre refusée par le système (permission retirée, constructeur…) :
            // on reste sur la notification, sans faire planter le service.
            overlayView = null
            overlayParams = null
            overlayDown = null
            overlayUp = null
            prefs.overlayEnabled = false
            notifyStateChanged()
        }
    }

    private fun removeOverlay() {
        val view = overlayView
        overlayView = null
        overlayParams = null
        overlayDown = null
        overlayUp = null
        if (view != null) {
            try {
                windowManager.removeViewImmediate(view)
            } catch (_: Exception) {
                // Déjà retirée.
            }
        }
    }

    private fun clampOverlayToScreen() {
        val view = overlayView ?: return
        val params = overlayParams ?: return
        val newX = OverlayGeometry.clampX(params.x, overlayMaxX(view.width))
        val newY = OverlayGeometry.clampY(params.y, overlayVerticalBounds(view.height))
        if (newX != params.x || newY != params.y) {
            params.x = newX
            params.y = newY
            try {
                windowManager.updateViewLayout(view, params)
            } catch (_: Exception) {
                // Fenêtre en cours de retrait.
            }
        }
    }

    private fun openAppFromOverlay() {
        try {
            startActivity(
                Intent(this, MainActivity::class.java).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP,
                ),
            )
        } catch (_: Exception) {
            // Démarrage refusé par le système : sans conséquence, la pastille reste affichée.
        }
    }

    /** Glisser pour déplacer la pastille ; un simple appui ouvre l'application. */
    private inner class OverlayTouchListener(
        private val params: WindowManager.LayoutParams,
    ) : View.OnTouchListener {
        private val dragState = OverlayDragState(ViewConfiguration.get(this@SpeedService).scaledTouchSlop)

        override fun onTouch(v: View, event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dragState.down(
                        x = params.x,
                        y = params.y,
                        rawX = event.rawX,
                        rawY = event.rawY,
                        maxX = overlayMaxX(v.width),
                        verticalBounds = overlayVerticalBounds(v.height),
                    )
                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    val moved = dragState.move(event.rawX, event.rawY) ?: return true
                    params.x = moved.x
                    params.y = moved.y
                    try {
                        windowManager.updateViewLayout(v, params)
                    } catch (_: Exception) {
                        // Fenêtre en cours de retrait.
                    }
                    return true
                }

                MotionEvent.ACTION_UP -> {
                    if (dragState.up()) {
                        prefs.overlayX = params.x
                        prefs.overlayY = params.y
                    } else {
                        v.performClick()
                    }
                    return true
                }

                MotionEvent.ACTION_CANCEL -> {
                    if (dragState.up()) {
                        prefs.overlayX = params.x
                        prefs.overlayY = params.y
                    }
                    return true
                }
            }
            return false
        }
    }

    private fun overlayMaxX(viewWidth: Int): Int =
        OverlayGeometry.maxX(resources.displayMetrics.widthPixels, viewWidth)

    /**
     * Bornes verticales autorisées pour la pastille (coordonnée y de la fenêtre overlay) :
     * de [minY] = bas de la barre d'état / encoche + petit espace, à [maxY] = haut de la barre
     * de navigation - hauteur de la pastille - petit espace. La pastille ne peut ainsi jamais
     * chevaucher les barres système.
     */
    private fun overlayVerticalBounds(viewHeight: Int): IntRange {
        val screenHeight = resources.displayMetrics.heightPixels
        val topInset = statusBarHeightPx()
        var bottomInset = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val insets = windowManager.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
                )
                bottomInset = insets.bottom
            } catch (_: Exception) {
                // Garde la valeur de repli (0).
            }
        }
        return OverlayGeometry.verticalBounds(
            screenHeight = screenHeight,
            viewHeight = viewHeight,
            topInset = topInset,
            bottomInset = bottomInset,
            gapPx = dp(OVERLAY_TOP_GAP_DP),
        )
    }

    /** Hauteur de la barre d'état (zone de découpe comprise) en pixels. */
    private fun statusBarHeightPx(): Int {
        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
        val fallback = if (resId > 0) resources.getDimensionPixelSize(resId) else dp(24)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val insets = windowManager.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout(),
                )
                return maxOf(insets.top, fallback)
            } catch (_: Exception) {
                // Contexte non visuel ou méthode indisponible : on garde la valeur de ressource.
            }
        }
        return fallback
    }

    // ------------------------------------------------------------------ diffusion

    private fun registerScreenReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(screenReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun unregisterScreenReceiver() {
        if (!receiverRegistered) return
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: IllegalArgumentException) {
            // Déjà désenregistré.
        }
        receiverRegistered = false
    }

    // ------------------------------------------------------------------ notification

    private fun notificationKey(downText: String, upText: String): String =
        "$downText|$upText|${prefs.intervalMs}|${isNightMode()}"

    private fun updateNotification(force: Boolean) {
        val downText = SpeedFormatter.format(downBps, prefs.useBits)
        val upText = SpeedFormatter.format(upBps, prefs.useBits)

        // La pastille flottante, si elle est affichée, suit les mêmes valeurs.
        updateOverlayTexts(downText, upText)

        val key = notificationKey(downText, upText)
        if (!force && key == lastNotificationKey) return
        lastNotificationKey = key
        notificationManager.notify(
            NOTIFICATION_ID,
            notificationFactory.build(downText, upText, prefs.intervalMs),
        )
    }

    private fun isNightMode(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
}
