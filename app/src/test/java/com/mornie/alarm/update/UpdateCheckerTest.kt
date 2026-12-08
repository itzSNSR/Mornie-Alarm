package com.mornie.alarm.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun `newer semantic versions are accepted`() {
        assertTrue(UpdateChecker.isNewer("v0.2.0", "0.1.0"))
        assertTrue(UpdateChecker.isNewer("0.1.10", "0.1.9"))
        assertTrue(UpdateChecker.isNewer("1.0.0", "0.99.99"))
    }

    @Test
    fun `equal and older versions are rejected`() {
        assertFalse(UpdateChecker.isNewer("0.1.0", "0.1.0"))
        assertFalse(UpdateChecker.isNewer("v0.1.0", "0.2.0"))
        assertFalse(UpdateChecker.isNewer("0.1.0-beta", "0.1.0"))
    }

    @Test
    fun `release tags with suffixes compare by their numeric core`() {
        assertTrue(UpdateChecker.isNewer("v1.2.0-beta", "1.1.9"))
        assertFalse(UpdateChecker.isNewer("1.2.0+build.7", "1.2.0"))
    }
}
