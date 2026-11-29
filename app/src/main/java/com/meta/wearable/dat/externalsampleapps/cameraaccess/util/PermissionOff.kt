package com.meta.wearable.dat.externalsampleapps.cameraaccess.util

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings

/**
 * Taking a permission back (Settings > Phone tools & alerts > Permissions > Turn off).
 *
 * Runtime permissions: on Android 13+ the app asks Android to revoke them with `revokeSelfPermissionsOnKill`.
 * Android only does that once Ubuntu Vision is closed (not in the foreground, no running service), so until then
 * the permission is still allowed and the row says "Turns off when closed". The pending list lives in memory on
 * purpose: when the app process ends, Android has applied it and the rows read the real state again.
 * On Android 12 apps can't revoke their own permissions, so the row opens Ubuntu Vision's page in Android Settings.
 *
 * Special access (notification access, alarms) can only be changed in Android's own settings screens.
 */
object PermissionOff {
    /** One row of the Permissions card. */
    enum class Row { TOOLS, PRECISE_LOCATION, BACKGROUND_LOCATION, NOTIFICATION_ACCESS, SMS }

    private const val FINE = "android.permission.ACCESS_FINE_LOCATION"
    private const val BACKGROUND = "android.permission.ACCESS_BACKGROUND_LOCATION"

    /**
     * The runtime permissions a row turns off. Timers & calendar leave approximate location alone (the daily
     * briefing's weather uses it); turning off precise location also takes "all the time" with it, so location
     * reminders really stop. Notification access is special access, not a runtime permission.
     */
    fun runtimeFor(row: Row, sdk: Int = Build.VERSION.SDK_INT): List<String> = when (row) {
        Row.TOOLS -> buildList {
            if (sdk >= 33) add("android.permission.POST_NOTIFICATIONS")
            add("android.permission.READ_CALENDAR")
            add("android.permission.WRITE_CALENDAR")
        }
        Row.PRECISE_LOCATION -> listOf(FINE, BACKGROUND)
        Row.BACKGROUND_LOCATION -> listOf(BACKGROUND)
        Row.NOTIFICATION_ACCESS -> emptyList()
        Row.SMS -> listOf("android.permission.SEND_SMS")
    }

    /** True when this phone lets the app revoke the row itself (Android 13+ and a runtime permission). */
    fun canRevokeInApp(row: Row, sdk: Int = Build.VERSION.SDK_INT): Boolean = sdk >= 33 && runtimeFor(row, sdk).isNotEmpty()

    private val pending = mutableSetOf<Row>()

    fun isPending(row: Row): Boolean = row in pending

    /** Asks Android to revoke [row]'s permissions when the app next closes. False if this phone can't. */
    fun requestOnClose(context: Context, row: Row): Boolean {
        if (!canRevokeInApp(row)) return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= 33) context.revokeSelfPermissionsOnKill(runtimeFor(row))
            pending += row
            true
        }.getOrDefault(false)
    }

    /** Ubuntu Vision's own page in Android Settings (Permissions is one tap from there). */
    fun openAppSettings(context: Context) = start(
        context,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
    )

    /** Android's notification access page, straight at Ubuntu Vision's entry where the phone supports that. */
    fun openNotificationAccess(context: Context, listener: Class<*>) {
        val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, ComponentName(context, listener).flattenToString())
        if (!start(context, detail)) start(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    /** "Alarms & reminders" special access for Ubuntu Vision (exact alarms for timers). */
    fun openAlarmAccess(context: Context) {
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", context.packageName, null))
        if (!start(context, intent)) openAppSettings(context)
    }

    /** Whether Ubuntu Vision may set exact alarms right now (Android 12+ "Alarms & reminders"). */
    fun exactAlarmsAllowed(context: Context): Boolean =
        context.getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms()

    /**
     * Closes Ubuntu Vision so Android can apply the pending revocations: removes the task, then ends the process
     * a moment later (after settings writes are flushed). Android revokes once the app has gone.
     */
    fun closeApp(activity: Activity?) {
        activity?.finishAndRemoveTask()
        Handler(Looper.getMainLooper()).postDelayed({ android.os.Process.killProcess(android.os.Process.myPid()) }, 800)
    }

    private fun start(context: Context, intent: Intent): Boolean =
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
}
