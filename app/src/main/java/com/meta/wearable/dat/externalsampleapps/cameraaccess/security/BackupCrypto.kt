package com.meta.wearable.dat.externalsampleapps.cameraaccess.security

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.FilterOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * The encryption of an Ubuntu Vision backup file ("Back up my data"). Pure JVM, unit-tested.
 *
 * File layout (all numbers big-endian):
 * ```
 * header  "OVBK" | version u16 | kdf u8 (1 = PBKDF2-HMAC-SHA256) | iterations u32 | salt 16 | nonce prefix 8 | check 16
 * chunks  repeated: length u32 | AES-256-GCM(ciphertext + 16-byte tag)
 * ```
 * The key comes from the owner's passphrase (PBKDF2, random salt). The body is cut into 1 MiB chunks, each sealed with
 * AES-256-GCM under nonce = prefix | chunk number, with the whole header + chunk number + "last chunk" flag as
 * associated data. So a changed header, reordered, dropped or added chunks, or a cut-off file all fail to open, and a
 * backup of any size is decrypted a chunk at a time (GCM on Android otherwise holds everything in memory).
 *
 * `check` is an HMAC of a fixed label under the key, so a wrong passphrase is told apart from a damaged file before
 * anything is decrypted. It reveals nothing a GCM chunk doesn't already.
 */
object BackupCrypto {
    val MAGIC = byteArrayOf('O'.code.toByte(), 'V'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte())
    const val VERSION = 1
    const val KDF_PBKDF2_SHA256 = 1
    /** OWASP's 2023 figure for PBKDF2-HMAC-SHA256; about a second on a Galaxy S21. */
    const val DEFAULT_ITERATIONS = 600_000
    /** Refuse files asking for more than this, so a crafted file can't hang the phone. */
    private const val MAX_ITERATIONS = 10_000_000
    const val CHUNK = 1 shl 20
    private const val SALT_LEN = 16
    private const val PREFIX_LEN = 8
    private const val CHECK_LEN = 16
    private const val TAG_BITS = 128
    const val HEADER_LEN = 4 + 2 + 1 + 4 + SALT_LEN + PREFIX_LEN + CHECK_LEN
    private val CHECK_LABEL = "openvision-backup-check".toByteArray()

    /** Not an Ubuntu Vision backup at all (another file was picked). */
    class NotABackup : IOException("This isn't an Ubuntu Vision backup file.")
    /** Made by a newer Ubuntu Vision that changed the format. */
    class TooNew(val version: Int) : IOException("This backup was made by a newer version of Ubuntu Vision. Update the app, then try again.")
    class WrongPassphrase : IOException("That passphrase doesn't open this backup. Nothing was changed.")
    /** The file was cut off or changed after it was made. */
    class Damaged : IOException("This backup file is damaged or incomplete. Nothing was changed.")

    data class Header(val version: Int, val kdf: Int, val iterations: Int, val salt: ByteArray, val prefix: ByteArray, val check: ByteArray) {
        fun bytes(): ByteArray {
            val b = ByteArrayOutputStream(HEADER_LEN)
            DataOutputStream(b).apply {
                write(MAGIC); writeShort(version); writeByte(kdf); writeInt(iterations); write(salt); write(prefix); write(check)
            }
            return b.toByteArray()
        }
    }

