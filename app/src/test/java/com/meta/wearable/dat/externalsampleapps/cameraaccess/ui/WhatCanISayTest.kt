package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Keeps the "What can I say?" list in step with the voice tools the app really has. */
class WhatCanISayTest {
    /** Tools left off the list on purpose. Add a tool here only if users shouldn't be told about it. */
    // web_search: Gemini's free search when Google Search is off or refused; it picks it itself, nothing to say for it.
    private val notListed = setOf("web_search")

    /** Tools that now only run as a kind of a combined tool (feature audit, 28 Nov), so the AI never sees their names. */
    private val partsOfCombined = setOf("scam_check", "fact_check", "read_page", "explain_document", "start_interpreter", "start_meeting_notes",
        "set_timer", "start_pomodoro", "create_reminder", "location_reminder", "note", "memory")

    /** The tool names the AI is offered: every NativeTool and CombinedTool, minus the parts of combined tools. */
    private val declaredTools: Set<String> by lazy {
        val src = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val patterns = listOf(Regex("""override val name = "([a-z_]+)""""), Regex("""CombinedTool\("([a-z_]+)""""))
        src.walkTopDown().filter { it.extension == "kt" }
            .flatMap { f -> val text = f.readText(); patterns.asSequence().flatMap { p -> p.findAll(text).map { it.groupValues[1] } } }
            .toSet() - partsOfCombined
    }

    private val listedTools get() = VoiceCommands.all.values.flatten().mapNotNull { it.tool }.toSet()

    @Test
    fun everyCommandUsesARealTool() {
        val unknown = listedTools - declaredTools
        assertTrue("These tools don't exist (any more): $unknown", unknown.isEmpty())
    }

    @Test
    fun everyToolIsOnTheList() {
        val missing = declaredTools - listedTools - notListed
        assertTrue("Add these tools to VoiceCommands (WhatCanISayScreen.kt) or to notListed: $missing", missing.isEmpty())
    }

    @Test
    fun everyGroupHasCommandsAndPhrasesAreUnique() {
        CommandGroup.entries.forEach { assertTrue("${it.label} is empty", VoiceCommands.all[it].orEmpty().isNotEmpty()) }
        val phrases = VoiceCommands.all.values.flatten().map { it.phrase.lowercase() }
        assertEquals(phrases.size, phrases.toSet().size)
    }

    @Test
    fun searchLooksAcrossGroups() {
        assertTrue(VoiceCommands.search("  ").isEmpty())
        assertTrue(VoiceCommands.search("TIMER").any { it.tool == "timer_or_reminder" })
        assertTrue(VoiceCommands.search("sars").any { it.tool == "read" })
    }
}
