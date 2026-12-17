package com.example.platform

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.telecom.TelecomManager

data class CallingAppCandidate(
  val packageName: String,
  val label: String,
  val roleLabel: String
)

data class OemCallGuide(
  val deviceFamily: String,
  val summary: String,
  val checklist: List<String>
)

object CallCompatibilityHelper {

  private val knownVoipPackages = listOf(
    "com.whatsapp" to "WhatsApp",
    "com.whatsapp.w4b" to "WhatsApp Business",
    "org.telegram.messenger" to "Telegram",
    "org.telegram.messenger.web" to "Telegram",
    "com.google.android.apps.tachyon" to "Google Meet",
    "org.thoughtcrime.securesms" to "Signal",
    "com.truecaller" to "Truecaller"
  )

  private val fallbackDialerPackages = listOf(
    "com.google.android.dialer",
    "com.vivo.dialer",
    "com.samsung.android.dialer",
    "com.oneplus.dialer",
    "com.android.dialer",
    "com.android.contacts"
  )

  fun oemCallGuideFor(
    manufacturer: String = Build.MANUFACTURER.orEmpty(),
    brand: String = Build.BRAND.orEmpty()
  ): OemCallGuide {
    val vendor = "$manufacturer $brand".lowercase()
    return when {
      vendor.contains("vivo") || vendor.contains("iqoo") -> OemCallGuide(
        deviceFamily = "Vivo / iQOO (Funtouch OS / OriginOS)",
        summary = "Vivo & iQOO link incoming call floating capsules to the stock launcher. Switching Home exposes stricter background pop-up & banner rules on Phone and WhatsApp.",
        checklist = listOf(
          "Tap Pop-up below for Phone & WhatsApp → Incoming calls → enable Floating notifications & Lock screen.",
          "Tap Full-Screen / App Info → allow Display over other apps, Show on Lock screen & Background pop-ups.",
          "Set Battery to Unrestricted and enable Autostart in iManager for Phone & WhatsApp."
        )
      )
      vendor.contains("xiaomi") || vendor.contains("redmi") || vendor.contains("poco") -> OemCallGuide(
        deviceFamily = "Xiaomi / HyperOS / MIUI",
        summary = "MIUI & HyperOS block background pop-up windows and floating call banners unless granted per app.",
        checklist = listOf(
          "Tap App Info → Other permissions → allow Display pop-up windows while running in the background & Show on Lock screen.",
          "Tap Pop-up below → turn ON Floating notifications for Incoming calls.",
          "Set Battery saver to No restrictions for Phone & WhatsApp."
        )
      )
      vendor.contains("oneplus") || vendor.contains("oppo") || vendor.contains("realme") -> OemCallGuide(
        deviceFamily = "OnePlus / Oppo / Realme",
        summary = "ColorOS & OxygenOS suspend VoIP wake-ups and call banners when apps stay in optimized battery mode.",
        checklist = listOf(
          "Tap Pop-up below → Incoming calls → enable Banner & Lock screen alerts.",
          "Tap Full-Screen below to verify full-screen call alerts are allowed.",
          "In App Info → Battery usage → enable Allow background activity."
        )
      )
      vendor.contains("samsung") -> OemCallGuide(
        deviceFamily = "Samsung One UI",
        summary = "Android 14+ & One UI can mute VoIP full-screen intents or hide call pop-ups if Sleeping apps or channel alerts are restricted.",
        checklist = listOf(
          "Tap Pop-up below → Incoming calls → set to Alert & Show as pop-up.",
          "Tap Full-Screen below and make sure Phone & WhatsApp are allowed.",
          "In App Info → Battery → select Unrestricted."
        )
      )
      else -> OemCallGuide(
        deviceFamily = "Android 14+ Call Compatibility",
        summary = "Android 14+ restricts Full-Screen Call intents and heads-up pop-ups per app unless both notifications and full-screen alerts are enabled.",
        checklist = listOf(
          "Tap Pop-up below for Phone & WhatsApp → verify Incoming calls is set to Urgent / Pop on screen.",
          "Tap Full-Screen below to confirm Full-screen notifications are allowed.",
          "Enable Gliss Live Call Banner above so active calls stay visible on your Home screen."
        )
      )
    }
  }

