package com.drdisagree.teledrive.presentation.settings

import org.junit.Assert.assertTrue
import org.junit.Test

class CloudUpdaterTest {

    @Test
    fun `semver comparison orders newer releases higher`() {
        assertTrue(CloudUpdater.compareSemver("v2.4.0", "2.3.0") > 0)
        assertTrue(CloudUpdater.compareSemver("2.4.0", "v2.4.0") == 0)
        assertTrue(CloudUpdater.compareSemver("v2.3.0", "v2.4.0") < 0)
        assertTrue(CloudUpdater.compareSemver("v3.0.0", "2.9.9") > 0)
    }
}
