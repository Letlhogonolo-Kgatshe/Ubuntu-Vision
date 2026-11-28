package com.meta.wearable.dat.externalsampleapps.cameraaccess.security

import java.io.File

/**
 * "Delete all my data" (More → Settings → Safety & privacy), the file side. Pure java.io so it's unit-tested
 * with temp folders; [DeleteMyData] does the Android side (alarms, the Keystore key, restarting the app).
 *
 * It deletes **everything** in the app's private folders (`/data/data/<package>`: files, shared_prefs, databases,
 * cache, no_backup, app_* …) and its external app folders, rather than a list of known stores, so a store added
 * later can't be forgotten. The only exceptions are the downloaded packs in [PACKS] (GBs the owner would have to
 * download again), and only when the owner chose to keep them. A pack holds no personal data.
 */
object DataWipe {
    /**
     * Downloaded language, voice and offline-brain packs, as paths relative to the app's data folder (or, for
     * [EXTERNAL_PACKS], to the external files folder). Keep in step with TranslationPacks, NaturalVoice, OfflineBrain.
     */
    val PACKS = listOf(
        "files/translate",            // language packs (TranslationPacks)
        "files/voices",               // natural voices (NaturalVoice, Kokoro)
        "files/gemma",                // offline brain model (OfflineBrain)
        "no_backup/gemma-cache",      // offline brain's compiled GPU program
        "shared_prefs/offline_brain.xml", // whether the GPU works for the offline brain (no personal data)
    )

    /** Packs waiting to be imported (TranslationPacks' inbox), relative to the external files folder. */
    val EXTERNAL_PACKS = listOf("translate-import")

    /** Never touched: the native-library link Android puts in the data folder on older versions. */
    private val NEVER = setOf("lib")

    data class Result(val deleted: Int, val failed: List<String>) {
        val ok get() = failed.isEmpty()
    }

    /** Total size of the downloaded packs, in bytes (for the "also remove packs (2.1 GB)" choice). */
    fun packBytes(dataDir: File, externalFilesDir: File?): Long =
        PACKS.sumOf { size(File(dataDir, it)) } + EXTERNAL_PACKS.sumOf { p -> externalFilesDir?.let { size(File(it, p)) } ?: 0L }

    /**
     * Deletes everything in [dataDir] and in each of [externalDirs] (the app's external files and cache folders),
     * except the [PACKS] when [keepPacks]. Folders that hold a kept pack stay, emptied of everything else.
     * Keeps going past files it can't delete and lists them in [Result.failed].
     */
    fun wipe(dataDir: File, externalDirs: List<File>, keepPacks: Boolean, externalFilesDir: File? = null): Result {
        val keep = if (keepPacks) {
            PACKS.map { File(dataDir, it).canonicalFile } +
                EXTERNAL_PACKS.mapNotNull { p -> externalFilesDir?.let { File(it, p).canonicalFile } }
        } else {
            emptyList()
        }
        var deleted = 0
        val failed = mutableListOf<String>()

        fun clear(dir: File, top: Boolean) {
            val children = dir.listFiles() ?: return
            for (child in children) {
                if (top && child.name in NEVER) continue
                val c = child.canonicalFile
                if (keep.any { it == c }) continue
                if (child.isDirectory && !isLink(child) && keep.any { it.path.startsWith(c.path + File.separator) }) {
                    clear(child, top = false) // holds a kept pack: empty the rest, keep the folder
                    continue
                }
                if (deleteTree(child)) deleted++ else failed += child.path
            }
        }

        clear(dataDir, top = true)
        externalDirs.forEach { clear(it, top = false) }
        return Result(deleted, failed)
    }

    /** What's left in [dataDir] that isn't a pack: empty after a successful wipe (for the check after wiping). */
    fun leftovers(dataDir: File): List<String> {
        val keep = PACKS.map { File(dataDir, it).canonicalFile }
        val out = mutableListOf<String>()
        fun walk(f: File) {
            if (keep.any { it == f.canonicalFile }) return
            if (f.isFile || isLink(f)) { out += f.relativeTo(dataDir).path; return }
            f.listFiles()?.forEach(::walk)
        }
        dataDir.listFiles()?.filter { it.name !in NEVER }?.forEach(::walk)
        return out
    }

    private fun deleteTree(f: File): Boolean {
        if (f.isDirectory && !isLink(f)) f.listFiles()?.forEach { deleteTree(it) }
        return f.delete() || !f.exists()
    }

    /** Symlinks are deleted, never followed (a link could point outside the app's folders). */
    private fun isLink(f: File) = runCatching { java.nio.file.Files.isSymbolicLink(f.toPath()) }.getOrDefault(false)

    private fun size(f: File): Long = when {
        !f.exists() || isLink(f) -> 0L
        f.isFile -> f.length()
        else -> f.listFiles()?.sumOf(::size) ?: 0L
    }

    /** "2.1 GB", "513 MB", "12 KB". */
    fun formatBytes(bytes: Long): String = when {
        bytes >= 1_000_000_000 -> String.format(java.util.Locale.US, "%.1f GB", bytes / 1e9)
        bytes >= 1_000_000 -> "${bytes / 1_000_000} MB"
        bytes >= 1_000 -> "${bytes / 1_000} KB"
        else -> "$bytes bytes"
    }
}
