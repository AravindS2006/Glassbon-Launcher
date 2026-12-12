package com.example.platform

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import java.lang.ref.WeakReference

/**
 * Narrowly scoped Accessibility Service dedicated exclusively to locking the screen via
 * [AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN] when the user taps the Gliss Launcher
 * lock button on devices without a dedicated Lock Screen app.
 *
 * Subscribes to zero accessibility events and sets `canRetrieveWindowContent="false"` so it
 * never reads screen content, keystrokes, or window hierarchy and consumes zero idle CPU.
 */
class GlissLockAccessibilityService : AccessibilityService() {

  override fun onServiceConnected() {
    super.onServiceConnected()
    instanceRef = WeakReference(this)
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    // Intentionally empty: zero event types requested in XML config.
  }

  override fun onInterrupt() {
    // No ongoing accessibility feedback or gestures to interrupt.
  }

  override fun onUnbind(intent: Intent?): Boolean {
    clearInstance()
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    clearInstance()
    super.onDestroy()
  }

  private fun clearInstance() {
    if (instanceRef?.get() === this) {
      instanceRef = null
    }
  }

  companion object {
    @Volatile
    private var instanceRef: WeakReference<GlissLockAccessibilityService>? = null

    val isSupportedOnDevice: Boolean
      get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

    fun lockScreenNow(): Boolean {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
      val service = instanceRef?.get() ?: return false
      return runCatching {
        service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
      }.getOrDefault(false)
    }

    fun isServiceEnabled(context: Context): Boolean {
      if (instanceRef?.get() != null) return true

      val expectedComponent = ComponentName(context, GlissLockAccessibilityService::class.java)
      val expectedFull = expectedComponent.flattenToString()
      val expectedShort = expectedComponent.flattenToShortString()
      val expectedClassName = GlissLockAccessibilityService::class.java.name

      val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
      if (am != null) {
        val enabled = runCatching {
          am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        }.getOrDefault(emptyList())
        val matched = enabled.any { info ->
          val id = info.id.orEmpty()
          id.equals(expectedFull, ignoreCase = true) ||
            id.equals(expectedShort, ignoreCase = true) ||
            (info.resolveInfo?.serviceInfo?.let { si ->
              si.packageName == context.packageName && si.name == expectedClassName
            } == true)
        }
        if (matched) return true
      }

      val settingValue = runCatching {
        Settings.Secure.getString(
          context.contentResolver,
          Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )
      }.getOrNull().orEmpty()

      if (settingValue.isBlank()) return false
      return settingValue.split(':').any { token ->
        val trimmed = token.trim()
        trimmed.equals(expectedFull, ignoreCase = true) ||
          trimmed.equals(expectedShort, ignoreCase = true)
      }
    }

    fun createAccessibilitySettingsIntent(): Intent {
      return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    }
  }
}
