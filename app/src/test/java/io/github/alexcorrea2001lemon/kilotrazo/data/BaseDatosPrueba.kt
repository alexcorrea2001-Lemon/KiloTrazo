package io.github.alexcorrea2001lemon.kilotrazo.data

import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import java.time.LocalDate
import java.time.LocalTime

/** Reloj fijo y controlable para las pruebas. */
class RelojFijo(
    var fecha: LocalDate = LocalDate.of(2030, 3, 15),
    var ms: Long = 1_000L,
    var horaFija: LocalTime = LocalTime.of(8, 12),
) : Reloj {
    override fun hoy(): LocalDate = fecha
    override fun hora(): LocalTime = horaFija
    override fun ahoraMs(): Long = ms++
}
