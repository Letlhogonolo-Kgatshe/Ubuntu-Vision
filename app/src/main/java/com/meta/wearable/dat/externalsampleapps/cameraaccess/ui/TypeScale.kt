package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * One type scale for the whole app (owner-approved consistency fixes, 29 Nov): three sizes, weight for emphasis.
 *
 * - Title, 22 bold: page titles (headline*, titleLarge).
 * - Body, 15: everything you read or tap (titleMedium, titleSmall, bodyLarge, bodyMedium, labelLarge). Medium weight
 *   for row titles and buttons, regular for paragraphs and fields.
 * - Small, 12: descriptions, hints, counters, section labels (bodySmall, labelMedium, labelSmall).
 *
 * Sizes are sp, so the phone's font size and the app's Text size setting still scale them. Display styles (the
 * trolley total, the timer) are left at Material's sizes.
 */
object TypeScale {
    val TITLE = 22.sp
    val BODY = 15.sp
    val SMALL = 12.sp

    /** Section labels are Small, bold, in capitals with this letter spacing. */
    val LABEL_SPACING = 1.sp

    fun typography(base: Typography = Typography()): Typography {
        fun TextStyle.title() = copy(fontSize = TITLE, lineHeight = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp)
        fun TextStyle.body(w: FontWeight) = copy(fontSize = BODY, lineHeight = 22.sp, fontWeight = w, letterSpacing = 0.sp)
        fun TextStyle.small(w: FontWeight) = copy(fontSize = SMALL, lineHeight = 16.sp, fontWeight = w, letterSpacing = 0.sp)
        return base.copy(
            headlineLarge = base.headlineLarge.title(), headlineMedium = base.headlineMedium.title(), headlineSmall = base.headlineSmall.title(),
            titleLarge = base.titleLarge.title(),
            titleMedium = base.titleMedium.body(FontWeight.Medium), titleSmall = base.titleSmall.body(FontWeight.Medium),
            bodyLarge = base.bodyLarge.body(FontWeight.Normal), bodyMedium = base.bodyMedium.body(FontWeight.Normal),
            labelLarge = base.labelLarge.body(FontWeight.Medium),
            bodySmall = base.bodySmall.small(FontWeight.Normal),
            labelMedium = base.labelMedium.small(FontWeight.Medium), labelSmall = base.labelSmall.small(FontWeight.Medium),
        )
    }
}
