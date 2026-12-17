package com.example.platform

import android.app.Notification
import android.app.PendingIntent
import android.app.Person
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.annotation.VisibleForTesting
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LiveCallStatus {
  INCOMING,
  SCREENING,
  ONGOING
}

data class ActiveCallInfo(
  val key: String,
  val packageName: String,
  val appLabel: String,
  val callerName: String,
  val status: LiveCallStatus,
  val postedAtMs: Long,
  val contentIntent: PendingIntent? = null,
  val fullScreenIntent: PendingIntent? = null,
  val answerIntent: PendingIntent? = null,
  val declineIntent: PendingIntent? = null
) {
  val bestOpenIntent: PendingIntent?
    get() = contentIntent ?: fullScreenIntent
}

/**
 * In-memory-only registry of currently active/ringing calls observed by [GlissCallListenerService].
 * Never writes call notifications, contacts, or notification text to disk or network.
 */
object CallStateRegistry {
  private val lock = Any()
  private val activeByKey = LinkedHashMap<String, ActiveCallInfo>()

  private val _activeCalls = MutableStateFlow<List<ActiveCallInfo>>(emptyList())
  val activeCalls: StateFlow<List<ActiveCallInfo>> = _activeCalls.asStateFlow()

  private val _isListenerConnected = MutableStateFlow(false)
  val isListenerConnected: StateFlow<Boolean> = _isListenerConnected.asStateFlow()

  fun setListenerConnected(connected: Boolean) {
    _isListenerConnected.value = connected
    if (!connected) {
      clear()
    }
  }

  fun syncAll(calls: List<ActiveCallInfo>) {
    synchronized(lock) {
      activeByKey.clear()
      for (call in calls) {
        activeByKey[call.key] = call
      }
      publishSortedLocked()
    }
  }

  fun upsert(call: ActiveCallInfo) {
    synchronized(lock) {
      activeByKey[call.key] = call
      publishSortedLocked()
    }
  }

  fun removeByKey(key: String) {
    synchronized(lock) {
      if (activeByKey.remove(key) != null) {
        publishSortedLocked()
      }
    }
  }

  fun clear() {
    synchronized(lock) {
      if (activeByKey.isNotEmpty()) {
        activeByKey.clear()
        _activeCalls.value = emptyList()
      }
    }
  }

  private fun publishSortedLocked() {
    _activeCalls.value = activeByKey.values.sortedWith(
      compareBy<ActiveCallInfo> {
        when (it.status) {
          LiveCallStatus.INCOMING -> 0
          LiveCallStatus.SCREENING -> 1
          LiveCallStatus.ONGOING -> 2
        }
      }.thenByDescending { it.postedAtMs }
    )
  }
}

object CallNotificationParser {

  private const val EXTRA_CALL_TYPE = "android.callType"
  private const val EXTRA_CALL_PERSON = "android.callPerson"
  private const val EXTRA_ANSWER_INTENT = "android.answerIntent"
  private const val EXTRA_DECLINE_INTENT = "android.declineIntent"
  private const val EXTRA_HANG_UP_INTENT = "android.hangUpIntent"

  private const val CALL_TYPE_INCOMING = 1
  private const val CALL_TYPE_ONGOING = 2
  private const val CALL_TYPE_SCREENING = 3

