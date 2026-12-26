package com.example.calendario

import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDate
import java.util.Locale

/**
 * Ejemplo de prueba unitaria local, que se ejecutará en la máquina de desarrollo (host).
 * Ver [documentación de pruebas](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun widgetDateUsesZeroPaddedDayAndMonth() {
        val date = LocalDate.of(2026, 1, 1)

        assertEquals("01/01", date.format(AppFormats.dateDayMonthPadded(Locale.US)))
    }
}
