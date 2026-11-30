package com.meta.wearable.dat.externalsampleapps.cameraaccess.chat

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoSizeTest {
    private fun px(q: String, saver: Boolean = false) = PhotoSize.maxPx(q, saver)

    @Test fun readingKeepsFullSize() {
        listOf(
            "read this for me", "what does this label say", "how much is this", "what's the expiry date on this",
            "is this message a scam", "count the money in my hand", "what are the ingredients", "what's written here",
            "what number is on that bus", "read the menu", "what's the dose on this medicine",
        ).forEach { assertEquals(it, PhotoSize.READ_PX, px(it)) }
    }

    @Test fun readingKeepsFullSizeWithDataSaver() = assertEquals(PhotoSize.READ_PX, px("read this letter", saver = true))

    @Test fun simpleLooksAreSmaller() {
        listOf("what is this", "who is that", "describe what you see", "what colour is this shirt", "what am I holding")
            .forEach { assertEquals(it, PhotoSize.LOOK_PX, px(it)) }
    }

    @Test fun dataSaverShrinksSimpleLooks() = assertEquals(PhotoSize.LOOK_SAVER_PX, px("what is this", saver = true))
}
