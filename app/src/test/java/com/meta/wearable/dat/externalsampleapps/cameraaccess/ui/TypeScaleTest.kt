package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

class TypeScaleTest {
    private val t = TypeScale.typography()

    @Test fun everyTextStyleOutsideDisplayUsesOneOfThreeSizes() {
        val sizes = listOf(
            t.headlineLarge, t.headlineMedium, t.headlineSmall, t.titleLarge, t.titleMedium, t.titleSmall,
            t.bodyLarge, t.bodyMedium, t.bodySmall, t.labelLarge, t.labelMedium, t.labelSmall,
        ).map { it.fontSize }.toSet()
        assertEquals(setOf(22.sp, 15.sp, 12.sp), sizes)
    }

    @Test fun stylesMapToTitleBodyAndSmall() {
        assertEquals(TypeScale.TITLE, t.headlineMedium.fontSize)
        assertEquals(FontWeight.Bold, t.titleLarge.fontWeight)
        assertEquals(TypeScale.BODY, t.bodyLarge.fontSize)
        assertEquals(TypeScale.BODY, t.labelLarge.fontSize) // buttons
        assertEquals(FontWeight.Medium, t.labelLarge.fontWeight)
        assertEquals(TypeScale.SMALL, t.bodySmall.fontSize)
        assertEquals(TypeScale.SMALL, t.labelSmall.fontSize)
    }
}
