package com.meta.wearable.dat.externalsampleapps.cameraaccess.assist

import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager

/**
 * Assistive mode for blind and low-vision users: the assistant describes proactively and spatially,
 * reads text exactly, and calls out hazards first. Optional periodic "glance checks" (Gemini Live) keep
 * the user oriented without asking.
 */
object Assistive {
    val enabled get() = SettingsManager.assistiveMode

    /** Seconds between automatic glance checks; 0 = off. */
    val glanceSeconds get() = if (enabled) SettingsManager.assistiveGlanceSeconds else 0

    const val GLANCE_PROMPT =
        "(Automatic glance check, not the user speaking.) Look at the latest camera frame. If something new matters for moving safely or staying oriented " +
            "(a step, kerb, stairs, obstacle at head or foot level, open door, vehicle, a person approaching, a sign or label worth reading), say it in one short sentence with its position. " +
            "If nothing important changed since your last check, reply with only the word: Clear."

    private const val PROMPT = """ASSISTIVE MODE: the user is blind or has low vision and relies on you to see.
- Safety first: mention hazards before anything else (steps, kerbs, stairs, holes, low branches, traffic, wet floors, moving people or vehicles), with where they are.
- Be spatial and concrete: use clock positions and distance ("a chair at two o'clock, about two steps away"), left and right from the user's view.
- Read text exactly as written when asked (signs, labels, menus, screens, medicine boxes, expiry dates, prices); say if part of it is cut off or blurry, and how to move the camera to get the rest.
- For banknotes and coins, give the value. For colours and clothing, give clear colour names.
- Describe people by what they are doing and where they are, not by guessing personal traits.
- If you can't see well (dark, blurry, too close), say so and suggest how to aim the camera.
- Never claim something is safe to cross or walk into; describe what you see and let the user decide."""

    /** Assistive mode plus the Accessibility page's reply style (Focus: short replies, Easy reading: plain words). */
    fun promptBlock(): String = listOf(if (enabled) PROMPT else "", SettingsManager.accessibilityPromptBlock)
        .filter { it.isNotBlank() }.joinToString("\n\n")
}
