package com.ogtshadow.voidwisplauncher.contacts

/**
 * Numer kontaktu czytany w chwili akcji z menu przytrzymania (`K5`, `D6`) — nie trzymany
 * w pamięci podręcznej paska.
 *
 * @param typeLabel systemowa nazwa typu („Komórka”, „Dom”…); `null`, gdy system jej nie zna.
 * @param superPrimary numer ustawiony w aplikacji kontaktów jako domyślny.
 */
data class ContactPhone(
    val number: String,
    val typeLabel: String?,
    val superPrimary: Boolean
)

/**
 * Numery do wyboru: domyślny pierwszy, potem w kolejności z systemu; ten sam numer zapisany
 * w kilku formatach (`600 100 200`, `+48600100200`) pokazany raz, w pierwszej napotkanej postaci.
 */
fun orderedContactPhones(phones: List<ContactPhone>): List<ContactPhone> =
    phones
        .filter { phoneDigitsOf(it.number).isNotEmpty() }
        .sortedByDescending(ContactPhone::superPrimary)
        .distinctBy { phoneDigitsOf(it.number) }

/** Co zrobić po wybraniu „Zadzwoń” albo „SMS”. */
sealed interface ContactNumberStep {
    /** Jeden numer — akcja od razu. */
    data class Direct(val phone: ContactPhone) : ContactNumberStep

    /** Kilka numerów — lista w tym samym menu, domyślny pierwszy. */
    data class Choose(val phones: List<ContactPhone>) : ContactNumberStep

    /** Brak numeru (np. usunięty w międzyczasie) — zostaje karta kontaktu. */
    data object None : ContactNumberStep
}

fun contactNumberStep(phones: List<ContactPhone>): ContactNumberStep {
    val ordered = orderedContactPhones(phones)
    return when (ordered.size) {
        0 -> ContactNumberStep.None
        1 -> ContactNumberStep.Direct(ordered.single())
        else -> ContactNumberStep.Choose(ordered)
    }
}
