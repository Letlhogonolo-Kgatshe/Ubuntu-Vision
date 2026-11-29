package com.meta.wearable.dat.externalsampleapps.cameraaccess.stream

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.util.Log
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.CameraFrame
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Share the camera view (glasses or phone) to a browser or OBS on the same Wi-Fi, as MJPEG:
 * http://<phone-ip>:8090/<key>. Off by default; the random key in the URL keeps other devices
 * on the network out. Respects the privacy pause (no frames while paused).
 */
object MjpegServer {
    private const val TAG = "MjpegServer"
    const val PORT = 8090
    private const val BOUNDARY = "ubuntuvisionframe"

    data class State(val running: Boolean = false, val url: String? = null, val viewers: Int = 0, val error: String? = null)
    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    @Volatile private var server: ServerSocket? = null
    private var key = newKey()

    private fun newKey() = ByteArray(6).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }

    fun start(context: Context) {
        if (server != null) return
        val ip = wifiIp(context) ?: run {
            _state.value = State(error = "Connect the phone to Wi-Fi first.")
            return
        }
        key = newKey()
        val s = try { ServerSocket(PORT) } catch (e: Exception) {
            _state.value = State(error = "Couldn't open port $PORT: ${e.message}"); return
        }
        server = s
        _state.value = State(running = true, url = "http://$ip:$PORT/$key")
        thread(name = "mjpeg-accept", isDaemon = true) {
            while (!s.isClosed) {
                val client = try { s.accept() } catch (e: Exception) { break }
                thread(name = "mjpeg-client", isDaemon = true) { serve(client) }
            }
        }
    }

    fun stop() {
        runCatching { server?.close() }
        server = null
        _state.value = State()
    }

    private fun serve(socket: Socket): Unit = socket.use { sock ->
        val requestLine = sock.getInputStream().bufferedReader().readLine().orEmpty() // "GET /key HTTP/1.1"
        val out = sock.getOutputStream()
        if (requestLine.split(" ").getOrNull(1)?.trim('/') != key) {
            out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray()); return
        }
        _state.value = _state.value.copy(viewers = _state.value.viewers + 1)
        try {
            out.write(("HTTP/1.1 200 OK\r\nCache-Control: no-cache\r\nConnection: close\r\n" +
                "Content-Type: multipart/x-mixed-replace; boundary=$BOUNDARY\r\n\r\n").toByteArray())
            var last: Bitmap? = null
            while (server != null && !sock.isClosed) {
                val frame = CameraFrame.latest()
                if (frame != null && frame !== last) {
                    last = frame
                    writeFrame(out, frame)
                }
                Thread.sleep(66) // up to ~15 fps
            }
        } catch (e: Exception) {
            Log.d(TAG, "viewer left: ${e.message}")
        } finally {
            _state.value = _state.value.copy(viewers = (_state.value.viewers - 1).coerceAtLeast(0))
        }
    }

    private fun writeFrame(out: OutputStream, frame: Bitmap) {
        val jpg = ByteArrayOutputStream().also { frame.compress(Bitmap.CompressFormat.JPEG, 70, it) }.toByteArray()
        out.write("--$BOUNDARY\r\nContent-Type: image/jpeg\r\nContent-Length: ${jpg.size}\r\n\r\n".toByteArray())
        out.write(jpg)
        out.write("\r\n".toByteArray())
        out.flush()
    }

    private fun wifiIp(context: Context): String? {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val lp: LinkProperties = cm.getLinkProperties(cm.activeNetwork) ?: return null
        return lp.linkAddresses.map { it.address }.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }?.hostAddress
    }
}
