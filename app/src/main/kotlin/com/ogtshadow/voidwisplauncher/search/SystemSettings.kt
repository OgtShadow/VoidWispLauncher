package com.ogtshadow.voidwisplauncher.search

import android.content.Intent
import android.provider.Settings
import com.ogtshadow.voidwisplauncher.R

/**
 * Ekran ustawień Androida, do którego można dojść z paska (`B2`). Launcher tylko go otwiera.
 *
 * @param action intencja ekranu; każda musi być też w `<queries>` manifestu, inaczej system może
 *   ukryć przed nami ekran, który istnieje (pilnuje tego test).
 * @param keywords hasła już znormalizowane (bez polskich znaków, małymi literami).
 */
enum class SystemSettingId(
    val labelResource: Int,
    val action: String,
    val keywords: List<String>
) {
    WIFI(
        R.string.system_setting_wifi,
        Settings.ACTION_WIFI_SETTINGS,
        listOf("wifi", "wi-fi", "siec bezprzewodowa", "internet")
    ),
    BLUETOOTH(
        R.string.system_setting_bluetooth,
        Settings.ACTION_BLUETOOTH_SETTINGS,
        listOf("bluetooth", "parowanie urzadzen")
    ),
    NETWORK(
        R.string.system_setting_network,
        Settings.ACTION_WIRELESS_SETTINGS,
        listOf("siec i internet", "hotspot", "router wifi", "polaczenia", "tethering", "network")
    ),
    AIRPLANE_MODE(
        R.string.system_setting_airplane_mode,
        Settings.ACTION_AIRPLANE_MODE_SETTINGS,
        listOf("tryb samolotowy", "airplane mode")
    ),
    SIM_CARDS(
        R.string.system_setting_sim_cards,
        Settings.ACTION_MANAGE_ALL_SIM_PROFILES_SETTINGS,
        listOf("karty sim", "esim", "operator")
    ),
    DATA_USAGE(
        R.string.system_setting_data_usage,
        Settings.ACTION_DATA_USAGE_SETTINGS,
        listOf("uzycie danych", "transfer danych", "dane komorkowe", "data usage")
    ),
    ROAMING(
        R.string.system_setting_roaming,
        Settings.ACTION_DATA_ROAMING_SETTINGS,
        listOf("roaming")
    ),
    VPN(
        R.string.system_setting_vpn,
        Settings.ACTION_VPN_SETTINGS,
        listOf("vpn")
    ),
    NFC(
        R.string.system_setting_nfc,
        Settings.ACTION_NFC_SETTINGS,
        listOf("nfc", "platnosci zblizeniowe")
    ),
    CAST(
        R.string.system_setting_cast,
        Settings.ACTION_CAST_SETTINGS,
        listOf("przesylanie ekranu", "chromecast", "cast", "telewizor")
    ),
    DISPLAY(
        R.string.system_setting_display,
        Settings.ACTION_DISPLAY_SETTINGS,
        listOf("ekran", "wyswietlacz", "jasnosc", "ciemny motyw", "tryb ciemny", "rozmiar czcionki", "wygaszanie", "display")
    ),
    NIGHT_LIGHT(
        R.string.system_setting_night_light,
        Settings.ACTION_NIGHT_DISPLAY_SETTINGS,
        listOf("podswietlenie nocne", "tryb nocny", "swiatlo niebieskie", "night light")
    ),
    AUTO_ROTATE(
        R.string.system_setting_auto_rotate,
        Settings.ACTION_AUTO_ROTATE_SETTINGS,
        listOf("autoobracanie", "obracanie ekranu", "orientacja", "rotation")
    ),
    SOUND(
        R.string.system_setting_sound,
        Settings.ACTION_SOUND_SETTINGS,
        listOf("dzwiek", "glosnosc", "dzwonek", "wibracje", "sound", "volume")
    ),
    DO_NOT_DISTURB(
        R.string.system_setting_do_not_disturb,
        Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS,
        listOf("nie przeszkadzac", "do not disturb", "dnd")
    ),
    BATTERY(
        R.string.system_setting_battery,
        Intent.ACTION_POWER_USAGE_SUMMARY,
        listOf("bateria", "akumulator", "zuzycie baterii", "battery")
    ),
    BATTERY_SAVER(
        R.string.system_setting_battery_saver,
        Settings.ACTION_BATTERY_SAVER_SETTINGS,
        listOf("oszczedzanie baterii", "oszczedzanie energii", "battery saver")
    ),
    STORAGE(
        R.string.system_setting_storage,
        Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
        listOf("pamiec telefonu", "wolne miejsce", "storage")
    ),
    ALL_APPS(
        R.string.system_setting_all_apps,
        Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS,
        listOf("wszystkie aplikacje", "odinstaluj", "zainstalowane", "apps")
    ),
    DEFAULT_APPS(
        R.string.system_setting_default_apps,
        Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
        listOf("aplikacje domyslne", "domyslna przegladarka", "default apps")
    ),
    /** Stała istnieje dopiero od Androida 13; na starszych ekran nie przejdzie sprawdzenia. */
    NOTIFICATIONS(
        R.string.system_setting_notifications,
        "android.settings.ALL_APPS_NOTIFICATION_SETTINGS",
        listOf("powiadomienia aplikacji", "notifications")
    ),
    LOCATION(
        R.string.system_setting_location,
        Settings.ACTION_LOCATION_SOURCE_SETTINGS,
        listOf("lokalizacja", "gps", "location")
    ),
    SECURITY(
        R.string.system_setting_security,
        Settings.ACTION_SECURITY_SETTINGS,
        listOf("zabezpieczenia", "bezpieczenstwo", "blokada ekranu", "odcisk palca", "haslo", "pin", "security")
    ),
    ACCESSIBILITY(
        R.string.system_setting_accessibility,
        Settings.ACTION_ACCESSIBILITY_SETTINGS,
        listOf("ulatwienia dostepu", "dostepnosc", "powiekszenie", "accessibility")
    ),
    DATE_TIME(
        R.string.system_setting_date_time,
        Settings.ACTION_DATE_SETTINGS,
        listOf("data i godzina", "czas", "strefa czasowa", "date")
    ),
    LANGUAGE(
        R.string.system_setting_language,
        Settings.ACTION_LOCALE_SETTINGS,
        listOf("jezyk", "language")
    ),
    KEYBOARD(
        R.string.system_setting_keyboard,
        Settings.ACTION_INPUT_METHOD_SETTINGS,
        listOf("klawiatura", "metoda wprowadzania", "keyboard")
    ),
    ABOUT_PHONE(
        R.string.system_setting_about_phone,
        Settings.ACTION_DEVICE_INFO_SETTINGS,
        listOf("informacje o telefonie", "o telefonie", "model", "wersja androida", "imei", "about phone")
    )
}

/** Krótsze zapytania pasowałyby do zbyt wielu ekranów; najkrótsze hasła mają trzy litery. */
private const val MIN_SYSTEM_SETTING_QUERY_LENGTH = 3

/**
 * Ustawienia pasujące do zapytania, od najlepszego dopasowania.
 *
 * @param onlyLauncher tryb `>`: wystarczy jedna litera, a bez tekstu widać wszystkie.
 */
fun systemSettingsMatching(
    normalizedQuery: String,
    onlyLauncher: Boolean = false
): List<SystemSettingId> {
    if (onlyLauncher && normalizedQuery.isEmpty()) return SystemSettingId.entries
    if (!onlyLauncher && normalizedQuery.length < MIN_SYSTEM_SETTING_QUERY_LENGTH) return emptyList()
    return SystemSettingId.entries.matchingKeywords(normalizedQuery, SystemSettingId::keywords)
}
