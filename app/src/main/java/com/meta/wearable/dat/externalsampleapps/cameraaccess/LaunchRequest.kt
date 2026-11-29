package com.meta.wearable.dat.externalsampleapps.cameraaccess

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * "Start the assistant now" from outside the app (Quick Settings tile, launcher shortcut).
 * MainActivity sets it; the stream screen starts a session and clears it.
 *
 * Only Ubuntu Vision's own tile and shortcut may start the assistant (docs/SECURITY.md, threat 7): MainActivity has to be
 * exported (it's the launcher screen), so any app could send this action and switch on the mic and camera. Both now
 * carry a random token made once per install and known only to this app; a request without it just opens the app.
 */
object LaunchRequest {
    const val ACTION_START_ASSISTANT = "com.openvision.action.START_ASSISTANT"
    const val EXTRA_TOKEN = "com.openvision.extra.LAUNCH_TOKEN"
    private const val SHORTCUT_ID = "start_assistant"
    private const val PREFS = "launch_request"

    private val _startAssistant = MutableStateFlow(false)
    val startAssistant: StateFlow<Boolean> = _startAssistant.asStateFlow()

    fun request() { _startAssistant.value = true }
    fun consume(): Boolean = _startAssistant.value.also { _startAssistant.value = false }

    /** This install's token (made on first use). */
    fun token(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString("token", null) ?: UUID.randomUUID().toString().also { prefs.edit().putString("token", it).apply() }
    }

    /** The intent the tile and the shortcut use. */
    fun startIntent(context: Context): Intent =
        Intent(context, MainActivity::class.java)
            .setAction(ACTION_START_ASSISTANT)
            .putExtra(EXTRA_TOKEN, token(context))

    /** True only for a start request carrying this install's token. */
    fun isTrusted(context: Context, intent: Intent?): Boolean =
        intent?.action == ACTION_START_ASSISTANT && tokensMatch(token(context), intent.getStringExtra(EXTRA_TOKEN))

    /** Constant-time comparison, so the token can't be guessed character by character. */
    fun tokensMatch(expected: String, given: String?): Boolean =
        given != null && MessageDigest.isEqual(expected.toByteArray(), given.toByteArray())

    /** The long-press "Ask Ubuntu Vision" shortcut, carrying the token (replaces the old static one in shortcuts.xml). */
    fun publishShortcut(context: Context) {
        val sm = context.getSystemService(ShortcutManager::class.java) ?: return
        val shortcut = ShortcutInfo.Builder(context, SHORTCUT_ID)
            .setShortLabel(context.getString(R.string.shortcut_ask_short))
            .setLongLabel(context.getString(R.string.shortcut_ask_long))
            .setIcon(Icon.createWithResource(context, R.drawable.ic_tile_eye))
            .setIntent(startIntent(context))
            .build()
        runCatching { sm.dynamicShortcuts = listOf(shortcut) }
    }
}
