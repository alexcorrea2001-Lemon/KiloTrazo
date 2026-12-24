package io.github.alexcorrea2001lemon.kilotrazo.data.drive

import androidx.room.withTransaction
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
import io.github.alexcorrea2001lemon.kilotrazo.data.db.Origen
import io.github.alexcorrea2001lemon.kilotrazo.data.db.PesoEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.borrado
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Anotacion
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.anotar
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.diferencias
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.PesoHoja
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.pesoHoja

/** Los pesos del móvil, vistos como los compara la sincronización. */
class PesosSync(private val db: KiloTrazoDb, private val reloj: Reloj) {
    suspend fun actuales(): Map<String, PesoHoja> = db.pesos().volcar().filter { it.deletedAt == null }.associate { it.id to it.comoHoja() }

    /** También cuenta la papelera. */
    suspend fun nuncaUsado(): Boolean = db.pesos().volcar().isEmpty()

    private fun PesoEntity.comoHoja() = pesoHoja(fecha, hora, gramos, notas)

    /**
     * Aplica lo que llega de la hoja (null = a la papelera). Si el móvil ya no está como en [esperado], porque se ha apuntado algo
     * mientras tanto, no cambia nada y devuelve false.
     */
    suspend fun aplicar(cambios: Map<String, PesoHoja?>, esperado: Map<String, PesoHoja>, renombrar: Map<String, String> = emptyMap()): Boolean = db.withTransaction {
        if (actuales() != esperado) return@withTransaction false
        for ((id, nuevo) in renombrar) {
            // Si ese identificador lo tiene otro de la papelera, se lo cambian: ninguno pierde nada.
            cambiarId(nuevo, APARTE); cambiarId(id, nuevo); cambiarId(APARTE, id)
        }
        val ahora = reloj.ahoraMs()
        // Primero se liberan los días: así dos pesos pueden intercambiar sus fechas.
        cambios.keys.chunked(TANDA).forEach { db.pesos().liberar(it) }
        for ((id, p) in cambios) {
            val previo = db.pesos().obtener(id)
            when {
                p == null -> if (previo != null) { db.pesos().actualizar(previo.borrado(ahora)); anotar(id, ahora, Anotacion("borrado")) }
                previo == null -> { db.pesos().guardarNuevo(PesoEntity(id, p.fecha, p.hora, p.gramos, p.notas, ahora, ahora)); anotar(id, ahora, Anotacion("creado", null, p.gramos)) }
                else -> {
                    db.pesos().actualizar(previo.copy(fecha = p.fecha, hora = p.hora, gramos = p.gramos, notas = p.notas, updatedAt = ahora, deletedAt = null, fechaActiva = p.fecha))
                    if (previo.deletedAt != null) anotar(id, ahora, Anotacion("recuperado"))
                    anotar(id, ahora, *diferencias(Anotacion("valor", previo.gramos, p.gramos), Anotacion("fecha", previo.fecha, p.fecha), Anotacion("hora", previo.hora, p.hora), Anotacion("notas", previo.notas, p.notas)))
                }
            }
        }
        true
    }

    private suspend fun cambiarId(id: String, nuevo: String) { db.pesos().cambiarId(id, nuevo); db.cambios().cambiarId(id, nuevo) }

    private suspend fun anotar(id: String, momento: Long, vararg a: Anotacion) = db.anotar(id, momento, *a, origen = Origen.ORDENADOR)

    private companion object { const val TANDA = 500; const val APARTE = "aparte" }
}
