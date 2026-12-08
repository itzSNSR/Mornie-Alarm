package com.mornie.alarm.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageSignatureTest {

    @Test
    fun `identical fingerprints have zero distance`() {
        assertEquals(0, ImageSignature.distance("10101010", "10101010"))
    }

    @Test
    fun `different bits are counted`() {
        assertEquals(1, ImageSignature.distance("1010", "1000"))
        assertEquals(4, ImageSignature.distance("0000", "1111"))
    }

    @Test
    fun `mismatched fingerprints are treated as different`() {
        assertEquals(4, ImageSignature.distance("1010", ""))
        assertEquals(6, ImageSignature.distance("101010", "101"))
    }
}
