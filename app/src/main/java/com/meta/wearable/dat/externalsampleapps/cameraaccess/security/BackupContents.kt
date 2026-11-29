package com.meta.wearable.dat.externalsampleapps.cameraaccess.security

import org.w3c.dom.Element
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.Properties
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult

/**
 * What goes into an Ubuntu Vision backup and how it's laid out inside the (encrypted) file. Pure java.io, unit-tested
 * with temp folders; [BackupRestore] does the Android side.
 *
 * Contents: the owner's own data, the same stores "Delete all my data" removes, i.e. everything under `files/` and
 * `shared_prefs/` in the app's data folder (conversations, memories, known faces, notes, meetings, meals, photos,
 * documents, SOS recordings, timers and reminders, location reminders, Plan, daily summary choices, emergency
 * contact, settings), taken as a deny-list so a store added later is backed up without anyone remembering to.
 * Left out:
 *  - the downloaded packs ([DataWipe.PACKS]: languages, voices, offline brain), GBs that hold no personal data;
 *  - other libraries' own files (Meta glasses pairing, ML Kit, Android's profile files), which belong to this phone;
 *  - an active "share my trip" (its check-in alarms aren't carried over, so it must not look running);
 *  - API keys, unless the owner switches them on: they are taken out of the settings file and, when included,
 *    stored as plain text in `keys.properties` *inside the encrypted file* (the phone's Keystore key that seals them
 *    can't leave the phone, so the sealed copies would be useless anywhere else).
 *
 * Zip layout: `manifest.properties`, `data/<path relative to the data folder>`, optional `keys.properties`.
 */
object BackupContents {
    const val MANIFEST = "manifest.properties"
    const val KEYS = "keys.properties"
    const val DATA = "data/"
    /** Version of the layout inside the zip (the file header has its own). */
    const val CONTENT_VERSION = 1

    /** Top-level folders of the app's data folder that hold the owner's data. */
    val ROOTS = listOf("files", "shared_prefs")

    /** Not personal data, or belongs to this phone only (relative to the data folder). */
    private val SKIP_FILES = setOf(
        "files/phenotype_storage_info",       // Google Play services
        "files/profileInstalled",             // Android's app-profile installer
        "shared_prefs/trip.xml",              // an active "share my trip": see above
        "shared_prefs/debug_fab.xml",         // where the debug button sat on screen
    )
    private val SKIP_PREFIXES = listOf(
        "files/profileinstaller_",
        "shared_prefs/acdc-",                 // Meta wearables SDK: glasses pairing, sealed with its own phone key
        "shared_prefs/com.google.",           // ML Kit, Play services
        "shared_prefs/android.",              // Android's own
        "shared_prefs/WebViewChromium",
    )

    /** The settings file that holds the API keys (SettingsManager.PREFS_NAME). */
    const val SETTINGS_FILE = "shared_prefs/openvision_settings.xml"

    /** True if [path] (relative to the data folder, `/`-separated) is the owner's data that a backup carries. */
    fun inScope(path: String): Boolean {
        val p = path.replace('\\', '/')
        if (p.split('/').any { it == ".." || it == "." || it.isEmpty() }) return false
        if (ROOTS.none { p.startsWith("$it/") }) return false
        if (p in SKIP_FILES || SKIP_PREFIXES.any { p.startsWith(it) }) return false
        if (DataWipe.PACKS.any { p == it || p.startsWith("$it/") }) return false
        return true
    }

    /** Every file in [dataDir] a backup carries, as relative `/` paths, sorted. Symlinks are never followed. */
    fun list(dataDir: File): List<String> {
        val out = mutableListOf<String>()
        fun walk(f: File, rel: String) {
            if (isLink(f)) return
            if (f.isDirectory) {
                // Don't descend into a pack folder at all (thousands of files, GBs).
                if (DataWipe.PACKS.any { it == rel }) return
                f.listFiles()?.forEach { walk(it, "$rel/${it.name}") }
            } else if (f.isFile && inScope(rel)) {
                out += rel
            }
        }
        ROOTS.forEach { root -> File(dataDir, root).takeIf { it.isDirectory }?.listFiles()?.forEach { walk(it, "$root/${it.name}") } }
        return out.sorted()
    }

    data class Manifest(
        val contentVersion: Int,
        val createdMillis: Long,
        val appVersion: String,
        val includesKeys: Boolean,
        val fileCount: Int,
    )

