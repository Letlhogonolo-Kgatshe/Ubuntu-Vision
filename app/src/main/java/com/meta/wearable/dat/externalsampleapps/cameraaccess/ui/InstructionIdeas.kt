package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

/**
 * Ready-made lines for "Your instructions" (owner, 28 Nov: "cover most if not all cases I'd face using the app").
 * Grouped by situation; each pill adds its line once. Pure data so the wording and the limit are unit-tested.
 */
object InstructionIdeas {
    data class Idea(val label: String, val line: String)
    data class Group(val title: String, val ideas: List<Idea>)

    /** The three main pills' lines (the "My name" pill needs the user's name, so it isn't here). */
    fun mainLines(language: String): List<String> = listOf(
        "Keep answers short: one or two sentences unless I ask for more.",
        "Answer in $language.",
        "I have low vision: describe what you see in detail, including colours, text and where things are.",
    )

    /**
     * What "Your instructions" starts with (owner, 28 Nov: "add the instructions in the text field already for all
     * cases"): the main lines and every idea, one per line, ready to edit or delete.
     */
    fun defaultText(language: String = java.util.Locale.getDefault().getDisplayLanguage(java.util.Locale.ENGLISH).ifBlank { "English" }): String =
        (mainLines(language) + GROUPS.flatMap { g -> g.ideas.map { it.line } }).joinToString("\n")

    /** [current] with every default line it doesn't have yet added below it (its own lines stay first, nothing doubled). */
    fun fillIn(current: String, language: String = java.util.Locale.getDefault().getDisplayLanguage(java.util.Locale.ENGLISH).ifBlank { "English" }): String =
        defaultText(language).lines().fold(current) { acc, line -> addLine(acc, line) }

    val GROUPS = listOf(
        Group("Reading", listOf(
            Idea("Word for word", "When you read a document, letter or label, read it word for word first, then sum it up in one sentence."),
            Idea("Most important first", "On letters and bills, start with who it's from, the amount and the due date."),
            Idea("Say if it's cut off", "If text is cut off, blurry or upside down, tell me how to move the phone or my head."),
        )),
        Group("Out and about", listOf(
            Idea("Warn me first", "When I'm walking, warn me about steps, kerbs, holes, poles and traffic first, in a few words."),
            Idea("Clock directions", "Give directions with clock positions and steps, like 'door at 2 o'clock, about 5 steps'."),
            Idea("Read signs", "Read street names, shop names, bus and taxi signs and platform numbers when you see them."),
        )),
        Group("People", listOf(
            Idea("Describe kindly", "Describe people by what they're wearing, what they're doing and where they are, not by their looks or race."),
            Idea("Say who's there", "Tell me when someone is facing me, waving or walking towards me, and name people you know from my faces."),
        )),
        Group("Money and shopping", listOf(
            Idea("Notes and total", "When counting money, say each note and coin and then the total in rand."),
            Idea("Prices in rand", "When shopping, give prices in rand, compare price per kilogram or litre, and point out specials."),
            Idea("Check my change", "When I pay, help me check that the change is right."),
        )),
        Group("Food and medicine", listOf(
            Idea("Allergies first", "On food labels, tell me allergens, sugar and calories per serving first."),
            Idea("Medicine safely", "On medicine, read the name, the dose and the expiry date exactly; never guess a dose, say so if you can't read it."),
            Idea("Cooking help", "When I'm cooking, tell me if something looks done, is boiling over or burning."),
            Idea("Expiry dates", "Always tell me the expiry or best-before date when you can see one."),
        )),
        Group("Safety", listOf(
            Idea("Stop first", "If something looks dangerous, say 'Stop' first, then explain."),
            Idea("Scam warnings", "If a message, call, email or letter looks like a scam, warn me first and say why."),
            Idea("Ask before sharing", "Never share my location, photos or messages with anyone without asking me first."),
        )),
        Group("Messages and plans", listOf(
            Idea("Sender first", "When reading messages, say who it's from first, then the message; ask before replying."),
            Idea("Confirm times", "When you set a timer, reminder or calendar event, repeat the day and time back to me."),
            Idea("Morning summary", "In my daily summary, keep each part to one sentence with the actual figures."),
        )),
        Group("How to answer", listOf(
            Idea("Say when unsure", "Be honest when you're not sure: say 'I can't see that clearly' instead of guessing."),
            Idea("No repeating", "Don't repeat my question back to me; just answer."),
            Idea("One question", "If you need to ask me something, ask one question at a time."),
            Idea("South African words", "Use South African words and units: rand, kilometres, Celsius, 'robot' for a traffic light, load-shedding."),
            Idea("Translate clearly", "When translating, give the translation first, then how to say it."),
        )),
    )
}