    fun deriveKey(passphrase: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(passphrase, salt, iterations, 256)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun check(key: ByteArray): ByteArray =
        Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(key, "HmacSHA256")) }.doFinal(CHECK_LABEL).copyOf(CHECK_LEN)

    /**
     * Writes the header to [out] and returns a stream that encrypts what's written to it. Closing that stream writes
     * the last chunk and closes [out]; a backup that wasn't closed won't open.
     */
    fun encrypt(out: OutputStream, passphrase: CharArray, iterations: Int = DEFAULT_ITERATIONS, random: SecureRandom = SecureRandom()): OutputStream {
        val salt = ByteArray(SALT_LEN).also(random::nextBytes)
        val prefix = ByteArray(PREFIX_LEN).also(random::nextBytes)
        val key = deriveKey(passphrase, salt, iterations)
        val header = Header(VERSION, KDF_PBKDF2_SHA256, iterations, salt, prefix, check(key))
        val headerBytes = header.bytes()
        out.write(headerBytes)
        return ChunkWriter(out, SecretKeySpec(key, "AES"), prefix, headerBytes)
    }

    /** Reads and checks the header only (format and version), without the passphrase. */
    fun readHeader(input: InputStream): Header {
        val raw = ByteArray(HEADER_LEN)
        try {
            DataInputStream(input).readFully(raw, 0, 4)
        } catch (e: EOFException) {
            throw NotABackup()
        }
        if (!raw.copyOf(4).contentEquals(MAGIC)) throw NotABackup()
        try {
            DataInputStream(input).readFully(raw, 4, HEADER_LEN - 4)
        } catch (e: EOFException) {
            throw Damaged()
        }
        val buf = ByteBuffer.wrap(raw, 4, HEADER_LEN - 4)
        val version = buf.short.toInt() and 0xFFFF
        if (version > VERSION) throw TooNew(version)
        if (version < 1) throw Damaged()
        val kdf = buf.get().toInt() and 0xFF
        if (kdf != KDF_PBKDF2_SHA256) throw TooNew(version)
        val iterations = buf.int
        if (iterations !in 1..MAX_ITERATIONS) throw Damaged()
        val salt = ByteArray(SALT_LEN).also { buf.get(it) }
        val prefix = ByteArray(PREFIX_LEN).also { buf.get(it) }
        val chk = ByteArray(CHECK_LEN).also { buf.get(it) }
        return Header(version, kdf, iterations, salt, prefix, chk)
    }

    /**
     * Reads the header, checks the passphrase and returns a stream of the decrypted body. Throws [NotABackup],
     * [TooNew] or [WrongPassphrase] straight away; [Damaged] while reading if a chunk fails or the file ends early.
     */
    fun decrypt(input: InputStream, passphrase: CharArray): InputStream {
        val header = readHeader(input)
        val key = deriveKey(passphrase, header.salt, header.iterations)
        if (!MessageDigest.isEqual(check(key), header.check)) throw WrongPassphrase()
        return ChunkReader(input, SecretKeySpec(key, "AES"), header.prefix, header.bytes())
    }

    private fun nonce(prefix: ByteArray, index: Int) = ByteBuffer.allocate(12).put(prefix).putInt(index).array()

    private fun aad(header: ByteArray, index: Int, last: Boolean) =
        ByteBuffer.allocate(header.size + 5).put(header).putInt(index).put(if (last) 1 else 0).array()

    private class ChunkWriter(
        private val sink: OutputStream,
        private val key: SecretKeySpec,
        private val prefix: ByteArray,
        private val header: ByteArray,
    ) : FilterOutputStream(sink) {
        private val buf = ByteArray(CHUNK)
        private var len = 0
        private var index = 0
        private var closed = false
        private val data = DataOutputStream(sink)

        override fun write(b: Int) { write(byteArrayOf(b.toByte()), 0, 1) }

        override fun write(b: ByteArray, off: Int, n: Int) {
            check(!closed) { "closed" }
            var o = off
            var left = n
            while (left > 0) {
                // A full buffer is only sealed once more data comes, so the last chunk can always be marked last.
                if (len == CHUNK) seal(last = false)
                val take = minOf(left, CHUNK - len)
                System.arraycopy(b, o, buf, len, take)
                len += take; o += take; left -= take
            }
        }

        private fun seal(last: Boolean) {
            if (index == Int.MAX_VALUE) throw IOException("Backup too large")
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, nonce(prefix, index)))
            c.updateAAD(aad(header, index, last))
            val sealed = c.doFinal(buf, 0, len)
            data.writeInt(sealed.size)
            data.write(sealed)
            index++
            len = 0
        }

        override fun flush() = sink.flush()

        override fun close() {
            if (closed) return
            closed = true
            try {
                seal(last = true)
                data.flush()
            } finally {
                buf.fill(0)
                sink.close()
            }
        }
    }

    private class ChunkReader(
        private val source: InputStream,
        private val key: SecretKeySpec,
        private val prefix: ByteArray,
        private val header: ByteArray,
    ) : InputStream() {
        private val data = DataInputStream(source)
        private var plain = ByteArray(0)
        private var pos = 0
        private var index = 0
        private var done = false

        /** Decrypts the next chunk. The last one is the one that opens with the "last" flag set. */
        private fun next(): Boolean {
            if (done) return false
            val n = try { data.readInt() } catch (e: EOFException) { throw Damaged() }
            if (n < TAG_BITS / 8 || n > CHUNK + TAG_BITS / 8) throw Damaged()
            val sealed = ByteArray(n)
            try { data.readFully(sealed) } catch (e: EOFException) { throw Damaged() }
            plain = open(sealed, last = false) ?: open(sealed, last = true)?.also { done = true } ?: throw Damaged()
            pos = 0
            index++
            if (done && source.read() != -1) throw Damaged() // nothing may follow the last chunk
            return true
        }

        private fun open(sealed: ByteArray, last: Boolean): ByteArray? = try {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, nonce(prefix, index)))
            c.updateAAD(aad(header, index, last))
            c.doFinal(sealed)
        } catch (e: AEADBadTagException) {
            null
        }

        override fun read(): Int {
            val one = ByteArray(1)
            return if (read(one, 0, 1) == -1) -1 else one[0].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            while (pos >= plain.size) {
                if (!next()) return -1
            }
            val n = minOf(len, plain.size - pos)
            System.arraycopy(plain, pos, b, off, n)
            pos += n
            return n
        }

        override fun close() = source.close()
    }

    /** A rough strength hint for the passphrase field. */
    enum class Strength(val label: String) {
        TOO_SHORT("Too short: use at least 8 characters"),
        WEAK("Weak: add more words or characters"),
        OK("OK"),
        STRONG("Strong"),
    }

    const val MIN_PASSPHRASE = 8

    fun strength(passphrase: CharSequence): Strength {
        val s = passphrase.toString()
        if (s.length < MIN_PASSPHRASE) return Strength.TOO_SHORT
        if (s.toSet().size <= 3) return Strength.WEAK
        val classes = listOf(s.any(Char::isLowerCase), s.any(Char::isUpperCase), s.any(Char::isDigit), s.any { !it.isLetterOrDigit() }).count { it }
        val words = s.trim().split(Regex("[\\s\\-_.]+")).count { it.length >= 3 }
        return when {
            s.length >= 20 || (words >= 4 && s.length >= 16) || (s.length >= 14 && classes >= 3) -> Strength.STRONG
            s.length >= 12 || (s.length >= 10 && classes >= 3) -> Strength.OK
            else -> Strength.WEAK
        }
    }
}