  fun parse(
    sbn: StatusBarNotification,
    ownPackageName: String,
    packageManager: PackageManager
  ): ActiveCallInfo? {
    val pkg = sbn.packageName ?: return null
    if (pkg == ownPackageName) return null
    val notification = sbn.notification ?: return null
    if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return null

    val extras = notification.extras ?: Bundle.EMPTY
    val callType = readIntOrNull(extras, EXTRA_CALL_TYPE)
    val hasCallStyleExtras = callType != null && callType > 0 ||
      extras.containsKey(EXTRA_ANSWER_INTENT) ||
      extras.containsKey(EXTRA_DECLINE_INTENT) ||
      extras.containsKey(EXTRA_HANG_UP_INTENT)
    val isCallCategory = notification.category == Notification.CATEGORY_CALL

    if (!isCallCategory && !hasCallStyleExtras) {
      // Strict privacy boundary: non-call notifications are immediately ignored untouched.
      return null
    }

    val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
    val isInsistent = (notification.flags and Notification.FLAG_INSISTENT) != 0

    var answerIntent = getPendingIntentCompat(extras, EXTRA_ANSWER_INTENT)
    var declineIntent = getPendingIntentCompat(extras, EXTRA_DECLINE_INTENT)
      ?: getPendingIntentCompat(extras, EXTRA_HANG_UP_INTENT)

    val actions = notification.actions.orEmpty()
    if (answerIntent == null || declineIntent == null) {
      for (action in actions) {
        val intent = action.actionIntent ?: continue
        val title = action.title?.toString()?.trim()?.lowercase().orEmpty()
        if (title.isEmpty()) continue
        if (answerIntent == null && isAnswerActionTitle(title)) {
          answerIntent = intent
        } else if (declineIntent == null && isDeclineOrHangupActionTitle(title)) {
          declineIntent = intent
        }
      }
    }

    val rawTitle = extractCallerTitle(extras)
    val hasLiveSignal = isOngoing || isInsistent || hasCallStyleExtras ||
      answerIntent != null || declineIntent != null
    if (!hasLiveSignal) return null

    if (!isOngoing && answerIntent == null && rawTitle.contains("missed", ignoreCase = true)) {
      return null
    }

    val status = when {
      callType == CALL_TYPE_INCOMING -> LiveCallStatus.INCOMING
      callType == CALL_TYPE_SCREENING -> LiveCallStatus.SCREENING
      callType == CALL_TYPE_ONGOING -> LiveCallStatus.ONGOING
      answerIntent != null -> LiveCallStatus.INCOMING
      isInsistent -> LiveCallStatus.INCOMING
      else -> LiveCallStatus.ONGOING
    }

    val callerName = rawTitle.ifBlank {
      when (status) {
        LiveCallStatus.INCOMING -> "Incoming call"
        LiveCallStatus.SCREENING -> "Screening call"
        LiveCallStatus.ONGOING -> "Active call"
      }
    }
    val appLabel = resolveFriendlyAppLabel(pkg, packageManager)

    return ActiveCallInfo(
      key = sbn.key ?: "$pkg:${sbn.id}",
      packageName = pkg,
      appLabel = appLabel,
      callerName = callerName,
      status = status,
      postedAtMs = sbn.postTime,
      contentIntent = notification.contentIntent,
      fullScreenIntent = notification.fullScreenIntent,
      answerIntent = answerIntent,
      declineIntent = declineIntent
    )
  }

  private fun extractCallerTitle(extras: Bundle): String {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val personName = getPersonNameCompat(extras)
      if (!personName.isNullOrBlank()) return personName
    }
    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
    if (title.isNotEmpty()) return title.lineSequence().first().trim()
    return extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
  }

  private fun getPersonNameCompat(extras: Bundle): String? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
    val person = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      extras.getParcelable(EXTRA_CALL_PERSON, Person::class.java)
    } else {
      @Suppress("DEPRECATION")
      extras.getParcelable(EXTRA_CALL_PERSON) as? Person
    }
    return person?.name?.toString()?.trim()?.takeIf { it.isNotEmpty() }
  }

  private fun getPendingIntentCompat(extras: Bundle, key: String): PendingIntent? {
    if (!extras.containsKey(key)) return null
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      extras.getParcelable(key, PendingIntent::class.java)
    } else {
      @Suppress("DEPRECATION")
      extras.getParcelable(key) as? PendingIntent
    }
  }

  private fun readIntOrNull(extras: Bundle, key: String): Int? {
    if (!extras.containsKey(key)) return null
    return runCatching { extras.getInt(key, -1) }.getOrNull()?.takeIf { it >= 0 }
  }

  private fun isAnswerActionTitle(title: String): Boolean {
    return title.contains("answer") ||
      title.contains("accept") ||
      title.contains("pick up") ||
      title == "join"
  }

  private fun isDeclineOrHangupActionTitle(title: String): Boolean {
    return title.contains("decline") ||
      title.contains("reject") ||
      title.contains("hang up") ||
      title.contains("hangup") ||
      title.contains("end call") ||
      title == "end" ||
      title.contains("dismiss")
  }

  @VisibleForTesting
  internal fun resolveFriendlyAppLabel(packageName: String, packageManager: PackageManager): String {
    when (packageName) {
      "com.whatsapp" -> return "WhatsApp"
      "com.whatsapp.w4b" -> return "WA Business"
      "org.telegram.messenger", "org.telegram.messenger.web" -> return "Telegram"
      "com.google.android.apps.tachyon" -> return "Google Meet"
      "org.thoughtcrime.securesms" -> return "Signal"
      "com.truecaller" -> return "Truecaller"
      "com.google.android.dialer", "com.android.dialer", "com.android.incallui",
      "com.vivo.dialer", "com.samsung.android.dialer", "com.samsung.android.incallui",
      "com.oneplus.dialer", "com.android.server.telecom" -> return "Phone"
    }
    return runCatching {
      val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
      } else {
        @Suppress("DEPRECATION")
        packageManager.getApplicationInfo(packageName, 0)
      }
      packageManager.getApplicationLabel(info).toString().trim()
    }.getOrNull().orEmpty().ifBlank { "Call" }
  }
}

