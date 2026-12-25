package com.ogtshadow.voidwisplauncher.contacts

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract

/**
 * Intencje sekcji Kontakty. Żadna nie wymaga uprawnień: wybieranie numeru i zapis nowego kontaktu
 * robi systemowa aplikacja, launcher tylko ją otwiera.
 */
class ContactActionsRepository(context: Context) {
    private val applicationContext = context.applicationContext

    /** `ACTION_DIAL` wypełnia numer w aplikacji telefonu — nie dzwoni samo. */
    fun dial(number: String) {
        launch(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", dialableNumber(number), null)))
    }

    /** `ACTION_SENDTO smsto:` otwiera rozmowę w aplikacji SMS — nic nie wysyła samo. */
    fun message(number: String) {
        launch(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", dialableNumber(number), null)))
    }

    /** Systemowa karta kontaktu (`K4`) — `lookupUri` działa w każdej aplikacji kontaktów. */
    fun openContact(id: Long, lookupKey: String) {
        val uri = ContactsContract.Contacts.getLookupUri(id, lookupKey)
        launch(Intent(Intent.ACTION_VIEW, uri))
    }

    fun addContact(number: String?, name: String?) {
        val intent = Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI).apply {
            number?.let { putExtra(ContactsContract.Intents.Insert.PHONE, dialableNumber(it)) }
            name?.let { putExtra(ContactsContract.Intents.Insert.NAME, it) }
        }
        launch(intent)
    }

    private fun launch(intent: Intent) {
        applicationContext.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Cyfry i wiodący `+` — spacje i nawiasy z zapytania nie są częścią numeru. */
    private fun dialableNumber(number: String): String {
        val trimmed = number.trim()
        val digits = trimmed.filter { it in '0'..'9' }
        return if (trimmed.startsWith('+')) "+$digits" else digits
    }
}
