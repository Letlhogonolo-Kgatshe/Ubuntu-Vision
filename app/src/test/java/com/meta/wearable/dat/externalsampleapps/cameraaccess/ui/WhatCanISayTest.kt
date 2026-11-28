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

    private val declaredTools: Set<String> by lazy {
        val src = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val pattern = Regex("""override val name = "([a-z_]+)"""")
        src.walkTopDown().filter { it.extension == "kt" }
            .flatMap { f -> pattern.findAll(f.readText()).map { it.groupValues[1] } }
            .toSet()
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
        assertTrue(VoiceCommands.search("TIMER").any { it.tool == "set_timer" })
        assertTrue(VoiceCommands.search("sars").any { it.tool == "explain_document" })
    }
}
