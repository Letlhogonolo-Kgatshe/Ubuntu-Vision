package com.meta.wearable.dat.externalsampleapps.cameraaccess.security

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Process
import android.provider.DocumentsContract
import android.util.Log
import android.view.Gravity
import android.widget.TextView
import com.meta.wearable.dat.externalsampleapps.cameraaccess.BuildConfig
import com.meta.wearable.dat.externalsampleapps.cameraaccess.MainActivity
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NotificationReaderService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.util.Properties

/**
 * "Back up my data" and "Restore from a backup" (Settings → Safety & privacy), the Android side.
 * [BackupContents] decides what goes in, [BackupCrypto] encrypts it. The owner picks where the file goes and where
 * it comes from with Android's file picker (Downloads, Google Drive, a USB stick…): the app itself sends nothing
 * over the network.
 *
 * Restore happens in two steps so that a wrong passphrase or a damaged file changes nothing:
 *  1. [prepare] decrypts and unpacks the whole backup into a staging folder (not in the backup's scope) and checks it.
 *  2. Once the owner agrees to replace their data, [start] quiets alarms like "Delete all my data" does and hands over
 *     to [RestoreActivity] in its own `:restore` process, which ends the app's process (so no store writes its old
 *     copy back from memory), swaps the staged files in and opens the app again, which re-arms timers and reminders.
 */
object BackupRestore {
    private const val TAG = "BackupRestore"
    internal const val EXTRA_PID = "pid"
    /** On MainActivity's intent after a restore: re-arm timers and reminders, say it worked. */
    const val EXTRA_RESTORED = "ubuntuvision.restored"
    private const val STAGING = "restore_staging"
    private const val SEALED_KEYS = "keys.sealed"

    const val MIME = "application/octet-stream"

    fun suggestedName(now: java.time.LocalDate = java.time.LocalDate.now()) = "Ubuntu Vision backup $now.ovbackup"

    private fun staging(context: Context) = File(context.dataDir, STAGING)

    /** Encrypts the owner's data into the file at [uri] (from ACTION_CREATE_DOCUMENT). Deletes the file on failure. */
    suspend fun export(context: Context, uri: Uri, passphrase: CharArray, includeKeys: Boolean): BackupContents.Manifest =
        withContext(Dispatchers.IO) {
            val keys = if (includeKeys) SettingsManager.keysForBackup() else null
            try {
                // "wt" truncates; a few providers only know "w" (the file is new anyway).
                val out = runCatching { context.contentResolver.openOutputStream(uri, "wt") }.getOrNull()
                    ?: context.contentResolver.openOutputStream(uri, "w") ?: error("Couldn't open the file")
                val enc = BackupCrypto.encrypt(BufferedOutputStream(out, 1 shl 16), passphrase)
                BackupContents.write(
                    dataDir = context.dataDir,
                    out = enc,
                    appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    createdMillis = System.currentTimeMillis(),
                    keys = keys,
                    secretNames = SettingsManager.ALL_SECRET_NAMES,
                ).also { Log.i(TAG, "backed up ${it.fileCount} files, keys: ${it.includesKeys}") }
            } catch (e: Exception) {
                Log.w(TAG, "backup failed: ${e.javaClass.simpleName}")
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
                throw e
            }
        }

