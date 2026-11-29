package com.meta.wearable.dat.externalsampleapps.cameraaccess.security

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Process
import android.util.Log
import android.view.Gravity
import android.widget.TextView
import com.meta.wearable.dat.externalsampleapps.cameraaccess.MainActivity
import com.meta.wearable.dat.externalsampleapps.cameraaccess.sa.Trip
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.AlertStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.LocationNudges
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NotificationReaderService
import java.io.File

/**
 * "Delete all my data" (Settings → Safety & privacy), the Android side. [DataWipe] does the files.
 *
 * Order matters:
 *  1. In the app's own process, [start] cancels what lives outside the app's folders and would otherwise still fire:
 *     timers and reminders (AlarmManager), location reminders (proximity alerts), trip check-ins (silently: no text
 *     is sent), and every notification Ubuntu Vision is showing.
 *  2. It then hands over to [WipeActivity], which runs in a separate `:wipe` process, and the app's process ends.
 *     The wipe process makes sure the old process is gone (so no store writes its copy back from memory), deletes
 *     the files and the Keystore key that sealed the API keys, and opens the app again: with nothing saved, it's the
 *     first run (Welcome screen, no keys, app lock off).
 *
 * Not touched, and the confirmation says so: events Ubuntu Vision added to the phone's own calendar (they're the
 * owner's calendar now), texts already sent, and anything AI providers keep on their side.
 */
object DeleteMyData {
    private const val TAG = "DeleteMyData"
    internal const val EXTRA_PID = "pid"
    internal const val EXTRA_KEEP_PACKS = "keepPacks"

    fun packBytes(context: Context): Long = DataWipe.packBytes(context.dataDir, context.getExternalFilesDir(null))

    fun start(activity: Activity, keepPacks: Boolean) {
        val c = activity.applicationContext
        quiet(c)
        activity.startActivity(
            Intent(c, WipeActivity::class.java)
                .putExtra(EXTRA_PID, Process.myPid())
                .putExtra(EXTRA_KEEP_PACKS, keepPacks)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        )
        activity.finishAffinity()
        Runtime.getRuntime().exit(0)
    }

    /**
     * Step 1 above, also used before restoring a backup: cancels what lives outside the app's folders and unbinds the
     * notification reader, so nothing fires or brings the app's process back while its files change.
     */
    internal fun quiet(c: Context) {
        runCatching { AlertStore.items.value.forEach { AlertStore.cancel(c, it.id) } }.onFailure { Log.w(TAG, "alarms: ${it.javaClass.simpleName}") }
        runCatching { LocationNudges.items.value.forEach { LocationNudges.remove(c, it.id) } }.onFailure { Log.w(TAG, "nudges: ${it.javaClass.simpleName}") }
        runCatching { com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.WeatherAlerts.forget(c) }.onFailure { Log.w(TAG, "weather: ${it.javaClass.simpleName}") }
        runCatching { Trip.stopSilently(c) }.onFailure { Log.w(TAG, "trip: ${it.javaClass.simpleName}") }
        runCatching { c.getSystemService(NotificationManager::class.java).cancelAll() }
        // The notification reader is bound by Android and would bring the app's process back mid-wipe (it notes which
        // apps post notifications). Unbind it now; the wipe process asks Android to bind it again afterwards.
        runCatching { NotificationReaderService.instance?.requestUnbind() }
    }

    /** Runs in the `:wipe` process with the app's process gone. */
    internal fun wipeNow(context: Context, keepPacks: Boolean): DataWipe.Result {
        val ext = listOfNotNull(context.getExternalFilesDir(null), context.externalCacheDir)
        var result = DataWipe.wipe(context.dataDir, ext, keepPacks, context.getExternalFilesDir(null))
        // Anything that crept back (a component Android restarted while we worked) goes in a second pass.
        if (DataWipe.leftovers(context.dataDir).isNotEmpty()) {
            Thread.sleep(300)
            val again = DataWipe.wipe(context.dataDir, ext, keepPacks, context.getExternalFilesDir(null))
            result = DataWipe.Result(result.deleted + again.deleted, again.failed)
        }
        val keyGone = KeystoreKey.delete()
        // File names only, never contents.
        Log.i(TAG, "wiped ${result.deleted} items, ${result.failed.size} failed, key deleted: $keyGone")
        result.failed.take(5).forEach { Log.w(TAG, "couldn't delete ${File(it).name}") }
        return result
    }
}

/**
 * The few seconds between the app closing and opening again, in its own `:wipe` process (see [DeleteMyData]).
 * A plain View, not Compose: nothing here may read the app's settings, which are being deleted.
 */
class WipeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(
            TextView(this).apply {
                text = "Deleting your data…"
                textSize = 20f
                gravity = Gravity.CENTER
            },
        )
        val pid = intent.getIntExtra(DeleteMyData.EXTRA_PID, -1)
        val keepPacks = intent.getBooleanExtra(DeleteMyData.EXTRA_KEEP_PACKS, true)
        Thread {
            if (pid > 0 && pid != Process.myPid()) {
                Process.killProcess(pid)
                // Wait (up to 5 s) until it has really gone, so nothing it held in memory is written back.
                val proc = File("/proc/$pid")
                var waited = 0
                while (proc.exists() && waited < 5_000) { Thread.sleep(50); waited += 50 }
            }
            DeleteMyData.wipeNow(applicationContext, keepPacks)
            // Notification access is the phone's setting and stays as it was; reconnect the reader (it reads
            // nothing until it's switched on again in Ubuntu Vision, since that choice was deleted too).
            runCatching {
                android.service.notification.NotificationListenerService.requestRebind(
                    android.content.ComponentName(applicationContext, NotificationReaderService::class.java),
                )
            }
            runOnUiThread {
                startActivity(
                    Intent(applicationContext, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
                )
                finish()
                Runtime.getRuntime().exit(0)
            }
        }.start()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Not while wiping: half a wipe is worse than either.
    }
}
