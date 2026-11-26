package com.meta.wearable.dat.externalsampleapps.cameraaccess.assist

import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Privacy pause: while paused, no camera frame leaves the camera pipeline: nothing goes to the AI,
 * face recognition or look-and-do. Voice ("stop looking" / "you can look again") or the banner button.
 */
object CameraPrivacy {
    private val _paused = MutableStateFlow(false)
    val paused: StateFlow<Boolean> = _paused.asStateFlow()

    fun pause() { _paused.value = true }
    fun resume() { _paused.value = false }

    /**
     * The one gate every frame path goes through (Gemini, chat photos, faces, look-and-do, read page, share view):
     * while paused it returns null, so even a frame captured just before the pause is never handed out.
     */
    fun <T> allow(frame: T?): T? = if (_paused.value) null else frame
}

object CameraPrivacyTool : NativeTool {
    override val name = "camera_privacy"
    override val description = "Pause or resume what the assistant can see. 'pause' when the user says stop looking, don't look, privacy, camera off; 'resume' when they say you can look again. While paused you can't see anything."
    override val parameters = NativeTools.schema(listOf("action"), "action" to ("string" to "pause or resume"))

    override suspend fun execute(args: JSONObject): String =
        if (args.optString("action").lowercase().startsWith("res")) {
            CameraPrivacy.resume(); "Camera back on: I can see again."
        } else {
            CameraPrivacy.pause(); "Camera paused: I can't see anything until you say I can look again."
        }
}
