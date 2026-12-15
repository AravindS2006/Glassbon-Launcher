package com.example.platform

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

object DefaultLauncherHelper {

  fun isDefaultLauncher(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val held = runCatching {
        val roleManager = context.getSystemService(RoleManager::class.java)
        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
          roleManager.isRoleHeld(RoleManager.ROLE_HOME)
        } else {
          null
        }
      }.getOrNull()
      if (held != null) {
        // RoleManager is the authoritative source of truth on Android 10+; never let a transient
        // OEM PackageManager.resolveActivity() quirk falsely mark Gliss as non-default and evict Home.
        return held
      }
    }
    return resolveDefaultHomePackage(context) == context.packageName
  }

  /**
   * Returns true only when another specific launcher package (not Gliss and not Android's resolver chooser)
   * is currently configured as the system's default Home screen.
   */
  fun hasOtherDefaultLauncher(context: Context): Boolean {
    if (isDefaultLauncher(context)) return false
    val resolvedPkg = resolveDefaultHomePackage(context) ?: return false
    if (resolvedPkg == context.packageName) return false
    if (resolvedPkg == "android" || resolvedPkg == "com.android.settings") return false
    return true
  }

  fun resolveDefaultHomePackage(context: Context): String? {
    val intent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_HOME)
    }
    val resolveInfo = runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.resolveActivity(
          intent,
          PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
        )
      } else {
        @Suppress("DEPRECATION")
        context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
      }
    }.getOrNull()
    val pkg = resolveInfo?.activityInfo?.packageName
    val cls = resolveInfo?.activityInfo?.name.orEmpty()
    if (pkg.isNullOrBlank() || cls.contains("ResolverActivity", ignoreCase = true)) {
      return null
    }
    return pkg
  }

  /**
   * Returns a [RoleManager.ROLE_HOME] request intent when Gliss is NOT yet default and the system supports
   * the Home role prompt. Must be launched with startActivityForResult (without FLAG_ACTIVITY_NEW_TASK).
   */
  fun createRoleRequestIntentOrNull(context: Context): Intent? {
    if (isDefaultLauncher(context)) return null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      return runCatching {
        val roleManager = context.getSystemService(RoleManager::class.java)
        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
          roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
        } else {
          null
        }
      }.getOrNull()
    }
    return null
  }

  fun createRequestDefaultHomeIntent(context: Context): Intent {
    return createRoleRequestIntentOrNull(context) ?: createSwitchDefaultHomeIntent()
  }

  /**
   * Opens Android's Default Home Apps settings in a separate system task so switching away from Gliss
   * never stacks Settings inside Gliss's singleTask Home window.
   */
  fun createSwitchDefaultHomeIntent(): Intent {
    return Intent(Settings.ACTION_HOME_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  fun createDefaultAppsFallbackIntents(): List<Intent> {
    return listOf(
      Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
      Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
      Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
  }
}
