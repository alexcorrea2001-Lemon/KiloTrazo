package io.github.alexcorrea2001lemon.kilotrazo.domain.calculo

/** El IMC se trata como un tipo más en Estadísticas. */
const val TIPO_IMC = "imc"

/** Peso entre altura al cuadrado, en milésimas. [altura] en décimas de milímetro. */
fun imcMilesimas(gramos: Int, altura: Int): Int = dividir(gramos * 100_000_000L, altura.toLong() * altura).toInt()
