/*
 * Copyright (c) Meta Platforms, Inc. and affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.meta.wearable.dat.externalsampleapps.cameraaccess

import android.Manifest.permission.BLUETOOTH
import android.Manifest.permission.BLUETOOTH_CONNECT
import android.Manifest.permission.CAMERA
import android.Manifest.permission.INTERNET
import android.Manifest.permission.RECORD_AUDIO
import android.os.Bundle
import android.view.WindowManager
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.security.AppLock
import com.meta.wearable.dat.externalsampleapps.cameraaccess.security.Biometrics
import com.meta.wearable.dat.externalsampleapps.cameraaccess.security.LockState
import com.meta.wearable.dat.externalsampleapps.cameraaccess.ui.LockScreen
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.activity.viewModels
import com.meta.wearable.dat.core.Wearables
import com.meta.wearable.dat.core.types.Permission
import com.meta.wearable.dat.core.types.PermissionStatus
import com.meta.wearable.dat.externalsampleapps.cameraaccess.history.ConversationStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools
import za.openvision.satranslate.TranslationPacks
import com.meta.wearable.dat.externalsampleapps.cameraaccess.memory.Memory
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.ui.CameraAccessScaffold
import com.meta.wearable.dat.externalsampleapps.cameraaccess.wearables.WearablesViewModel
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// FragmentActivity (a ComponentActivity) because the app lock's BiometricPrompt needs one.
class MainActivity : FragmentActivity() {
  companion object {
    val PERMISSIONS: Array<String> = arrayOf(
        BLUETOOTH, BLUETOOTH_CONNECT, INTERNET, RECORD_AUDIO, CAMERA,
    )

    /** Optional: used by the voice tools (timers/reminders, calendar, location-tagged notes). */
    val TOOL_PERMISSIONS: Array<String> = buildList {
      if (android.os.Build.VERSION.SDK_INT >= 33) add(android.Manifest.permission.POST_NOTIFICATIONS)
      add(android.Manifest.permission.READ_CALENDAR)
      add(android.Manifest.permission.WRITE_CALENDAR)
      add(android.Manifest.permission.ACCESS_COARSE_LOCATION)
    }.toTypedArray()
  }

  val viewModel: WearablesViewModel by viewModels()

  private var permissionContinuation: CancellableContinuation<PermissionStatus>? = null
  private val permissionMutex = Mutex()
  private val permissionsResultLauncher =
      registerForActivityResult(Wearables.RequestPermissionContract()) { result ->
        val permissionStatus = result.getOrDefault(PermissionStatus.Denied)
        permissionContinuation?.resume(permissionStatus)
        permissionContinuation = null
      }

  suspend fun requestWearablesPermission(permission: Permission): PermissionStatus {
    return permissionMutex.withLock {
      suspendCancellableCoroutine { continuation ->
        permissionContinuation = continuation
        continuation.invokeOnCancellation { permissionContinuation = null }
        permissionsResultLauncher.launch(permission)
      }
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Startup timing: logcat tag "Startup" shows how long each store takes to load, so slow ones can be
    // moved off the launch path once measured. Debug builds only.
    val startupBegan = android.os.SystemClock.elapsedRealtime()
    fun timed(name: String, step: () -> Unit) {
      val t = android.os.SystemClock.elapsedRealtime()
      step()
      if (BuildConfig.DEBUG) android.util.Log.d("Startup", "$name ${android.os.SystemClock.elapsedRealtime() - t} ms")
    }

    // Initialize settings with app context
    timed("Settings") { SettingsManager.init(this) }
    timed("Conversations") { ConversationStore.init(this) }
    com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.NaturalVoice.init(this)
    timed("Tools and activity log") { NativeTools.init(this) }
    // Face recognition was removed (30 Nov 2026): delete faces saved before, as they're biometric data.
    java.io.File(filesDir, "known_faces.json").delete()
    TranslationPacks.init(this)
    com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.OfflineBrain.init(this)
    timed("Location nudges") { com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.LocationNudges.init(this) }
    timed("Alerts") { com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.AlertStore.init(this) }
    if (intent?.getBooleanExtra(com.meta.wearable.dat.externalsampleapps.cameraaccess.security.BackupRestore.EXTRA_RESTORED, false) == true) {
      // Just restored from a backup: alarms live outside the app's files, so arm the saved ones again.
      runCatching { com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.Alerts.rearm(this) }
      android.widget.Toast.makeText(this, "Your backup was restored", android.widget.Toast.LENGTH_LONG).show()
      intent.removeExtra(com.meta.wearable.dat.externalsampleapps.cameraaccess.security.BackupRestore.EXTRA_RESTORED)
    }
    timed("Meals") { com.meta.wearable.dat.externalsampleapps.cameraaccess.food.MealStore.init(this) }
    timed("Photos") { com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.PhotoGallery.init(this) }
    com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.HeatGuard.init(this)
    com.meta.wearable.dat.externalsampleapps.cameraaccess.util.NetworkState.init(this)
    // Re-arm the morning weather check (alarms are lost on reboot); does nothing until a briefing saved an area.
    runCatching { com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.WeatherAlerts.schedule(this) }
    timed("Documents") { com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Documents.init(this) }
    // Online fallback for the offline translator: whichever AI key is set (Gemini, OpenAI, Claude).
    za.openvision.satranslate.Translator.online = object : za.openvision.satranslate.OnlineTranslator {
      override val isAvailable get() = com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.OnlineText.isAvailable
      override suspend fun complete(system: String, text: String) =
        com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.OnlineText.complete(system, text)
    }
    timed("Memory") { Memory.init(this) }
    com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NotificationPrefs.init(this)
    if (BuildConfig.DEBUG) android.util.Log.d("Startup", "All stores ${android.os.SystemClock.elapsedRealtime() - startupBegan} ms")

    // Keep screen on while streaming
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

    // First, ensure the app has necessary Android permissions
    checkPermissions {
      // Initialize the DAT SDK once the permissions are granted
      Wearables.initialize(this)

      // Start observing Wearables state after SDK is initialized
      viewModel.startMonitoring()
    }
    // Then, once, ask for the optional phone-tool permissions (notifications, calendar, location).
    // Declining them doesn't block the app; Settings has an "Allow phone tools" button.
    val prefs = getSharedPreferences("openvision_settings", MODE_PRIVATE)
    if (!prefs.getBoolean("askedToolPermissions", false)) {
      prefs.edit().putBoolean("askedToolPermissions", true).apply()
      pendingToolPermissionRequest = true
    }

    // Decide about the app lock before acting on the launch intent, so a locked app doesn't start the assistant.
    AppLock.onForeground(lockEnabled())
    LaunchRequest.publishShortcut(this)
    handleLaunchIntent(intent)

    setContent {
      com.meta.wearable.dat.externalsampleapps.cameraaccess.ui.UbuntuVisionTheme {
        val lock by AppLock.state.collectAsStateWithLifecycle()
        Box(Modifier.fillMaxSize()) {
          CameraAccessScaffold(
              viewModel = viewModel,
              onRequestWearablesPermission = ::requestWearablesPermission,
          )
          if (lock != LockState.UNLOCKED) LockScreen()
        }
      }
    }
  }

  /** On in settings, and the phone still has a fingerprint, face or screen lock (otherwise it could never open). */
  private fun lockEnabled() = SettingsManager.appLock && Biometrics.isAvailable(this)

  override fun onStart() {
    super.onStart()
    AppLock.onForeground(lockEnabled())
    com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.onForeground()
    // Morning weather warnings: keep the rounded location fresh (Android gives none in the background).
    runCatching { com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.WeatherAlerts.rememberLastKnown(this) }
    // Hearing with no signal: check the on-device recogniser's English, and on Wi-Fi have Android fetch it (1 Dec).
    runCatching { com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.OfflineSpeech.prepare(this) }
  }

  override fun onStop() {
    super.onStop()
    AppLock.onBackground()
    com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateScreens.onBackground()
    // Gemma holds about 2 GB: let it go in the background unless a talk session is still running.
    com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.OfflineBrain.onAppBackground()
  }

  /**
   * In the background and Android is short of memory: free the big on-phone models that aren't busy (the translator
   * unless the Interpreter is open, the natural voice unless it's talking, Gemma unless a talk session uses it).
   * Each loads again on its next use. Keeps Android from closing the whole app (and a running session) instead.
   */
  override fun onTrimMemory(level: Int) {
    super.onTrimMemory(level)
    if (level < android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) return
    val interpreter = com.meta.wearable.dat.externalsampleapps.cameraaccess.interpreter.Interpreter.state.value
    if (!interpreter.open && !interpreter.running) {
      kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch { za.openvision.satranslate.Translator.unloadAll() }
    }
    com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.NaturalVoice.releaseIfIdle()
    com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.OfflineBrain.onAppBackground()
  }

  override fun onNewIntent(intent: android.content.Intent) {
    super.onNewIntent(intent)
    handleLaunchIntent(intent)
  }

  /** Quick Settings tile / launcher shortcut: open the camera view (phone camera unless already streaming) and start the assistant. */
  private fun handleLaunchIntent(intent: android.content.Intent?) {
    if (intent?.action != LaunchRequest.ACTION_START_ASSISTANT) return
    // Only Ubuntu Vision's own tile and shortcut carry the token; from anywhere else this just opens the app.
    if (!LaunchRequest.isTrusted(this, intent)) return
    // While locked, wait: the assistant starts once the owner has unlocked.
    AppLock.afterUnlock {
      LaunchRequest.request()
      if (viewModel.uiState.value.isSettingsVisible) viewModel.hideSettings()
      if (!viewModel.uiState.value.isStreaming) viewModel.navigateToPhoneMode()
    }
  }

  private var pendingToolPermissionRequest = false
  private val toolPermissionsLauncher = registerForActivityResult(RequestMultiplePermissions()) { }

  fun checkPermissions(onPermissionsGranted: () -> Unit) {
    registerForActivityResult(RequestMultiplePermissions()) { permissionsResult ->
          // Chain the optional tool permissions after the core ones (one dialog at a time).
          if (pendingToolPermissionRequest) {
            pendingToolPermissionRequest = false
            toolPermissionsLauncher.launch(TOOL_PERMISSIONS)
          }
          val granted = permissionsResult.entries.all { it.value }
          if (granted) {
            onPermissionsGranted()
          } else {
            viewModel.setRecentError(
                "Allow All Permissions (Bluetooth, Bluetooth Connect, Internet, Microphone, Camera)"
            )
          }
        }
        .launch(PERMISSIONS)
  }
}