/**
 * Optional, user-consented [NotificationListenerService] that ONLY tracks active [Notification.CATEGORY_CALL]
 * alerts in memory so incoming Phone, WhatsApp, and VoIP calls are always visible and answerable right
 * from Gliss Launcher even when an OEM ROM hides heads-up or full-screen call pop-ups.
 */
class GlissCallListenerService : NotificationListenerService() {

  override fun onListenerConnected() {
    super.onListenerConnected()
    CallStateRegistry.setListenerConnected(true)
    refreshCurrentCalls()
  }

  override fun onListenerDisconnected() {
    CallStateRegistry.setListenerConnected(false)
    super.onListenerDisconnected()
  }

  override fun onDestroy() {
    CallStateRegistry.setListenerConnected(false)
    super.onDestroy()
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    val notification = sbn ?: return
    val parsed = CallNotificationParser.parse(notification, packageName, packageManager)
    if (parsed != null) {
      CallStateRegistry.upsert(parsed)
    } else {
      val key = notification.key ?: return
      CallStateRegistry.removeByKey(key)
    }
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    val key = sbn?.key ?: "${sbn?.packageName}:${sbn?.id}"
    CallStateRegistry.removeByKey(key)
  }

  private fun refreshCurrentCalls() {
    val current: Array<StatusBarNotification> =
      runCatching { activeNotifications }.getOrNull() ?: emptyArray()
    val calls = current.mapNotNull { sbn ->
      CallNotificationParser.parse(sbn, packageName, packageManager)
    }
    CallStateRegistry.syncAll(calls)
  }

  companion object {
    const val EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key"
    const val EXTRA_SHOW_FRAGMENT_ARGS = ":settings:show_fragment_args"

    fun isListenerEnabled(context: Context): Boolean {
      if (CallStateRegistry.isListenerConnected.value) return true
      val enabled = runCatching {
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
      }.getOrDefault(false)
      if (enabled) return true

      val flat = ComponentName(context, GlissCallListenerService::class.java).flattenToString()
      val short = ComponentName(context, GlissCallListenerService::class.java).flattenToShortString()
      val secure = runCatching {
        Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
      }.getOrNull().orEmpty()
      return secure.split(':').any { token ->
        val trimmed = token.trim()
        trimmed.equals(flat, ignoreCase = true) || trimmed.equals(short, ignoreCase = true)
      }
    }

    fun createNotificationListenerSettingsIntent(context: Context? = null): Intent {
      return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (context != null) {
          val component = ComponentName(
            context.packageName,
            GlissCallListenerService::class.java.name
          ).flattenToString()
          putExtra(EXTRA_FRAGMENT_ARG_KEY, component)
          putExtra(
            EXTRA_SHOW_FRAGMENT_ARGS,
            Bundle().apply {
              putString(EXTRA_FRAGMENT_ARG_KEY, component)
            }
          )
        }
      }
    }
  }
}
