package com.sensei.calc2

import org.junit.Assert.assertEquals
import org.junit.Test

class CalcTest {
    @Test fun ejemploAdulto420() {
        val tramos = listOf(Tramo(36.8, 2), Tramo(38.4, 5))
        assertEquals(70.0, tramos[0].ml(70.0), 0.001)
        assertEquals(350.0, tramos[1].ml(70.0), 0.001)
        assertEquals(420.0, totalMl(70.0, tramos), 0.001)
    }

    @Test fun resultadoDosDecimales() {
        // 57 x 0.5 x 7 = 199.50 ml, nunca 200 ml cerrados
        val t = Tramo(36.5, 7)
        assertEquals(199.5, t.ml(57.0), 0.001)
        assertEquals("199.50", fmtMl(t.ml(57.0)))
        assertEquals("420.00", fmtMl(420.0))
        assertEquals("70.00", fmtMl(70.0))
    }

    @Test fun constantesGuia() {
        assertEquals(0.3, constanteGuia(35.9).valor, 0.0)
        assertEquals(0.5, constanteGuia(36.0).valor, 0.0)
        assertEquals(0.5, constanteGuia(37.5).valor, 0.0)
        assertEquals(0.7, constanteGuia(37.6).valor, 0.0)
        assertEquals(0.7, constanteGuia(38.0).valor, 0.0)
        assertEquals(1.0, constanteGuia(38.1).valor, 0.0)
    }

    @Test fun neonatoKgYGrmosSeparados() {
        // 3 kg + 200 g = 3.200 kg exactos
        assertEquals(3.2, pesoKg(3, 200), 0.0001)
        // paso fino de 10 g
        assertEquals(3.21, pesoKg(3, 210), 0.0001)
        val tramos = listOf(Tramo(36.8, 7))
        assertEquals(3.2 * 0.5 * 7, totalMl(pesoKg(3, 200), tramos), 0.001)
    }
}
