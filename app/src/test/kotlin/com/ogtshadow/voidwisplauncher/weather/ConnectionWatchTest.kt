package com.ogtshadow.voidwisplauncher.weather

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionWatchTest {
    @Test
    fun reportsOnlyTheMomentInternetReturns() {
        val watch = ConnectionWatch(online = false)

        assertFalse(watch.update(isOnline = false))
        assertTrue(watch.update(isOnline = true))
        assertFalse(watch.update(isOnline = true))
        assertFalse(watch.update(isOnline = false))
        assertTrue(watch.update(isOnline = true))
    }

    @Test
    fun firstReportOfWorkingInternetIsNotAReturn() {
        assertFalse(ConnectionWatch(online = true).update(isOnline = true))
    }
}
