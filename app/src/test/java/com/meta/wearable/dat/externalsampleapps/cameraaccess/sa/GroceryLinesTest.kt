package com.meta.wearable.dat.externalsampleapps.cameraaccess.sa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GroceryLinesTest {
    private val bread = Grocery.Item("Brown bread", 1999)
    private val milk = Grocery.Item("Milk 2 L", 3389)

    @Test fun sameItemsShareALine() {
        val lines = Grocery.lines(listOf(milk, bread, bread))
        assertEquals(listOf("Milk 2 L", "Brown bread"), lines.map { it.name })
        assertEquals(2, lines[1].qty)
        assertEquals(3998L, lines[1].total)
    }

    @Test fun budgetLeftOrOver() {
        assertEquals("R87.15 left", Grocery.budgetLine(41285, 50000))
        assertEquals("R12.40 over budget", Grocery.budgetLine(51240, 50000))
        assertNull(Grocery.budgetLine(41285, 0))
    }

    @Test fun removesOneOfALine() {
        val left = Grocery.removeOne(listOf(milk, bread, bread), Grocery.Line("Brown bread", 1999, 2))
        assertEquals(listOf(milk, bread), left)
    }
}
