package com.ogtshadow.voidwisplauncher.apps

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppRefreshPolicyTest {
    @Test
    fun skipsRefreshWhenNothingChangedTheSameDay() {
        assertFalse(
            shouldRefreshAppsOnResume(
                isLoading = false,
                knownUsageAccess = true,
                currentUsageAccess = true,
                lastRefreshDay = 100,
                today = 100
            )
        )
    }

    @Test
    fun refreshesWhenUsageAccessChanged() {
        assertTrue(shouldRefreshAppsOnResume(false, false, true, 100, 100))
        assertTrue(shouldRefreshAppsOnResume(false, true, false, 100, 100))
    }

    @Test
    fun refreshesOnNewUtcDay() {
        assertTrue(shouldRefreshAppsOnResume(false, true, true, 100, 101))
    }

    @Test
    fun retriesWhenNoLoadHasSucceeded() {
        assertTrue(shouldRefreshAppsOnResume(false, false, false, null, 100))
    }

    @Test
    fun neverInterruptsALoadInProgress() {
        assertFalse(shouldRefreshAppsOnResume(true, false, true, null, 101))
    }
}
