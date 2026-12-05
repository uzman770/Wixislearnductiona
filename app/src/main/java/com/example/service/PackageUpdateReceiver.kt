package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.VaultPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PackageUpdateReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent?) {
    if (intent?.action != Intent.ACTION_MY_PACKAGE_REPLACED) return

    val pendingResult = goAsync()
    val appContext = context.applicationContext
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val prefs = VaultPreferences(appContext)
        val now = System.currentTimeMillis()
        val isStrictActive = prefs.getStrictModeConfig().isActiveAt(now)
        val isBlockerOn = prefs.isBlockerEnabled.first()
        val isAdultOn = prefs.isAdultBlockEnabled.first()

        val shouldGuard = isStrictActive || isBlockerOn || isAdultOn
        if (shouldGuard && !UrlGuardAccessibilityService.isServiceEnabled(appContext)) {
          showReenableNotification(appContext, isStrictActive)
        }
      } catch (_: Throwable) {
        // Best-effort check after package replacement
      } finally {
        pendingResult.finish()
      }
    }
  }

  private fun showReenableNotification(context: Context, isStrictActive: Boolean) {
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      return
    }

    val manager =
      context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.update_alert_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply {
            description = context.getString(R.string.update_alert_channel_desc)
          }
      manager.createNotificationChannel(channel)
    }

    val settingsIntent =
      Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        NOTIFICATION_ID,
        settingsIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val bodyText =
      if (isStrictActive) context.getString(R.string.update_alert_body_strict)
      else context.getString(R.string.update_alert_body_normal)

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_shield_alert)
        .setContentTitle(context.getString(R.string.update_alert_title))
        .setContentText(bodyText)
        .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    manager.notify(NOTIFICATION_ID, notification)
  }

  companion object {
    private const val CHANNEL_ID = "protection_alerts"
    private const val NOTIFICATION_ID = 4091
  }
}
