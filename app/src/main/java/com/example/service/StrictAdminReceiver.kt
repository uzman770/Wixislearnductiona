package com.example.service

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.R
import com.example.data.local.VaultPreferences
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

class StrictAdminReceiver : DeviceAdminReceiver() {

  override fun onDisableRequested(context: Context, intent: Intent): CharSequence? {
    val isStrictActive =
      try {
        runBlocking {
          withTimeoutOrNull(300L) {
            VaultPreferences(context.applicationContext)
              .getStrictModeConfig()
              .isActiveAt(System.currentTimeMillis())
          } ?: false
        }
      } catch (_: Throwable) {
        false
      }

    return if (isStrictActive) {
      context.getString(R.string.device_admin_disable_locked_warning)
    } else {
      null
    }
  }

  companion object {
    fun componentName(context: Context): ComponentName =
      ComponentName(context.applicationContext, StrictAdminReceiver::class.java)

    fun isAdminActive(context: Context): Boolean {
      val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
      return dpm?.isAdminActive(componentName(context)) == true
    }

    fun createEnableAdminIntent(context: Context): Intent {
      return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
        putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, componentName(context))
        putExtra(
          DevicePolicyManager.EXTRA_ADD_EXPLANATION,
          context.getString(R.string.device_admin_explanation),
        )
      }
    }

    fun disableAdmin(context: Context): Boolean {
      val dpm =
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
          ?: return false
      val component = componentName(context)
      if (!dpm.isAdminActive(component)) return true
      dpm.removeActiveAdmin(component)
      return !dpm.isAdminActive(component)
    }
  }
}