  fun discoverCallingApps(context: Context): List<CallingAppCandidate> {
    val pm = context.packageManager
    val seen = LinkedHashSet<String>()
    val result = ArrayList<CallingAppCandidate>()

    val defaultDialerPkg = resolveDefaultDialerPackage(context)
    if (defaultDialerPkg != null && seen.add(defaultDialerPkg)) {
      val label = resolvePackageLabel(pm, defaultDialerPkg) ?: "Phone"
      result.add(
        CallingAppCandidate(
          packageName = defaultDialerPkg,
          label = label,
          roleLabel = "Default Phone"
        )
      )
    } else {
      for (dialerPkg in fallbackDialerPackages) {
        if (seen.contains(dialerPkg)) continue
        val label = resolvePackageLabel(pm, dialerPkg)
        if (label != null && seen.add(dialerPkg)) {
          result.add(
            CallingAppCandidate(
              packageName = dialerPkg,
              label = label,
              roleLabel = "Phone"
            )
          )
          break
        }
      }
    }

    for ((pkg, defaultName) in knownVoipPackages) {
      if (seen.contains(pkg)) continue
      val label = resolvePackageLabel(pm, pkg)
      if (label != null && seen.add(pkg)) {
        result.add(
          CallingAppCandidate(
            packageName = pkg,
            label = label.ifBlank { defaultName },
            roleLabel = "VoIP & Calls"
          )
        )
      }
    }
    return result
  }

  fun resolveDefaultDialerPackage(context: Context): String? {
    val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
    val telecomPkg = runCatching { telecom?.defaultDialerPackage }.getOrNull()
    if (!telecomPkg.isNullOrBlank() && telecomPkg != "android") {
      return telecomPkg
    }
    val dialIntent = Intent(Intent.ACTION_DIAL)
    val resolved = runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.resolveActivity(
          dialIntent,
          PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
        )
      } else {
        @Suppress("DEPRECATION")
        context.packageManager.resolveActivity(dialIntent, PackageManager.MATCH_DEFAULT_ONLY)
      }
    }.getOrNull()
    val pkg = resolved?.activityInfo?.packageName
    if (pkg.isNullOrBlank() || pkg == "android" || pkg.contains("resolver", ignoreCase = true)) {
      return null
    }
    return pkg
  }

  /**
   * Dispatches a call [PendingIntent] from foreground Gliss Launcher using Android 14+ BAL opt-in
   * (`MODE_BACKGROUND_ACTIVITY_START_ALLOWED`), gracefully falling back to bringing [fallbackPackage]
   * to foreground if the token is missing, canceled, or blocked.
   */
  fun sendCallPendingIntent(
    context: Context,
    pendingIntent: PendingIntent?,
    fallbackPackage: String? = null,
    allowPackageFallback: Boolean = true
  ): Boolean {
    if (pendingIntent != null) {
      val sent = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
          val options = ActivityOptions.makeBasic().apply {
            pendingIntentBackgroundActivityStartMode =
              ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
          }.toBundle()
          pendingIntent.send(context, 0, null, null, null, null, options)
        } else {
          pendingIntent.send()
        }
        true
      }.getOrDefault(false)
      if (sent) return true
    }

    if (allowPackageFallback && !fallbackPackage.isNullOrBlank()) {
      return openCallingAppPackage(context, fallbackPackage)
    }
    return false
  }

  fun openCallingAppPackage(context: Context, packageName: String): Boolean {
    val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    } ?: return false
    return runCatching {
      context.startActivity(launchIntent)
      true
    }.getOrDefault(false)
  }

  fun openAppNotificationSettings(context: Context, targetPackageName: String): Boolean {
    val intents = listOf(
      Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, targetPackageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      },
      createAppInfoIntent(targetPackageName)
    )
    return startFirstAvailable(context, intents)
  }

  fun openFullScreenOrNotificationSettings(context: Context, targetPackageName: String): Boolean {
    val candidates = buildList {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        add(
          Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
            data = Uri.fromParts("package", targetPackageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        )
      }
      add(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
          putExtra(Settings.EXTRA_APP_PACKAGE, targetPackageName)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      )
      add(createAppInfoIntent(targetPackageName))
    }
    return startFirstAvailable(context, candidates)
  }

  fun openAppInfoSettings(context: Context, targetPackageName: String): Boolean {
    return startFirstAvailable(context, listOf(createAppInfoIntent(targetPackageName)))
  }

  fun createAppInfoIntent(targetPackageName: String): Intent {
    return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
      data = Uri.fromParts("package", targetPackageName, null)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  private fun startFirstAvailable(context: Context, candidates: List<Intent>): Boolean {
    for (intent in candidates) {
      val ok = runCatching {
        context.startActivity(intent)
        true
      }.getOrDefault(false)
      if (ok) return true
    }
    return false
  }

  private fun resolvePackageLabel(pm: PackageManager, packageName: String): String? {
    return runCatching {
      val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
      } else {
        @Suppress("DEPRECATION")
        pm.getApplicationInfo(packageName, 0)
      }
      pm.getApplicationLabel(appInfo).toString().trim()
    }.getOrNull()?.takeIf { it.isNotEmpty() }
  }
}
