package com.meta.wearable.dat.externalsampleapps.cameraaccess.tools

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.Speaker
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Reads notifications aloud through the glasses / phone speaker (idea from Visor), only for apps you
 * allow in Settings → Read notifications. Apps appear in that list once they've sent a notification.
 */
object NotificationPrefs {
    private val gson = Gson()

    data class SeenApp(val packageName: String, val label: String)

    private val _seen = MutableStateFlow<List<SeenApp>>(emptyList())
    val seen: StateFlow<List<SeenApp>> = _seen.asStateFlow()

    private val _allowed = MutableStateFlow<Set<String>>(emptySet())
    val allowed: StateFlow<Set<String>> = _allowed.asStateFlow()

    private lateinit var appContext: Context
    private val prefs get() = appContext.getSharedPreferences("openvision_settings", Context.MODE_PRIVATE)

    fun init(context: Context) {
        appContext = context.applicationContext
        _allowed.value = prefs.getStringSet("notifyAllowed", emptySet())!!.toSet()
        _seen.value = runCatching {
            gson.fromJson<List<SeenApp>>(prefs.getString("notifySeen", "[]"), object : TypeToken<List<SeenApp>>() {}.type)
        }.getOrNull() ?: emptyList()
    }

    fun setAllowed(pkg: String, allow: Boolean) {
        _allowed.value = if (allow) _allowed.value + pkg else _allowed.value - pkg
        prefs.edit().putStringSet("notifyAllowed", _allowed.value).apply()
    }

    fun noteSeen(pkg: String, label: String) {
        if (_seen.value.any { it.packageName == pkg }) return
        _seen.value = (_seen.value + SeenApp(pkg, label)).sortedBy { it.label.lowercase() }
        prefs.edit().putString("notifySeen", gson.toJson(_seen.value)).apply()
    }

    fun hasAccess(context: Context): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
        val me = ComponentName(context, NotificationReaderService::class.java).flattenToString()
        return flat.split(':').any { it == me }
    }

    fun openAccessSettings(context: Context) {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

class NotificationReaderService : NotificationListenerService() {
    private var lastSpoken = ""
    private var lastAt = 0L

    companion object {
        /** The connected listener, for reading call notifications (call_control). */
        @Volatile var instance: NotificationReaderService? = null
    }

    override fun onListenerConnected() { super.onListenerConnected(); instance = this }
    override fun onListenerDisconnected() { instance = null; super.onListenerDisconnected() }

    override fun onCreate() {
        super.onCreate()
        NotificationPrefs.init(this)
        Speaker.init(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName
        if (pkg == packageName) return
        val n = sbn.notification
        if (sbn.isOngoing || (n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        val label = runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
        NotificationPrefs.noteSeen(pkg, label)

        if (!SettingsManager.readNotifications || pkg !in NotificationPrefs.allowed.value) return
        // By default only while OpenVision's camera screen is open (CameraFrame has a provider then).
        if (SettingsManager.readNotificationsOnlyWhenOpen && CameraFrame.provider == null) return

        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return
        val spoken = buildString {
            append(label)
            if (title.isNotEmpty()) append(", ").append(title)
            if (text.isNotEmpty()) append(": ").append(text.take(200))
        }
        val now = System.currentTimeMillis()
        if (spoken == lastSpoken && now - lastAt < 10_000) return // apps often re-post the same notification
        lastSpoken = spoken; lastAt = now
        Log.d("NotificationReader", "Reading notification from $pkg")
        Speaker.say(spoken)
    }
}
