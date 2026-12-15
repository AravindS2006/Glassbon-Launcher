package com.example.platform

import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings

object SystemActionsHelper {

  fun openAppInfo(context: Context, packageName: String): Boolean {
    return try {
      val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      true
    } catch (_: ActivityNotFoundException) {
      false
    } catch (_: SecurityException) {
      false
    }
  }

  fun requestUninstall(context: Context, packageName: String): Boolean {
    return openAppInfo(context, packageName)
  }

  fun openDeviceSettings(context: Context): Boolean {
    return try {
      val intent = Intent(Settings.ACTION_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      true
    } catch (_: ActivityNotFoundException) {
      false
    }
  }

  /**
   * Opens Android's System Navigation / Gesture settings when exposed by the OEM,
   * gracefully falling back to Display or main Device Settings.
   */
  fun openSystemNavigationSettings(context: Context): Boolean {
    val needsNewTask = context !is android.app.Activity
    val candidates = listOf(
      Intent("android.settings.SYSTEM_NAVIGATION_SETTINGS"),
      Intent("com.android.settings.GESTURE_NAVIGATION_SETTINGS"),
      Intent(Settings.ACTION_DISPLAY_SETTINGS),
      Intent(Settings.ACTION_SETTINGS)
    )
    for (intent in candidates) {
      if (needsNewTask) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      if (tryStartActivity(context, intent)) return true
    }
    return false
  }

  /**
   * Launches Android's built-in Wallpaper Crop & Set UI for [imageUri] using zero permissions.
   * Lets users sync Gliss's active Forest or custom wallpaper to the OS system wallpaper so
   * Recents/Overview transitions never flash to a mismatched wallpaper.
   */
  fun launchSystemWallpaperSync(context: Context, imageUri: Uri): Boolean {
    val needsNewTask = context !is android.app.Activity
    val cropIntent = runCatching {
      WallpaperManager.getInstance(context).getCropAndSetWallpaperIntent(imageUri).apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    }.getOrNull()
    if (cropIntent != null && tryStartActivity(context, cropIntent)) {
      return true
    }

    val attachIntent = Intent(Intent.ACTION_ATTACH_DATA).apply {
      addCategory(Intent.CATEGORY_DEFAULT)
      setDataAndType(imageUri, "image/jpeg")
      putExtra("mimeType", "image/jpeg")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val chooser = Intent.createChooser(attachIntent, "Set as System Wallpaper").apply {
      if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return tryStartActivity(context, chooser)
  }

  fun openLockScreenSettings(context: Context): Boolean {
    val candidates = listOf(
      Settings.ACTION_SECURITY_SETTINGS,
      Settings.ACTION_DISPLAY_SETTINGS,
      Settings.ACTION_SETTINGS
    )
    val needsNewTask = context !is android.app.Activity
    for (action in candidates) {
      val intent = Intent(action).apply {
        if (needsNewTask) {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      }
      if (tryStartActivity(context, intent)) return true
    }
    return false
  }

  fun openClockApp(context: Context): Boolean {
    val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (tryStartActivity(context, alarmIntent)) return true

    val timersIntent = Intent(AlarmClock.ACTION_SHOW_TIMERS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (tryStartActivity(context, timersIntent)) return true

    val clockPackages = listOf(
      "com.google.android.deskclock",
      "com.android.deskclock",
      "com.sec.android.app.clockpackage",
      "com.oneplus.deskclock",
      "com.coloros.alarmclock"
    )
    for (pkg in clockPackages) {
      val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      if (launchIntent != null && tryStartActivity(context, launchIntent)) {
        return true
      }
    }
    return false
  }

  fun openCalendarApp(context: Context): Boolean {
    val categoryIntent = Intent.makeMainSelectorActivity(
      Intent.ACTION_MAIN,
      Intent.CATEGORY_APP_CALENDAR
    ).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (tryStartActivity(context, categoryIntent)) return true

    val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
      data = builder.build()
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return tryStartActivity(context, viewIntent)
  }

  private fun tryStartActivity(context: Context, intent: Intent): Boolean {
    return try {
      context.startActivity(intent)
      true
    } catch (_: ActivityNotFoundException) {
      false
    } catch (_: SecurityException) {
      false
    }
  }
}
