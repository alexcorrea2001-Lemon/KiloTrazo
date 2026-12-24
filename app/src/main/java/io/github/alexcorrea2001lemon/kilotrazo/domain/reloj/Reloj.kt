package io.github.alexcorrea2001lemon.kilotrazo.domain.reloj

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** Fuente de «ahora», para que las pruebas puedan fijar la fecha y la hora. */
interface Reloj {
    fun hoy(): LocalDate
    fun hora(): LocalTime
    fun ahoraMs(): Long
}

class RelojSistema @Inject constructor() : Reloj {
    override fun hoy(): LocalDate = LocalDate.now(ZoneId.systemDefault())
    override fun hora(): LocalTime = LocalTime.now(ZoneId.systemDefault()).truncatedTo(ChronoUnit.MINUTES)
    override fun ahoraMs(): Long = System.currentTimeMillis()
}
