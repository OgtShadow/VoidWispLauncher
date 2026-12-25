package com.ogtshadow.voidwisplauncher.contacts

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Kontakty dla paska wyszukiwania (docs/CONTACTS_PLAN.md, `D1`, `K8`): cała książka adresowa
 * w pamięci procesu, przeładowywana po zmianach. Nic nie trafia na dysk ani do logów — logujemy
 * tylko liczności.
 *
 * Czyta wyłącznie, gdy [setActive] dostało `true` (przełącznik włączony i zgoda jest); wyłączenie
 * czyści pamięć i wyrejestrowuje obserwatora.
 */
class ContactsRepository(context: Context) {
    private val contentResolver = context.applicationContext.contentResolver
    private val resources = context.applicationContext.resources
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _contacts = MutableStateFlow<List<ContactEntry>>(emptyList())
    val contacts: StateFlow<List<ContactEntry>> = _contacts.asStateFlow()

    @Volatile
    private var active = false
    private var reloadJob: Job? = null
    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            // Synchronizacja konta potrafi wysłać serię zmian — przeładowujemy raz, po ciszy.
            scheduleReload(RELOAD_DEBOUNCE_MILLIS)
        }
    }

    /** Wołane z wątku głównego przy każdej zmianie przełącznika albo zgody. */
    fun setActive(isActive: Boolean) {
        if (isActive == active) return
        active = isActive
        if (isActive) {
            contentResolver.registerContentObserver(
                ContactsContract.Contacts.CONTENT_URI,
                true,
                observer
            )
            scheduleReload(delayMillis = 0)
        } else {
            contentResolver.unregisterContentObserver(observer)
            reloadJob?.cancel()
            _contacts.value = emptyList()
        }
    }

    fun close() {
        setActive(false)
        scope.cancel()
    }

    private fun scheduleReload(delayMillis: Long) {
        reloadJob?.cancel()
        reloadJob = scope.launch {
            delay(delayMillis)
            val loaded = try {
                load()
            } catch (exception: SecurityException) {
                // Zgodę odebrano między sprawdzeniem a odczytem; onResume wyłączy wyszukiwanie.
                Log.w(TAG, "Contacts permission missing while loading", exception)
                emptyList()
            }
            ensureActive()
            if (active) _contacts.value = loaded
        }
    }

    private suspend fun load(): List<ContactEntry> {
        val phones = loadPhoneNumbers()
        val contacts = mutableListOf<ContactEntry>()
        contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            CONTACT_PROJECTION,
            "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} IS NOT NULL",
            null,
            null
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID)
            val lookupColumn = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.LOOKUP_KEY)
            val nameColumn = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
            val starredColumn = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.STARRED)
            while (cursor.moveToNext()) {
                currentCoroutineContext().ensureActive()
                val id = cursor.getLong(idColumn)
                val lookupKey = cursor.getString(lookupColumn) ?: continue
                val name = cursor.getString(nameColumn)?.takeIf(String::isNotBlank) ?: continue
                contacts += ContactEntry.of(
                    id = id,
                    lookupKey = lookupKey,
                    displayName = name,
                    starred = cursor.getInt(starredColumn) != 0,
                    phoneNumbers = phones[id].orEmpty()
                )
            }
        }
        Log.d(TAG, "Loaded ${contacts.size} contacts")
        return contacts
    }

    /**
     * Numery jednego kontaktu z typem — do menu „Zadzwoń”/„SMS” (`D6`), czytane w chwili akcji.
     * Pusta lista bez zgody albo gdy kontakt zniknął.
     */
    suspend fun phoneNumbers(contactId: Long): List<ContactPhone> = withContext(Dispatchers.IO) {
        val phones = mutableListOf<ContactPhone>()
        try {
            contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                PHONE_DETAILS_PROJECTION,
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                arrayOf(contactId.toString()),
                null
            )?.use { cursor ->
                val numberColumn = cursor.getColumnIndexOrThrow(
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                )
                val typeColumn = cursor.getColumnIndexOrThrow(
                    ContactsContract.CommonDataKinds.Phone.TYPE
                )
                val labelColumn = cursor.getColumnIndexOrThrow(
                    ContactsContract.CommonDataKinds.Phone.LABEL
                )
                val primaryColumn = cursor.getColumnIndexOrThrow(
                    ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY
                )
                while (cursor.moveToNext()) {
                    val number = cursor.getString(numberColumn) ?: continue
                    val typeLabel = ContactsContract.CommonDataKinds.Phone.getTypeLabel(
                        resources,
                        cursor.getInt(typeColumn),
                        cursor.getString(labelColumn)
                    ).toString().takeIf(String::isNotBlank)
                    phones += ContactPhone(
                        number = number,
                        typeLabel = typeLabel,
                        superPrimary = cursor.getInt(primaryColumn) != 0
                    )
                }
            }
        } catch (exception: SecurityException) {
            Log.w(TAG, "Contacts permission missing while reading numbers", exception)
        }
        phones
    }

    private fun loadPhoneNumbers(): Map<Long, List<String>> {
        val phones = mutableMapOf<Long, MutableList<String>>()
        contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            PHONE_PROJECTION,
            null,
            null,
            null
        )?.use { cursor ->
            val contactColumn = cursor.getColumnIndexOrThrow(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID
            )
            val numberColumn = cursor.getColumnIndexOrThrow(
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            while (cursor.moveToNext()) {
                val number = cursor.getString(numberColumn) ?: continue
                phones.getOrPut(cursor.getLong(contactColumn)) { mutableListOf() } += number
            }
        }
        return phones
    }

    private companion object {
        const val TAG = "ContactsRepository"
        const val RELOAD_DEBOUNCE_MILLIS = 500L

        val CONTACT_PROJECTION = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.LOOKUP_KEY,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.Contacts.STARRED
        )
        val PHONE_PROJECTION = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val PHONE_DETAILS_PROJECTION = arrayOf(
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.TYPE,
            ContactsContract.CommonDataKinds.Phone.LABEL,
            ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY
        )
    }
}
