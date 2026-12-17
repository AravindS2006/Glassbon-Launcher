package com.example

import android.app.Notification
import android.app.PendingIntent
import android.app.Person
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import android.service.notification.StatusBarNotification
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.apps.AppRepository
import com.example.platform.ActiveCallInfo
import com.example.platform.CallCompatibilityHelper
import com.example.platform.CallNotificationParser
import com.example.platform.CallStateRegistry
import com.example.platform.GlissCallListenerService
import com.example.platform.LiveCallStatus
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class CallCompatibilityAndLiveBannerRobolectricTest {

  private val composeTestRule = createAndroidComposeRule<MainActivity>()

  private val resetRule = object : ExternalResource() {
    override fun before() {
      CallStateRegistry.clear()
      runBlocking {
        com.example.data.preferences.PreferencesRepository(
          ApplicationProvider.getApplicationContext()
        ).resetAllForTest()
      }
    }

    override fun after() {
      CallStateRegistry.clear()
    }
  }

  @get:Rule
  val ruleChain: RuleChain = RuleChain.outerRule(resetRule).around(composeTestRule)

  @After
  fun tearDown() {
    CallStateRegistry.clear()
  }

  @Test
  fun `manifest isolates MainActivity taskAffinity and exports call listener service`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val pkgInfo = context.packageManager.getPackageInfo(
      context.packageName,
      PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES
    )
    val mainInfo = pkgInfo.activities?.first { it.name == MainActivity::class.java.name }!!
    assertTrue(
      "MainActivity taskAffinity should be empty or isolated from default package affinity",
      mainInfo.taskAffinity.isNullOrEmpty()
    )
    assertTrue(
      "MainActivity should set FLAG_RESUME_WHILE_PAUSING so incoming call UI resumes immediately",
      (mainInfo.flags and ActivityInfo.FLAG_RESUME_WHILE_PAUSING) != 0
    )

    val callService = pkgInfo.services?.firstOrNull {
      it.name == GlissCallListenerService::class.java.name
    }
    assertNotNull("GlissCallListenerService must be declared in AndroidManifest.xml", callService)
    assertTrue(callService!!.exported)
    assertEquals(
      android.Manifest.permission.BIND_NOTIFICATION_LISTENER_SERVICE,
      callService.permission
    )
  }

  @Test
  fun `parser handles CallStyle and WhatsApp call actions while rejecting non-call and missed-call alerts`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val pm = context.packageManager

    val answerPi = PendingIntent.getActivity(
      context, 1, Intent("com.test.ANSWER"), PendingIntent.FLAG_IMMUTABLE
    )
    val declinePi = PendingIntent.getActivity(
      context, 2, Intent("com.test.DECLINE"), PendingIntent.FLAG_IMMUTABLE
    )
    val openPi = PendingIntent.getActivity(
      context, 3, Intent("com.test.OPEN"), PendingIntent.FLAG_IMMUTABLE
    )

    // 1. Phone CallStyle notification (API 31+ style extras)
    val phoneNotification = Notification().apply {
      category = Notification.CATEGORY_CALL
      flags = Notification.FLAG_ONGOING_EVENT
      contentIntent = openPi
      extras = Bundle().apply {
        putInt("android.callType", 1)
        putParcelable("android.callPerson", Person.Builder().setName("Alex Rivera").build())
        putParcelable("android.answerIntent", answerPi)
        putParcelable("android.declineIntent", declinePi)
      }
    }
    val phoneSbn = StatusBarNotification(
      "com.google.android.dialer",
      "com.google.android.dialer",
      101,
      null,
      1000,
      0,
      0,
      phoneNotification,
      UserHandle.getUserHandleForUid(0),
      1_000L
    )
    val parsedPhone = CallNotificationParser.parse(phoneSbn, context.packageName, pm)
    assertNotNull(parsedPhone)
    assertEquals("Phone", parsedPhone?.appLabel)
    assertEquals("Alex Rivera", parsedPhone?.callerName)
    assertEquals(LiveCallStatus.INCOMING, parsedPhone?.status)
    assertNotNull(parsedPhone?.answerIntent)
    assertNotNull(parsedPhone?.declineIntent)

    // 2. WhatsApp incoming call notification with Action buttons
    val waNotification = Notification().apply {
      category = Notification.CATEGORY_CALL
      flags = Notification.FLAG_ONGOING_EVENT
      contentIntent = openPi
      extras = Bundle().apply {
        putCharSequence(Notification.EXTRA_TITLE, "Sam Patel")
      }
      @Suppress("DEPRECATION")
      actions = arrayOf(
        Notification.Action.Builder(0, "Answer", answerPi).build(),
        Notification.Action.Builder(0, "Decline", declinePi).build()
      )
    }
    val waSbn = StatusBarNotification(
      "com.whatsapp",
      "com.whatsapp",
      202,
      null,
      1001,
      0,
      0,
      waNotification,
      UserHandle.getUserHandleForUid(0),
      2_000L
    )
    val parsedWa = CallNotificationParser.parse(waSbn, context.packageName, pm)
    assertNotNull(parsedWa)
    assertEquals("WhatsApp", parsedWa?.appLabel)
    assertEquals("Sam Patel", parsedWa?.callerName)
    assertEquals(LiveCallStatus.INCOMING, parsedWa?.status)

    // 3. Regular chat/OTP message must be completely ignored
    val otpNotification = Notification().apply {
      category = Notification.CATEGORY_MESSAGE
      extras = Bundle().apply {
        putCharSequence(Notification.EXTRA_TITLE, "Bank Alert")
        putCharSequence(Notification.EXTRA_TEXT, "OTP 928144")
      }
    }
    val otpSbn = StatusBarNotification(
      "com.whatsapp",
      "com.whatsapp",
      303,
      null,
      1001,
      0,
      0,
      otpNotification,
      UserHandle.getUserHandleForUid(0),
      3_000L
    )
    assertNull("Non-call notifications must never be parsed", CallNotificationParser.parse(otpSbn, context.packageName, pm))

    // 4. Static Missed Call notification (not ongoing, no answer intent) must be ignored
    val missedNotification = Notification().apply {
      category = Notification.CATEGORY_CALL
      flags = Notification.FLAG_AUTO_CANCEL
      extras = Bundle().apply {
        putCharSequence(Notification.EXTRA_TITLE, "Missed call from Mom")
      }
    }
    val missedSbn = StatusBarNotification(
      "com.google.android.dialer",
      "com.google.android.dialer",
      404,
      null,
      1000,
      0,
      0,
      missedNotification,
      UserHandle.getUserHandleForUid(0),
      4_000L
    )
    assertNull("Static missed-call alerts must not show as active calls", CallNotificationParser.parse(missedSbn, context.packageName, pm))
  }

  @Test
  fun `oem call guide detects vivo iqoo and app repository resumes calling apps without task reset`() {
    val vivoGuide = CallCompatibilityHelper.oemCallGuideFor(manufacturer = "vivo", brand = "iQOO")
    assertTrue(vivoGuide.deviceFamily.contains("Vivo / iQOO"))
    assertTrue(vivoGuide.checklist.any { it.contains("WhatsApp") })

    val context = composeTestRule.activity
    val shadowPm = shadowOf(context.packageManager)
    val pkgInfo = PackageInfo().apply {
      packageName = "com.whatsapp"
      applicationInfo = android.content.pm.ApplicationInfo().apply {
        packageName = "com.whatsapp"
        nonLocalizedLabel = "WhatsApp"
      }
    }
    @Suppress("DEPRECATION")
    shadowPm.installPackage(pkgInfo)
    val waLaunchIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_LAUNCHER)
      `package` = "com.whatsapp"
    }
    val ri = ResolveInfo().apply {
      activityInfo = ActivityInfo().apply {
        packageName = "com.whatsapp"
        name = "com.whatsapp.Main"
        exported = true
        applicationInfo = pkgInfo.applicationInfo
      }
    }
    @Suppress("DEPRECATION")
    shadowPm.addResolveInfoForIntent(waLaunchIntent, ri)

    val discovered = CallCompatibilityHelper.discoverCallingApps(context)
    assertTrue(discovered.any { it.packageName == "com.whatsapp" })

    val repo = AppRepository(context)
    val launched = repo.launchPackageResumingExistingTask("com.whatsapp", context)
    assertTrue(launched)
    val started = shadowOf(context).nextStartedActivity
      ?: shadowOf(context.application).nextStartedActivity
    assertNotNull(started)
    assertEquals(
      "Resuming active call package must not include FLAG_ACTIVITY_RESET_TASK_IF_NEEDED",
      0,
      started!!.flags and Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
    )
  }

  @Test
  fun `live call banner displays ringing call on Home and settings opens compatibility and disclosure dialogs`() {
    val context = composeTestRule.activity
    val answerPi = PendingIntent.getActivity(
      context, 11, Intent("com.test.WA_ANSWER"), PendingIntent.FLAG_IMMUTABLE
    )
    val declinePi = PendingIntent.getActivity(
      context, 12, Intent("com.test.WA_DECLINE"), PendingIntent.FLAG_IMMUTABLE
    )
    val openPi = PendingIntent.getActivity(
      context, 13, Intent("com.test.WA_OPEN"), PendingIntent.FLAG_IMMUTABLE
    )

    CallStateRegistry.upsert(
      ActiveCallInfo(
        key = "wa_call_1",
        packageName = "com.whatsapp",
        appLabel = "WhatsApp",
        callerName = "Priya Sharma",
        status = LiveCallStatus.INCOMING,
        postedAtMs = 10_000L,
        contentIntent = openPi,
        answerIntent = answerPi,
        declineIntent = declinePi
      )
    )

    composeTestRule.waitUntil(timeoutMillis = 10_000L) {
      Thread.sleep(20)
      shadowOf(android.os.Looper.getMainLooper()).idle()
      composeTestRule.onAllNodesWithTag("live_call_banner").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("live_call_banner").assertIsDisplayed()
    composeTestRule.onNodeWithText("Priya Sharma", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("live_call_answer_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("live_call_decline_button").assertIsDisplayed()

    // Decline clears the active call cleanly
    composeTestRule.onNodeWithTag("live_call_decline_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000L) {
      Thread.sleep(20)
      shadowOf(android.os.Looper.getMainLooper()).idle()
      composeTestRule.onAllNodesWithTag("live_call_banner").fetchSemanticsNodes().isEmpty()
    }

    // Open Preferences -> System Integration -> Calls & Pop-ups -> Enable Live Call Banner -> Disclosure
    composeTestRule.onNodeWithTag("home_quick_actions_button").performTouchInput { longClick() }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("qa_preferences").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_call_compat_row").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("call_compatibility_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("enable_live_call_banner_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("call_banner_disclosure_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("call_disclosure_allow_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("call_disclosure_decline_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("call_banner_disclosure_dialog").assertDoesNotExist()

    // Notification listener intent targets NotificationListenerSettings
    val listenerIntent = GlissCallListenerService.createNotificationListenerSettingsIntent(context)
    assertEquals(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS, listenerIntent.action)
  }
}
