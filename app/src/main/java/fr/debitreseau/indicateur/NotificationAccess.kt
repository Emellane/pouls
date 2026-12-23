package fr.debitreseau.indicateur

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/** Permission POST_NOTIFICATIONS : accordée d'office avant Android 13, demandée ensuite. */
internal fun Context.hasNotificationPermission(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

/** Vrai si l'application peut afficher des notifications (permission accordée et notifications non coupées). */
internal fun Context.notificationsAllowed(): Boolean =
    hasNotificationPermission() && getSystemService(NotificationManager::class.java).areNotificationsEnabled()
