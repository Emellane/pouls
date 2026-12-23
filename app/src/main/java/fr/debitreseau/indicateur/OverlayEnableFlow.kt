package fr.debitreseau.indicateur

/** Étape courante de l'activation de la pastille flottante (qui peut exiger deux permissions). */
internal enum class OverlayEnableState {
    /** Aucune activation de pastille en attente. */
    IDLE,

    /** L'écran système « Afficher par-dessus les autres applications » est ouvert. */
    AWAITING_OVERLAY_PERMISSION,

    /** La permission de superposition est acquise ; on attend la réponse à POST_NOTIFICATIONS. */
    AWAITING_NOTIFICATION_PERMISSION,
}

/**
 * Machine à états pure de l'activation de la pastille :
 *  1. permission « Afficher par-dessus les autres applications » (écran de réglages) ;
 *  2. permission des notifications, car la pastille est portée par le service de premier plan.
 * Quand les deux sont obtenues, l'appelant active l'indicateur et la pastille.
 */
internal class OverlayEnableFlow {

    var state: OverlayEnableState = OverlayEnableState.IDLE
        private set

    /** L'utilisateur demande la pastille sans permission de superposition : on ouvre les réglages. */
    fun awaitOverlayPermission() {
        state = OverlayEnableState.AWAITING_OVERLAY_PERMISSION
    }

    /** La superposition est accordée mais il manque la permission de notifications : on la demande. */
    fun awaitNotificationPermission() {
        state = OverlayEnableState.AWAITING_NOTIFICATION_PERMISSION
    }

    /** Abandonne l'activation en attente (permission refusée, réglages inaccessibles…). */
    fun cancel() {
        state = OverlayEnableState.IDLE
    }

    /**
     * Retour de l'écran des permissions de superposition.
     * Retourne vrai si une activation de pastille l'attendait et que la permission est accordée.
     */
    fun onOverlayPermissionResult(granted: Boolean): Boolean {
        if (state != OverlayEnableState.AWAITING_OVERLAY_PERMISSION) return false
        state = OverlayEnableState.IDLE
        return granted
    }

    /**
     * Réinitialise l'attente après la réponse à POST_NOTIFICATIONS.
     * Retourne vrai si cette demande servait à activer la pastille (et non le seul indicateur).
     */
    fun onNotificationPermissionResult(): Boolean {
        val forOverlay = state == OverlayEnableState.AWAITING_NOTIFICATION_PERMISSION
        state = OverlayEnableState.IDLE
        return forOverlay
    }
}
