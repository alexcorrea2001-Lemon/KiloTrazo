package io.github.alexcorrea2001lemon.kilotrazo.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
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

/** Base de datos en memoria y sin cifrado (el cifrado solo existe en el móvil real). */
fun dbPrueba(): KiloTrazoDb = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), KiloTrazoDb::class.java)
    .allowMainThreadQueries()
    .build()

/** Día [n] de marzo de 2030. «Hoy» es el 15. */
fun d(n: Int): LocalDate = LocalDate.of(2030, 3, n)
