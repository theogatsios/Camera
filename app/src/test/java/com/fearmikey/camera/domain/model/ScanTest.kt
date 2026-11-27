package com.fearmikey.camera.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanTest {

    @Test
    fun pageSizeUsesTheLongerOppositeEdges() {
        // A trapezoid: top edge shorter than the bottom (page tilted away), on a 1000 x 1000 image.
        val c = floatArrayOf(0.3f, 0.2f, 0.7f, 0.2f, 0.8f, 0.9f, 0.2f, 0.9f)
        val (w, h) = DocumentQuad.pageSize(c, 1000, 1000)
        assertEquals(600, w) // bottom edge
        assertEquals(707, h) // slanted sides, ~sqrt(100^2 + 700^2)
    }

    @Test
    fun pageSizeRespectsThePixelBudget() {
        val (w, h) = DocumentQuad.pageSize(DocumentQuad.DEFAULT, 4000, 3000, maxPixels = 1_000_000)
        assertTrue(w.toLong() * h <= 1_000_000)
        assertEquals(4f / 3f, w.toFloat() / h, 0.01f)
    }

    @Test
    fun convexOutlinesAreValid() {
        assertTrue(DocumentQuad.isValid(DocumentQuad.DEFAULT))
        assertTrue(DocumentQuad.isValid(floatArrayOf(0.3f, 0.2f, 0.7f, 0.2f, 0.8f, 0.9f, 0.2f, 0.9f), 4000, 3000))
    }

    @Test
    fun foldedOrCollapsedOutlinesAreNot() {
        // Top-right dragged past bottom-right: the outline crosses itself.
        assertFalse(DocumentQuad.isValid(floatArrayOf(0.1f, 0.1f, 0.9f, 0.95f, 0.9f, 0.9f, 0.1f, 0.9f)))
        // Concave: one corner pushed inside.
        assertFalse(DocumentQuad.isValid(floatArrayOf(0.1f, 0.1f, 0.5f, 0.5f, 0.9f, 0.9f, 0.1f, 0.9f)))
        // Tiny.
        assertFalse(DocumentQuad.isValid(floatArrayOf(0.5f, 0.5f, 0.51f, 0.5f, 0.51f, 0.51f, 0.5f, 0.51f)))
    }

    @Test
    fun area() {
        assertEquals(0.84f * 0.84f, DocumentQuad.area(DocumentQuad.DEFAULT), 1e-4f)
    }

    @Test
    fun filtersMatchNativeModes() {
        assertEquals(0, ScanFilter.ORIGINAL.nativeMode)
        assertEquals(1, ScanFilter.AUTO.nativeMode)
        assertEquals(2, ScanFilter.GRAYSCALE.nativeMode)
        assertEquals(3, ScanFilter.BLACK_WHITE.nativeMode)
    }
}
