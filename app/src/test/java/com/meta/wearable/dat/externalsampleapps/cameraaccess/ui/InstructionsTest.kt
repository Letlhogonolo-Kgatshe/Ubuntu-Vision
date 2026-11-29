package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InstructionsTest {
    @Test fun quickAddsALineOnce() {
        assertEquals("Keep answers short.", addLine("", "Keep answers short."))
        assertEquals("Call me Lerato.\nKeep answers short.", addLine("Call me Lerato.  ", "Keep answers short."))
        assertEquals("Keep answers short.", addLine("Keep answers short.", "Keep answers short."))
    }

    @Test fun aLineThatWontFitIsLeftOut() {
        val long = "a".repeat(MAX_USER_INSTRUCTIONS - 3)
        assertEquals(long, addLine(long, "Answer in English."))
    }

    @Test fun defaultTextHasEveryLineAndFits() {
        val text = InstructionIdeas.defaultText("English")
        assertTrue(text.length <= MAX_USER_INSTRUCTIONS)
        assertTrue(text.startsWith("Keep answers short"))
        assertTrue(text.contains("Answer in English."))
        InstructionIdeas.GROUPS.flatMap { it.ideas }.forEach { assertTrue(it.label, text.contains(it.line)) }
        println("Default instructions: ${text.length} of $MAX_USER_INSTRUCTIONS characters")
    }

    @Test fun fillInKeepsTheUsersLinesFirst() {
        val mine = "Call me\nKeep answers short: one or two sentences unless I ask for more.\nI'm vegetarian."
        val filled = InstructionIdeas.fillIn(mine, "English")
        assertTrue(filled.startsWith(mine))
        assertEquals(1, Regex("Keep answers short").findAll(filled).count())
        InstructionIdeas.GROUPS.flatMap { it.ideas }.forEach { assertTrue(it.label, filled.contains(it.line)) }
        assertEquals(InstructionIdeas.defaultText("English"), InstructionIdeas.fillIn("", "English"))
        assertEquals(filled, InstructionIdeas.fillIn(filled, "English"))
    }

    @Test fun ideasAreDistinctAndAllFitTogether() {
        val ideas = InstructionIdeas.GROUPS.flatMap { it.ideas }
        assertEquals(ideas.size, ideas.map { it.line }.toSet().size)
        assertEquals(ideas.size, ideas.map { it.label }.toSet().size)
        // Every idea at once, plus the main pills, still fits the box.
        val start = "Call me Lerato.\nKeep answers short: one or two sentences unless I ask for more.\nAnswer in English.\n" +
            "I have low vision: describe what you see in detail, including colours, text and where things are."
        val all = ideas.fold(start) { acc, i -> addLine(acc, i.line) }
        ideas.forEach { assertTrue(it.label, all.contains(it.line)) }
        println("All ideas together: ${all.length} of $MAX_USER_INSTRUCTIONS characters")
    }
}
