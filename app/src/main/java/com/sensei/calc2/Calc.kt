package com.sensei.calc2

data class Constante(val valor: Double, val nombre: String)

/** Constantes únicamente de la guía de llenado. */
fun constanteGuia(tempC: Double): Constante = when {
    tempC < 36.0 -> Constante(0.3, "Hipotermia")
    tempC <= 37.5 -> Constante(0.5, "Normotermia")
    tempC <= 38.0 -> Constante(0.7, "Febrícula")
    else -> Constante(1.0, "Hipertermia")
}

data class Tramo(val tempC: Double, val horas: Int) {
    fun ml(pesoKg: Double): Double = pesoKg * constanteGuia(tempC).valor * horas
}

fun totalMl(pesoKg: Double, tramos: List<Tramo>): Double = tramos.sumOf { it.ml(pesoKg) }

/** Peso desde barras separadas de kilogramos y gramos. */
fun pesoKg(kg: Int, gramos: Int): Double = kg + gramos / 1000.0

/** Resultado siempre con 2 decimales: 57 x 0.5 x 7 = "199.50", nunca "200". */
fun fmtMl(v: Double): String = String.format(java.util.Locale.US, "%.2f", v)

