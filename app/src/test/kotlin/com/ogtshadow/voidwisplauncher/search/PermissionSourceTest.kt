package com.ogtshadow.voidwisplauncher.search

import org.junit.Assert.assertEquals
import org.junit.Test

class PermissionSourceTest {
    @Test
    fun enabledToggleAlwaysDisables() {
        PermissionDenial.entries.forEach { denial ->
            listOf(true, false).forEach { granted ->
                assertEquals(
                    SourceToggleAction.DISABLE,
                    SourceState(enabled = true, permissionGranted = granted, denial = denial).toggleAction
                )
            }
        }
    }

    @Test
    fun grantedPermissionEnablesWithoutAsking() {
        assertEquals(SourceToggleAction.ENABLE, SourceState(permissionGranted = true).toggleAction)
    }

    @Test
    fun missingPermissionIsRequestedUntilSystemStopsAsking() {
        assertEquals(SourceToggleAction.REQUEST_PERMISSION, SourceState().toggleAction)
        assertEquals(
            SourceToggleAction.REQUEST_PERMISSION,
            SourceState(denial = PermissionDenial.DENIED).toggleAction
        )
        assertEquals(
            SourceToggleAction.OPEN_APP_SETTINGS,
            SourceState(denial = PermissionDenial.PERMANENTLY_DENIED).toggleAction
        )
    }

    @Test
    fun denialFollowsRationale() {
        fun denialAfter(granted: Boolean, shouldShowRationale: Boolean) =
            SourceState().afterRequest(granted, shouldShowRationale).denial

        assertEquals(PermissionDenial.NONE, denialAfter(granted = true, shouldShowRationale = false))
        assertEquals(PermissionDenial.DENIED, denialAfter(granted = false, shouldShowRationale = true))
        assertEquals(
            PermissionDenial.PERMANENTLY_DENIED,
            denialAfter(granted = false, shouldShowRationale = false)
        )
    }

    @Test
    fun checkedPermissionClearsDenialOnlyWhenGranted() {
        val denied = SourceState(denial = PermissionDenial.PERMANENTLY_DENIED)

        assertEquals(denied, denied.withPermission(granted = false))
        assertEquals(SourceState(permissionGranted = true), denied.withPermission(granted = true))
    }

    @Test
    fun statusCombinesToggleAndPermission() {
        assertEquals(SourceStatus.OFF, SourceState(permissionGranted = true).status)
        assertEquals(SourceStatus.OFF, SourceState().status)
        assertEquals(
            SourceStatus.ACTIVE,
            SourceState(enabled = true, permissionGranted = true).status
        )
        assertEquals(SourceStatus.NEEDS_PERMISSION, SourceState(enabled = true).status)
    }
}
