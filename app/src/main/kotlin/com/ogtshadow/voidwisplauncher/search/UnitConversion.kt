package com.ogtshadow.voidwisplauncher.search

import java.math.BigDecimal
import java.math.MathContext

/** Przeliczona wartość z symbolem jednostki docelowej. */
data class ConvertedValue(val value: BigDecimal, val unitSymbol: String)

private enum class UnitKind { LENGTH, MASS, TEMPERATURE, VOLUME, AREA, SPEED, TIME, DATA }

/**
 * @param factor ile jednostek bazowych jest w jednej tej jednostce; dla temperatury nieużywany.
 * @param aliases zapisy znormalizowane (bez polskich znaków), z odmianą — jawna lista zamiast
 *   zgadywania końcówek.
 */
private class MeasureUnit(
    val symbol: String,
    val kind: UnitKind,
    val factor: BigDecimal,
    val aliases: Set<String>
)

private fun unit(symbol: String, kind: UnitKind, factor: String, aliases: String) =
    MeasureUnit(symbol, kind, BigDecimal(factor), aliases.split(' ').toSet())

private val measureUnits = listOf(
    unit("mm", UnitKind.LENGTH, "0.001", "mm milimetr milimetry milimetrow"),
    unit("cm", UnitKind.LENGTH, "0.01", "cm centymetr centymetry centymetrow"),
    unit("m", UnitKind.LENGTH, "1", "m metr metry metrow"),
    unit("km", UnitKind.LENGTH, "1000", "km kilometr kilometry kilometrow"),
    unit("in", UnitKind.LENGTH, "0.0254", "in cal cale cali inch inches"),
    unit("ft", UnitKind.LENGTH, "0.3048", "ft stopa stopy stop feet foot"),
    unit("yd", UnitKind.LENGTH, "0.9144", "yd jard jardy jardow yard yards"),
    unit("mi", UnitKind.LENGTH, "1609.344", "mi mila mile mil miles"),
    unit("nmi", UnitKind.LENGTH, "1852", "nmi"),

    unit("mg", UnitKind.MASS, "0.000001", "mg miligram miligramy miligramow"),
    unit("g", UnitKind.MASS, "0.001", "g gram gramy gramow"),
    unit("dag", UnitKind.MASS, "0.01", "dag deko dekagram dekagramy dekagramow"),
    unit("kg", UnitKind.MASS, "1", "kg kilo kilogram kilogramy kilogramow"),
    unit("t", UnitKind.MASS, "1000", "t tona tony ton"),
    unit("oz", UnitKind.MASS, "0.028349523125", "oz uncja uncje uncji ounce ounces"),
    unit("lb", UnitKind.MASS, "0.45359237", "lb lbs funt funty funtow pound pounds"),

    unit("°C", UnitKind.TEMPERATURE, "1", "c °c celsjusz celsjusza celsius"),
    unit("°F", UnitKind.TEMPERATURE, "1", "f °f fahrenheit fahrenheita"),
    unit("K", UnitKind.TEMPERATURE, "1", "k kelwin kelwiny kelwinow kelvin"),

    unit("ml", UnitKind.VOLUME, "0.001", "ml mililitr mililitry mililitrow"),
    unit("l", UnitKind.VOLUME, "1", "l litr litry litrow"),
    unit("m³", UnitKind.VOLUME, "1000", "m3 m³"),
    unit("gal", UnitKind.VOLUME, "3.785411784", "gal galon galony galonow gallon gallons"),
    unit("fl oz", UnitKind.VOLUME, "0.0295735295625", "floz"),

    unit("cm²", UnitKind.AREA, "0.0001", "cm2 cm²"),
    unit("m²", UnitKind.AREA, "1", "m2 m²"),
    unit("a", UnitKind.AREA, "100", "a ar ary arow"),
    unit("ha", UnitKind.AREA, "10000", "ha hektar hektary hektarow"),
    unit("km²", UnitKind.AREA, "1000000", "km2 km²"),
    unit("ac", UnitKind.AREA, "4046.8564224", "ac akr akry akrow acre acres"),
    unit("ft²", UnitKind.AREA, "0.09290304", "ft2 ft² sqft"),

    unit("m/s", UnitKind.SPEED, "3.6", "m/s"),
    unit("km/h", UnitKind.SPEED, "1", "km/h kmh kph"),
    unit("mph", UnitKind.SPEED, "1.609344", "mph mi/h"),
    unit("kn", UnitKind.SPEED, "1.852", "kn wezel wezly wezlow kt"),

    unit("s", UnitKind.TIME, "1", "s sek sekunda sekundy sekund"),
    unit("min", UnitKind.TIME, "60", "min m minuta minuty minut"),
    unit("h", UnitKind.TIME, "3600", "h godz godzina godziny godzin"),
    unit("dni", UnitKind.TIME, "86400", "d dzien dni doba doby dob"),
    unit("tyg.", UnitKind.TIME, "604800", "tydzien tygodnie tygodni"),

    unit("B", UnitKind.DATA, "1", "b bajt bajty bajtow"),
    unit("kB", UnitKind.DATA, "1000", "kb kilobajt kilobajty kilobajtow"),
    unit("MB", UnitKind.DATA, "1000000", "mb megabajt megabajty megabajtow"),
    unit("GB", UnitKind.DATA, "1000000000", "gb gigabajt gigabajty gigabajtow"),
    unit("TB", UnitKind.DATA, "1000000000000", "tb terabajt terabajty terabajtow"),
    unit("KiB", UnitKind.DATA, "1024", "kib"),
    unit("MiB", UnitKind.DATA, "1048576", "mib"),
    unit("GiB", UnitKind.DATA, "1073741824", "gib"),
    unit("TiB", UnitKind.DATA, "1099511627776", "tib")
)

