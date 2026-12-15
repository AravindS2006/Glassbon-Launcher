package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.platform.DefaultLauncherHelper
import com.example.ui.LauncherRoot
import com.example.ui.LauncherViewModel
import com.example.ui.theme.MistLauncherTheme

class MainActivity : ComponentActivity() {

  private val viewModel: LauncherViewModel by viewModels {
    object : androidx.lifecycle.ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        return LauncherViewModel(application) as T
      }
    }
  }

  /** Tracks whether Gliss held the default Home role in this task so losing it cleanly closes the stale Home task. */
  private var wasDefaultLauncher: Boolean = false
  private var awaitingHomeSwitchResult: Boolean = false

  private val requestHomeRoleLauncher = registerForActivityResult(
    ActivityResultContracts.StartActivityForResult()
  ) {
    syncDefaultLauncherLifecycle()
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    val isDefaultNow = DefaultLauncherHelper.isDefaultLauncher(this)
    wasDefaultLauncher = isDefaultNow

    // If Android routed a stale CATEGORY_HOME intent here during boot or after switching Home apps while
    // another launcher is already default, evict this task immediately so Gliss never ghosts over the active Home.
    if (shouldEvictStaleHomeIntent(intent, isDefaultNow)) {
      finishAndRemoveTask()
      return
    }

    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.auto(
        lightScrim = android.graphics.Color.TRANSPARENT,
        darkScrim = android.graphics.Color.TRANSPARENT
      ),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
    )
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
      window.isNavigationBarContrastEnforced = false
    }

    setContent {
      MistLauncherTheme {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        LauncherRoot(
          uiState = uiState,
          iconCache = viewModel.iconCache,
          viewModel = viewModel,
          onRequestDefaultHome = { launchDefaultHomeRequest() },
          onLightStatusBarChanged = { useDarkIcons ->
            runCatching {
              WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightStatusBars = useDarkIcons
                isAppearanceLightNavigationBars = false
              }
            }
          }
        )
      }
    }
  }

  override fun onStart() {
    super.onStart()
    viewModel.onAppStart()
  }

  override fun onResume() {
    super.onResume()
    syncDefaultLauncherLifecycle()
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus) {
      syncDefaultLauncherLifecycle()
    }
  }

  override fun onStop() {
    super.onStop()
    viewModel.onAppStop()
  }

  override fun onTrimMemory(level: Int) {
    super.onTrimMemory(level)
    viewModel.onTrimMemory(level)
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    val isDefaultNow = DefaultLauncherHelper.isDefaultLauncher(this)
    if (shouldEvictStaleHomeIntent(intent, isDefaultNow)) {
      viewModel.onHomeIntentReceived()
      wasDefaultLauncher = false
      finishAndRemoveTask()
      return
    }
    if (intent.hasCategory(Intent.CATEGORY_HOME)) {
      viewModel.onHomeIntentReceived()
    }
    syncDefaultLauncherLifecycle()
  }

  private fun shouldEvictStaleHomeIntent(intent: Intent?, isDefaultNow: Boolean): Boolean {
    if (isDefaultNow || intent == null) return false
    val isHomeIntent = intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)
    return isHomeIntent && DefaultLauncherHelper.hasOtherDefaultLauncher(this)
  }

  private fun syncDefaultLauncherLifecycle() {
    val isDefaultNow = DefaultLauncherHelper.isDefaultLauncher(this)
    viewModel.refreshSystemStatus()

    if (isDefaultNow) {
      wasDefaultLauncher = true
      awaitingHomeSwitchResult = false
      return
    }

    // Gliss previously held the default Home role and the user just switched to another Home screen:
    // collapse overlays and evict the old Home task so Gliss never lingers behind Settings, in Recents,
    // or across device restarts.
    if (wasDefaultLauncher || awaitingHomeSwitchResult) {
      val switchedToAnotherLauncher = DefaultLauncherHelper.hasOtherDefaultLauncher(this)
      if (wasDefaultLauncher || switchedToAnotherLauncher) {
        wasDefaultLauncher = false
        awaitingHomeSwitchResult = false
        viewModel.onHomeIntentReceived()
        if (!isFinishing && !isDestroyed) {
          finishAndRemoveTask()
        }
      } else {
        awaitingHomeSwitchResult = false
      }
    }
  }

  private fun launchDefaultHomeRequest() {
    // 1. If Gliss is NOT yet default Home, prefer Android's RoleManager prompt (requires startActivityForResult)
    val roleIntent = DefaultLauncherHelper.createRoleRequestIntentOrNull(this)
    if (roleIntent != null) {
      val launched = runCatching {
        requestHomeRoleLauncher.launch(roleIntent)
      }.isSuccess
      if (launched) return
    }

    // 2. When switching AWAY from Gliss (or on API < 29), open System Home Settings in its own NEW_TASK
    // so Settings is never stacked inside Gliss's singleTask Home window.
    awaitingHomeSwitchResult = DefaultLauncherHelper.isDefaultLauncher(this)
    val candidates = DefaultLauncherHelper.createDefaultAppsFallbackIntents()
    for (intent in candidates) {
      val launched = runCatching {
        startActivity(intent)
      }.isSuccess
      if (launched) return
    }
    awaitingHomeSwitchResult = false
  }
}
