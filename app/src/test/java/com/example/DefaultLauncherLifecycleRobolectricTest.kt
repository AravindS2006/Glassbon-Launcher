package com.example

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import androidx.test.core.app.ApplicationProvider
import com.example.platform.DefaultLauncherHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DefaultLauncherLifecycleRobolectricTest {

  private fun setResolvedDefaultHome(context: Context, pkg: String, cls: String = "$pkg.HomeActivity") {
    val shadowPm = shadowOf(context.packageManager)
    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_HOME)
    }
    val appInfo = ApplicationInfo().apply {
      packageName = pkg
    }
    val activityInfo = ActivityInfo().apply {
      packageName = pkg
      name = cls
      applicationInfo = appInfo
      exported = true
    }
    val resolveInfo = ResolveInfo().apply {
      this.activityInfo = activityInfo
      isDefault = true
    }
    shadowPm.setResolveInfosForIntent(homeIntent, listOf(resolveInfo))
  }

  @Test
  fun `manifest excludes MainActivity from Recents and handles config changes`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val pkgInfo = context.packageManager.getPackageInfo(
      context.packageName,
      PackageManager.GET_ACTIVITIES
    )
    val mainInfo = pkgInfo.activities?.first { it.name == MainActivity::class.java.name }!!
    assertTrue(
      "MainActivity must declare android:excludeFromRecents=true so it never ghosts in Recents or after reboot",
      (mainInfo.flags and ActivityInfo.FLAG_EXCLUDE_FROM_RECENTS) != 0
    )
    assertTrue(
      "MainActivity must handle orientation & screenSize config changes without tear-down flicker",
      (mainInfo.configChanges and ActivityInfo.CONFIG_ORIENTATION) != 0 &&
        (mainInfo.configChanges and ActivityInfo.CONFIG_SCREEN_SIZE) != 0 &&
        (mainInfo.configChanges and ActivityInfo.CONFIG_UI_MODE) != 0
    )
  }

  @Test
  fun `switch home settings intents always launch in a separate task`() {
    val switchIntent = DefaultLauncherHelper.createSwitchDefaultHomeIntent()
    assertTrue((switchIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
    DefaultLauncherHelper.createDefaultAppsFallbackIntents().forEach { intent ->
      assertTrue((intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
    }
  }

  @Test
  fun `stale CATEGORY_HOME intent finishes immediately when another default launcher is active`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    setResolvedDefaultHome(context, "com.oem.systemlauncher")

    assertFalse(DefaultLauncherHelper.isDefaultLauncher(context))
    assertTrue(DefaultLauncherHelper.hasOtherDefaultLauncher(context))

    val staleHomeIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_HOME)
    }
    val controller = Robolectric.buildActivity(MainActivity::class.java, staleHomeIntent).create()
    assertTrue(
      "Stale CATEGORY_HOME launch must immediately evict Gliss when another launcher is default",
      controller.get().isFinishing
    )
  }

  @Test
  fun `direct app icon launch stays open even when another default launcher is active`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    setResolvedDefaultHome(context, "com.oem.systemlauncher")

    val appLaunchIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_LAUNCHER)
    }
    val controller = Robolectric.buildActivity(MainActivity::class.java, appLaunchIntent)
      .create()
      .start()
      .resume()
    assertFalse(
      "Opening Gliss from the app drawer must remain open so user can configure or set it as default",
      controller.get().isFinishing
    )
    controller.pause().stop().destroy()
  }

  @Test
  fun `losing default Home role finishes stale Gliss task on resume`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val roleManager = context.getSystemService(RoleManager::class.java)
    @Suppress("DEPRECATION")
    shadowOf(roleManager).addHeldRole(RoleManager.ROLE_HOME)
    setResolvedDefaultHome(context, context.packageName, MainActivity::class.java.name)
    assertTrue(DefaultLauncherHelper.isDefaultLauncher(context))

    val controller = Robolectric.buildActivity(MainActivity::class.java)
      .create()
      .start()
      .resume()
    assertFalse(controller.get().isFinishing)

    // Simulate user switching default Home screen to OEM launcher in Android Settings
    controller.pause()
    @Suppress("DEPRECATION")
    shadowOf(roleManager).removeHeldRole(RoleManager.ROLE_HOME)
    setResolvedDefaultHome(context, "com.oem.systemlauncher")
    assertEquals("com.oem.systemlauncher", DefaultLauncherHelper.resolveDefaultHomePackage(context))

    controller.resume()
    assertTrue(
      "Gliss must finish its old Home task when it loses default Home role so it never ghosts over the new Home",
      controller.get().isFinishing
    )
  }

  @Test
  fun `holding ROLE_HOME stays active even when PackageManager transiently resolves OEM launcher`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val roleManager = context.getSystemService(RoleManager::class.java)
    @Suppress("DEPRECATION")
    shadowOf(roleManager).addHeldRole(RoleManager.ROLE_HOME)
    // Simulate OEM PackageManager transiently reporting stock launcher while ROLE_HOME is held by Gliss
    setResolvedDefaultHome(context, "com.oem.systemlauncher")

    assertTrue(
      "RoleManager.isRoleHeld(ROLE_HOME) must be authoritative on Android 10+",
      DefaultLauncherHelper.isDefaultLauncher(context)
    )

    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_HOME)
    }
    val controller = Robolectric.buildActivity(MainActivity::class.java, homeIntent)
      .create()
      .start()
      .resume()
    assertFalse(
      "Gliss must NOT self-finish and bounce to OEM Home while holding ROLE_HOME",
      controller.get().isFinishing
    )
    controller.pause().stop().destroy()
  }

  @Test
  fun `transient RoleManager glitch without another confirmed default launcher never finishes Gliss`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val roleManager = context.getSystemService(RoleManager::class.java)
    @Suppress("DEPRECATION")
    shadowOf(roleManager).addHeldRole(RoleManager.ROLE_HOME)
    setResolvedDefaultHome(context, context.packageName, MainActivity::class.java.name)

    val controller = Robolectric.buildActivity(MainActivity::class.java)
      .create()
      .start()
      .resume()
    assertFalse(controller.get().isFinishing)

    // Simulate transient RoleManager drop with NO confirmed alternative default launcher
    controller.pause()
    @Suppress("DEPRECATION")
    shadowOf(roleManager).removeHeldRole(RoleManager.ROLE_HOME)
    val shadowPm = shadowOf(context.packageManager)
    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_HOME)
    }
    shadowPm.setResolveInfosForIntent(homeIntent, emptyList())
    assertFalse(DefaultLauncherHelper.hasOtherDefaultLauncher(context))

    controller.resume()
    assertFalse(
      "Gliss must never self-finish unless another launcher is explicitly confirmed as default Home",
      controller.get().isFinishing
    )
    controller.pause().stop().destroy()
  }
}
