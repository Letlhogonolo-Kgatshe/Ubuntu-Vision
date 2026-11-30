package com.meta.wearable.dat.externalsampleapps.cameraaccess.chat

import android.graphics.Bitmap

/**
 * How big a photo the AI needs for a question. Reading print (labels, prices, letters, money) keeps the full 1024 px;
 * just seeing what's there ("what is this?", "who's that?") is answered as well from 768 px, which Claude bills at
 * ~45% fewer image tokens and Gemini at half (one 768 px tile instead of two), and uploads ~45% less data.
 * Data saver takes simple looks down to 512 px, the same as Gemini Live's video frames with the saver on.
 */
object PhotoSize {
    const val READ_PX = 1024
    const val LOOK_PX = 768
    const val LOOK_SAVER_PX = 512

    private val READING = Regex(
        "\\b(read|reading|text|says?|said|written|writing|words?|letters?|labels?|signs?|signboard|prices?|costs?|how much|" +
            "numbers?|digits?|date|expiry|expires?|best before|ingredients?|nutrition|menu|documents?|pages?|forms?|" +
            "receipts?|bills?|invoices?|slips?|cards?|screens?|display|notes?|money|rands?|banknotes?|coins?|change|" +
            "medicines?|pills?|dose|dosage|instructions|recipe|timetable|schedule|address|names?|spell|print|" +
            "barcodes?|qr|code|scam|sms|message|meter|electricity|prepaid|plate|registration|brand|model)\\b",
        RegexOption.IGNORE_CASE,
    )

    /** Longest side, in pixels, for a photo sent with [question]. */
    fun maxPx(question: String, dataSaver: Boolean): Int = when {
        READING.containsMatchIn(question) -> READ_PX
        dataSaver -> LOOK_SAVER_PX
        else -> LOOK_PX
    }

    /** [bitmap] with its longest side at most [maxPx] (the same bitmap if it's already that small). */
    fun fit(bitmap: Bitmap, maxPx: Int): Bitmap {
        if (bitmap.width <= maxPx && bitmap.height <= maxPx) return bitmap
        val s = maxPx.toFloat() / maxOf(bitmap.width, bitmap.height)
        return Bitmap.createScaledBitmap(bitmap, (bitmap.width * s).toInt().coerceAtLeast(1), (bitmap.height * s).toInt().coerceAtLeast(1), true)
    }
}