    /**
     * Decrypts the backup at [uri] into the staging folder and checks it. Throws [BackupCrypto.WrongPassphrase],
     * [BackupCrypto.NotABackup], [BackupCrypto.TooNew], [BackupCrypto.Damaged] or [BackupContents.BadContents]; the
     * owner's data is never touched here. API keys in the backup are sealed with this phone's key straight away.
     */
    suspend fun prepare(context: Context, uri: Uri, passphrase: CharArray): BackupContents.Manifest = withContext(Dispatchers.IO) {
        val dir = staging(context)
        dir.deleteRecursively()
        try {
            val input = context.contentResolver.openInputStream(uri) ?: error("Couldn't open the file")
            val unpacked = BufferedInputStream(input, 1 shl 16).use { raw ->
                BackupContents.unpack(BackupCrypto.decrypt(raw, passphrase), dir)
            }
            val box = SecretBox(KeystoreKey::get)
            val sealed = Properties()
            unpacked.keys.filterKeys { it in SettingsManager.ALL_SECRET_NAMES && it.isNotBlank() }
                .filterValues { it.isNotBlank() }
                .forEach { (k, v) -> sealed.setProperty(SecretStore.secureName(k), box.seal(v)) }
            File(dir, SEALED_KEYS).outputStream().use { sealed.store(it, null) }
            unpacked.manifest
        } catch (e: Exception) {
            dir.deleteRecursively()
            throw e
        }
    }

    /** The owner cancelled after [prepare]: drop the staged copy. */
    fun discard(context: Context) {
        staging(context).deleteRecursively()
    }

    /** Swaps the staged backup in (after [prepare] and the owner's yes). The app closes and opens again. */
    fun start(activity: Activity) {
        val c = activity.applicationContext
        check(File(staging(c), SEALED_KEYS).exists()) { "nothing prepared" }
        DeleteMyData.quiet(c) // current timers, reminders, trip and notifications are being replaced
        activity.startActivity(
            Intent(c, RestoreActivity::class.java)
                .putExtra(EXTRA_PID, Process.myPid())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        )
        activity.finishAffinity()
        Runtime.getRuntime().exit(0)
    }

    /** Runs in the `:restore` process with the app's process gone. */
    internal fun swapNow(context: Context): List<String> {
        val dir = staging(context)
        val keysFile = File(dir, SEALED_KEYS)
        val fromBackup = Properties().apply { keysFile.inputStream().use { load(it) } }
            .let { p -> p.stringPropertyNames().associateWith { p.getProperty(it) } }
        keysFile.delete()
        // Keys on this phone stay unless the backup brings its own for the same service.
        val settings = File(context.dataDir, BackupContents.SETTINGS_FILE)
        val current = runCatching {
            if (settings.exists()) BackupContents.prefStrings(settings.readBytes()) { it.startsWith(SecretStore.secureName("")) } else emptyMap()
        }.getOrDefault(emptyMap())
        val failed = BackupContents.replace(context.dataDir, dir, current + fromBackup)
        Log.i(TAG, "restored, ${failed.size} failed")
        failed.take(5).forEach { Log.w(TAG, "couldn't restore ${File(it).name}") }
        return failed
    }
}

/**
 * The few seconds between the app closing and opening again with the backup in place, in its own `:restore`
 * process (see [BackupRestore]). A plain View: nothing here may read the app's stores, which are being replaced.
 */
class RestoreActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(
            TextView(this).apply {
                text = "Restoring your backup…"
                textSize = 20f
                gravity = Gravity.CENTER
            },
        )
        val pid = intent.getIntExtra(BackupRestore.EXTRA_PID, -1)
        Thread {
            if (pid > 0 && pid != Process.myPid()) {
                Process.killProcess(pid)
                val proc = File("/proc/$pid")
                var waited = 0
                while (proc.exists() && waited < 5_000) { Thread.sleep(50); waited += 50 }
            }
            runCatching { BackupRestore.swapNow(applicationContext) }
                .onFailure { Log.w("BackupRestore", "restore failed: ${it.javaClass.simpleName}") }
            runCatching {
                android.service.notification.NotificationListenerService.requestRebind(
                    android.content.ComponentName(applicationContext, NotificationReaderService::class.java),
                )
            }
            runOnUiThread {
                startActivity(
                    Intent(applicationContext, MainActivity::class.java)
                        .putExtra(BackupRestore.EXTRA_RESTORED, true)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
                )
                finish()
                Runtime.getRuntime().exit(0)
            }
        }.start()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Not while swapping files.
    }
}