private val conversionPattern = Regex(
    """(-?\d[\d ]*(?:[.,]\d+)?)\s*(?:stopni\s+)?([^\s\d]\S*)\s+(?:na|w|do|to|in)\s+(?:stopnie\s+)?(\S+)"""
)
private val conversionContext = MathContext(34)
private val fahrenheitOffset = BigDecimal("32")
private val fahrenheitRatio = BigDecimal("1.8")
private val kelvinOffset = BigDecimal("273.15")

/**
 * `20 km na mile`, `180 F na C` (`O4`). `null`, gdy to nie przeliczenie albo jednostki do siebie
 * nie pasują. Wieloznaczne zapisy (`m` — metr albo minuta) rozstrzyga druga jednostka.
 *
 * @param normalizedQuery zapytanie po [SearchQuery.normalized].
 */
fun convertUnits(normalizedQuery: String): ConvertedValue? {
    val match = conversionPattern.matchEntire(normalizedQuery.removePrefix("=").trim()) ?: return null
    val (number, fromText, toText) = match.destructured
    val value = number.replace(" ", "").replace(',', '.').toBigDecimalOrNull() ?: return null
    val targets = measureUnits.filter { toText in it.aliases }
    for (from in measureUnits) {
        if (fromText !in from.aliases) continue
        val to = targets.firstOrNull { it.kind == from.kind } ?: continue
        return if (from.kind == UnitKind.TEMPERATURE) {
            convertTemperature(value, from, to)
        } else {
            // Ujemna długość czy masa nie ma sensu.
            if (value.signum() < 0) return null
            ConvertedValue(
                value.multiply(from.factor).divide(to.factor, conversionContext),
                to.symbol
            )
        }
    }
    return null
}

private fun convertTemperature(value: BigDecimal, from: MeasureUnit, to: MeasureUnit): ConvertedValue? {
    val celsius = when (from.symbol) {
        "°F" -> value.subtract(fahrenheitOffset).divide(fahrenheitRatio, conversionContext)
        "K" -> value.subtract(kelvinOffset)
        else -> value
    }
    // Poniżej zera bezwzględnego nie ma temperatury.
    if (celsius < kelvinOffset.negate()) return null
    val converted = when (to.symbol) {
        "°F" -> celsius.multiply(fahrenheitRatio).add(fahrenheitOffset)
        "K" -> celsius.add(kelvinOffset)
        else -> celsius
    }
    return ConvertedValue(converted, to.symbol)
}
