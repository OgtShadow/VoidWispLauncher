package com.ogtshadow.voidwisplauncher.contacts

import org.junit.Assert.assertEquals
import org.junit.Test

class ContactsSettingTest {
    @Test
    fun enabledToggleAlwaysDisables() {
        ContactsPermissionDenial.entries.forEach { denial ->
            listOf(true, false).forEach { granted ->
                assertEquals(
                    ContactsToggleAction.DISABLE,
                    contactsToggleAction(enabled = true, permissionGranted = granted, denial = denial)
                )
            }
        }
    }

    @Test
    fun grantedPermissionEnablesWithoutAsking() {
        assertEquals(
            ContactsToggleAction.ENABLE,
            contactsToggleAction(
                enabled = false,
                permissionGranted = true,
                denial = ContactsPermissionDenial.NONE
            )
        )
    }

    @Test
    fun missingPermissionIsRequestedUntilSystemStopsAsking() {
        assertEquals(
            ContactsToggleAction.REQUEST_PERMISSION,
            contactsToggleAction(false, false, ContactsPermissionDenial.NONE)
        )
        assertEquals(
            ContactsToggleAction.REQUEST_PERMISSION,
            contactsToggleAction(false, false, ContactsPermissionDenial.DENIED)
        )
        assertEquals(
            ContactsToggleAction.OPEN_APP_SETTINGS,
            contactsToggleAction(false, false, ContactsPermissionDenial.PERMANENTLY_DENIED)
        )
    }

    @Test
    fun denialFollowsRationale() {
        assertEquals(
            ContactsPermissionDenial.NONE,
            contactsPermissionDenialAfterRequest(granted = true, shouldShowRationale = false)
        )
        assertEquals(
            ContactsPermissionDenial.DENIED,
            contactsPermissionDenialAfterRequest(granted = false, shouldShowRationale = true)
        )
        assertEquals(
            ContactsPermissionDenial.PERMANENTLY_DENIED,
            contactsPermissionDenialAfterRequest(granted = false, shouldShowRationale = false)
        )
    }
}