    /**
     * Writes the backup's zip to [out] (normally [BackupCrypto.encrypt]'s stream): the manifest, every file from
     * [list] (with the key entries taken out of the settings file), and [keys] if given. Closes [out].
     */
    fun write(
        dataDir: File,
        out: OutputStream,
        appVersion: String,
        createdMillis: Long,
        keys: Map<String, String>?,
        secretNames: Collection<String>,
    ): Manifest {
        val files = list(dataDir)
        val manifest = Manifest(CONTENT_VERSION, createdMillis, appVersion, keys != null, files.size)
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(MANIFEST))
            zip.write(manifestBytes(manifest))
            zip.closeEntry()
            for (rel in files) {
                val f = File(dataDir, rel)
                zip.putNextEntry(ZipEntry(DATA + rel).apply { time = f.lastModified() })
                if (rel == SETTINGS_FILE) {
                    zip.write(stripPrefs(f.readBytes()) { isSecret(it, secretNames) })
                } else {
                    f.inputStream().use { it.copyTo(zip) }
                }
                zip.closeEntry()
            }
            if (keys != null) {
                zip.putNextEntry(ZipEntry(KEYS))
                zip.write(propsBytes(keys))
                zip.closeEntry()
            }
        }
        return manifest
    }

    /** A preference that holds a key: `secure.<name>` (sealed) or a plain copy older versions left. */
    fun isSecret(prefName: String, secretNames: Collection<String>) =
        prefName.startsWith(SecretStore.secureName("")) || prefName in secretNames

    class BadContents(msg: String) : java.io.IOException(msg)

    data class Unpacked(val manifest: Manifest, val keys: Map<String, String>)

    /**
     * Unpacks a decrypted backup zip into [staging] (laid out like the data folder). Every entry must be a file this
     * version would back up ([inScope]): anything else (a path out of the folder, a pack, another app's file) stops
     * the restore. Throws [BackupCrypto.Damaged] (from the decrypting stream), [BadContents] or [BackupCrypto.TooNew].
     */
    fun unpack(input: InputStream, staging: File): Unpacked {
        staging.mkdirs()
        val root = staging.canonicalFile
        var manifest: Manifest? = null
        var keys: Map<String, String> = emptyMap()
        var keysSeen = false
        var count = 0
        ZipInputStream(input).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                when {
                    e.name == MANIFEST -> manifest = parseManifest(zip.readBytes())
                    e.name == KEYS -> { keys = parseProps(zip.readBytes()); keysSeen = true }
                    e.isDirectory -> Unit
                    e.name.startsWith(DATA) -> {
                        val rel = e.name.removePrefix(DATA)
                        if (!inScope(rel)) throw BadContents("Unexpected file in backup")
                        val target = File(root, rel).canonicalFile
                        if (!target.path.startsWith(root.path + File.separator)) throw BadContents("Unexpected file in backup")
                        target.parentFile?.mkdirs()
                        target.outputStream().use { zip.copyTo(it) }
                        if (e.time > 0) target.setLastModified(e.time)
                        count++
                    }
                    else -> throw BadContents("Unexpected file in backup")
                }
            }
        }
        val m = manifest ?: throw BadContents("This backup has no list of contents")
        if (m.contentVersion > CONTENT_VERSION) throw BackupCrypto.TooNew(m.contentVersion)
        if (m.fileCount != count) throw BackupCrypto.Damaged()
        if (m.includesKeys != keysSeen) throw BackupCrypto.Damaged()
        return Unpacked(m, keys)
    }

    /**
     * Puts the unpacked backup in place of the current data in [dataDir]: deletes every current file a backup would
     * carry ([list]), then moves the staged files in. Files outside the backup's scope (packs, glasses pairing) stay.
     * [keepPrefs] are preference entries of the settings file to carry over from this phone (the sealed API keys,
     * when the backup has none). Returns paths that couldn't be moved.
     */
    fun replace(dataDir: File, staging: File, keepPrefs: Map<String, String>): List<String> {
        val failed = mutableListOf<String>()
        list(dataDir).forEach { rel -> File(dataDir, rel).let { if (!it.delete() && it.exists()) failed += rel } }
        // Empty folders left behind (e.g. a photo album the backup doesn't have).
        ROOTS.forEach { pruneEmpty(File(dataDir, it), top = true) }
        list(staging).forEach { rel ->
            val from = File(staging, rel)
            val to = File(dataDir, rel)
            to.parentFile?.mkdirs()
            if (!from.renameTo(to)) {
                runCatching { from.copyTo(to, overwrite = true); from.delete() }.onFailure { failed += rel }
            }
        }
        if (keepPrefs.isNotEmpty()) {
            val settings = File(dataDir, SETTINGS_FILE)
            runCatching {
                val base = if (settings.exists()) settings.readBytes() else EMPTY_PREFS
                settings.parentFile?.mkdirs()
                settings.writeBytes(addPrefStrings(base, keepPrefs))
            }.onFailure { failed += SETTINGS_FILE }
        }
        staging.deleteRecursively()
        return failed
    }

    private fun pruneEmpty(dir: File, top: Boolean) {
        if (!dir.isDirectory || isLink(dir)) return
        dir.listFiles()?.forEach { if (it.isDirectory) pruneEmpty(it, top = false) }
        if (!top && dir.listFiles()?.isEmpty() == true) dir.delete()
    }

    // ---- SharedPreferences XML (`<map><string name="x">v</string>...</map>`) ----

    private val EMPTY_PREFS = "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map />\n".toByteArray()

    private fun parse(xml: ByteArray) = DocumentBuilderFactory.newInstance().apply {
        isExpandEntityReferences = false
        runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
    }.newDocumentBuilder().parse(xml.inputStream())

    private fun serialize(doc: org.w3c.dom.Document): ByteArray {
        val out = ByteArrayOutputStream()
        TransformerFactory.newInstance().newTransformer().apply {
            setOutputProperty(OutputKeys.ENCODING, "utf-8")
            setOutputProperty(OutputKeys.STANDALONE, "yes")
        }.transform(DOMSource(doc), StreamResult(out))
        return out.toByteArray()
    }

    private fun entries(doc: org.w3c.dom.Document): List<Element> {
        val kids = doc.documentElement.childNodes
        return (0 until kids.length).mapNotNull { kids.item(it) as? Element }
    }

    /** The preferences file without the entries whose name matches [drop]. */
    fun stripPrefs(xml: ByteArray, drop: (String) -> Boolean): ByteArray {
        val doc = parse(xml)
        entries(doc).filter { drop(it.getAttribute("name")) }.forEach { doc.documentElement.removeChild(it) }
        return serialize(doc)
    }

    /** String entries of a preferences file whose name matches [keep] (e.g. the sealed keys). */
    fun prefStrings(xml: ByteArray, keep: (String) -> Boolean): Map<String, String> =
        entries(parse(xml)).filter { it.tagName == "string" && keep(it.getAttribute("name")) }
            .associate { it.getAttribute("name") to it.textContent }

    /** The preferences file with [values] set as string entries (replacing any of the same name). */
    fun addPrefStrings(xml: ByteArray, values: Map<String, String>): ByteArray {
        val doc = parse(xml)
        entries(doc).filter { it.getAttribute("name") in values }.forEach { doc.documentElement.removeChild(it) }
        values.forEach { (k, v) ->
            doc.documentElement.appendChild(doc.createElement("string").apply { setAttribute("name", k); textContent = v })
        }
        return serialize(doc)
    }

    // ---- small text files ----

    private fun propsBytes(map: Map<String, String>): ByteArray {
        val p = Properties()
        map.forEach { (k, v) -> p.setProperty(k, v) }
        return ByteArrayOutputStream().also { p.store(it, null) }.toByteArray()
    }

    private fun parseProps(bytes: ByteArray): Map<String, String> {
        val p = Properties()
        p.load(bytes.inputStream())
        return p.stringPropertyNames().associateWith { p.getProperty(it) }
    }

    private fun manifestBytes(m: Manifest) = propsBytes(
        mapOf(
            "format" to "openvision-backup",
            "contentVersion" to m.contentVersion.toString(),
            "created" to m.createdMillis.toString(),
            "appVersion" to m.appVersion,
            "includesKeys" to m.includesKeys.toString(),
            "files" to m.fileCount.toString(),
        ),
    )

    fun parseManifest(bytes: ByteArray): Manifest {
        val p = parseProps(bytes)
        if (p["format"] != "openvision-backup") throw BadContents("This backup has no list of contents")
        return Manifest(
            contentVersion = p["contentVersion"]?.toIntOrNull() ?: throw BadContents("Bad list of contents"),
            createdMillis = p["created"]?.toLongOrNull() ?: 0L,
            appVersion = p["appVersion"] ?: "",
            includesKeys = p["includesKeys"] == "true",
            fileCount = p["files"]?.toIntOrNull() ?: throw BadContents("Bad list of contents"),
        )
    }

    private fun isLink(f: File) = runCatching { java.nio.file.Files.isSymbolicLink(f.toPath()) }.getOrDefault(false)
}
