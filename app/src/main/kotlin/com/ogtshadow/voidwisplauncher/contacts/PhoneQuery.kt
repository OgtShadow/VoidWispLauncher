package com.ogtshadow.voidwisplauncher.contacts

/**
 * Zapytanie, które wygląda na numer telefonu (`K11`, `K13`).
 *
 * @param digits same cyfry, bez prefiksu kraju — do porównań.
 * @param display tekst tak, jak go wpisano — do wyświetlenia i do przekazania aplikacji telefonu.
 */
data class PhoneQuery(
    val digits: String,
    val display: String
)

/** Mniej cyfr to raczej początek czegoś innego niż numer. */
const val MIN_PHONE_QUERY_DIGITS = 3

/**
 * Prefiks kraju zdejmowany przy porównaniu, żeby `+48 600 100 200` i `600 100 200` były tym samym
 * numerem. Launcher jest polski; numery z innych krajów porównują się z prefiksem, co też działa,
 * dopóki zapisano je w tej samej postaci.
 */
private const val HOME_COUNTRY_CODE = "48"

/** Najkrótszy numer, z którego zdejmujemy prefiks kraju — polski numer ma 9 cyfr. */
private const val NATIONAL_NUMBER_LENGTH = 9

/**
 * Cyfry, spacje, myślniki i nawiasy, z opcjonalnym `+` na początku. Celowo bez `.`, `/`, `*`
 * i `+` w środku: `2+2`, `1920/16` i `1.5` zostają dla kalkulatora (`B3`).
 */
private val phoneQueryPattern = Regex("""^\+?[0-9 ()\-]+$""")

/** Same cyfry numeru, bez prefiksu kraju (`+48`, `0048`). */
fun phoneDigitsOf(text: String): String {
    val digits = text.filter { it in '0'..'9' }
    val hasPlus = text.trimStart().startsWith('+')
    return when {
        digits.startsWith("00$HOME_COUNTRY_CODE") &&
            digits.length >= NATIONAL_NUMBER_LENGTH + 4 -> digits.drop(4)
        hasPlus && digits.startsWith(HOME_COUNTRY_CODE) &&
            digits.length >= NATIONAL_NUMBER_LENGTH + 2 -> digits.drop(2)
        else -> digits
    }
}

/** `null`, gdy zapytanie nie wygląda na numer albo ma za mało cyfr. */
fun phoneQueryOf(raw: String): PhoneQuery? {
    val trimmed = raw.trim()
    if (!phoneQueryPattern.matches(trimmed)) return null
    val digits = phoneDigitsOf(trimmed)
    if (digits.length < MIN_PHONE_QUERY_DIGITS) return null
    return PhoneQuery(digits = digits, display = trimmed)
}

/** Poziomy dopasowania numeru: numer zaczyna się od cyfr zapytania → zawiera je. */
private const val NUMBER_PREFIX_TIER = 0
private const val NUMBER_CONTAINS_TIER = 1

/** Kontakty, których któryś numer pasuje do zapytania (`K13`). */
fun filterContactsByNumber(
    contacts: List<ContactEntry>,
    phoneQuery: PhoneQuery,
    limit: Int = CONTACT_RESULT_LIMIT
): List<ContactEntry> = rankContacts(contacts, limit) { contact ->
    when {
        contact.phoneDigits.any { it.startsWith(phoneQuery.digits) } -> NUMBER_PREFIX_TIER
        contact.phoneDigits.any { it.contains(phoneQuery.digits) } -> NUMBER_CONTAINS_TIER
        else -> null
    }
}

/** Wiersze akcji pod zapytaniem-numerem (`K11`), w kolejności wyświetlania. */
enum class NumberActionId {
    DIAL,
    ADD_CONTACT
}

/**
 * „Zadzwoń" zawsze; „Dodaj kontakt" tylko wtedy, gdy żaden kontakt nie ma dokładnie tego numeru —
 * inaczej pasek proponowałby duplikat.
 *
 * @param contacts wszystkie znane kontakty (nie tylko te po limicie wyników).
 */
fun numberActionsFor(phoneQuery: PhoneQuery, contacts: List<ContactEntry>): List<NumberActionId> {
    val alreadySaved = contacts.any { contact -> phoneQuery.digits in contact.phoneDigits }
    return if (alreadySaved) {
        listOf(NumberActionId.DIAL)
    } else {
        listOf(NumberActionId.DIAL, NumberActionId.ADD_CONTACT)
    }
}
