package com.ogtshadow.voidwisplauncher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UnitConversionTest {
    private fun convert(raw: String): String? = convertUnits(SearchQuery.of(raw).normalized)?.let {
        "${formatNumber(it.value, CONVERSION_SIGNIFICANT_DIGITS).copy} ${it.unitSymbol}"
    }

    @Test
    fun convertsWithinEachKind() {
        assertEquals("12,4274 mi", convert("20 km na mile"))
        assertEquals("11,0231 lb", convert("5 kg w lb"))
        assertEquals("3,78541 l", convert("1 galon na litry"))
        assertEquals("10000 m²", convert("1 ha na m2"))
        assertEquals("62,1371 mph", convert("100 km/h na mph"))
        assertEquals("1000 MB", convert("1 GB na MB"))
        assertEquals("1500 m", convert("1,5km to m"))
    }

    @Test
    fun convertsTemperatureBothWays() {
        assertEquals("82,2222 °C", convert("180 F na C"))
        assertEquals("212 °F", convert("100 °C na °F"))
        assertEquals("-40 °F", convert("-40 C na F"))
        assertEquals("0 °C", convert("273,15 K na C"))
        assertEquals("100,4 °F", convert("38 stopni celsjusza na fahrenheita"))
        assertNull(convert("-300 C na F"))
    }

    @Test
    fun acceptsPolishInflection() {
        assertEquals("8,04672 km", convert("5 mil na kilometry"))
        assertEquals("120 min", convert("2 godziny na minuty"))
        assertEquals("18,52 km/h", convert("10 węzłów na km/h"))
    }

    @Test
    fun ambiguousUnitIsResolvedByTheOtherSide() {
        assertEquals("2 h", convert("120 m na h"))
        assertEquals("0,12 km", convert("120 m na km"))
    }

    @Test
    fun otherQueriesAreNotConversions() {
        listOf("5 kg", "5 kg na km", "km na mile", "spotify", "2 fast na furious", "-5 kg na lb", "100 pln na eur")
            .forEach { assertNull(it, convert(it)) }
    }
}
