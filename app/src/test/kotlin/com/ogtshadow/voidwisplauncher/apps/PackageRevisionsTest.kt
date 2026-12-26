package com.ogtshadow.voidwisplauncher.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PackageRevisionsTest {
    private val mail = ProfilePackage("com.mail", 0)
    private val workMail = ProfilePackage("com.mail", 10)
    private val camera = ProfilePackage("com.camera", 0)

    @Test
    fun readsPackageAndProfileFromAppKey() {
        assertEquals(workMail, profilePackageOf("com.mail/com.mail.Main@10"))
        assertNull(profilePackageOf("com.mail"))
        assertNull(profilePackageOf("com.mail/com.mail.Main@work"))
    }

    @Test
    fun findsChangesEvenWhenSnapshotsWereSkipped() {
        val first = emptyMap<ProfilePackage, Int>().withChanged(listOf(mail))
        val last = first.withChanged(listOf(camera)).withChanged(listOf(workMail, camera))

        assertEquals(setOf(workMail, camera), changedPackages(first, last))
        assertEquals(emptySet<ProfilePackage>(), changedPackages(last, last))
    }

    @Test
    fun repeatedChangeOfOnePackageIsNoticed() {
        val first = emptyMap<ProfilePackage, Int>().withChanged(listOf(mail))

        assertEquals(setOf(mail), changedPackages(first, first.withChanged(listOf(mail))))
    }

    @Test
    fun selectsAllActivitiesOfChangedPackageInItsProfileOnly() {
        val keys = listOf(
            "com.mail/com.mail.Main@0",
            "com.mail/com.mail.Compose@0",
            "com.mail/com.mail.Main@10",
            "com.mailbox/com.mailbox.Main@0"
        )

        assertEquals(setOf(keys[0], keys[1]), appKeysOf(keys, setOf(mail)))
        assertEquals(emptySet<String>(), appKeysOf(keys, emptySet()))
    }
}
