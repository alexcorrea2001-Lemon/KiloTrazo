package io.github.alexcorrea2001lemon.kilotrazo.data.repo

import androidx.room.withTransaction
import io.github.alexcorrea2001lemon.kilotrazo.data.db.CambioEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
import io.github.alexcorrea2001lemon.kilotrazo.data.db.PesoEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.borrado
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.LIMITES_PESO
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class DatosPeso(val fecha: LocalDate, val hora: LocalTime?, val gramos: Int, val notas: String = "")

@Singleton
class PesosRepo @Inject constructor(
    private val db: KiloTrazoDb,
    private val reloj: Reloj,
    private val aviso: AvisoCambios,
) {
    /** Activos, del más reciente al más antiguo. */
    fun pesos(): Flow<List<PesoEntity>> = db.pesos().activos()
    fun cambios(id: String): Flow<List<CambioEntity>> = db.cambios().de(id)
    suspend fun obtener(id: String): PesoEntity? = db.pesos().obtener(id)
    suspend fun enFecha(f: LocalDate): PesoEntity? = db.pesos().activoEn(f)
    suspend fun masCercano(f: LocalDate, excepto: String?): PesoEntity? = db.pesos().masCercano(f, excepto.orEmpty())

    /**
     * Crea un peso o, con [id], edita el que hay. Si el día ya tiene otro, no cambia nada y lo dice, salvo que se pida
     * [sustituir]: entonces el otro va a la papelera.
     */
    suspend fun guardar(d: DatosPeso, id: String? = null, sustituir: Boolean = false): ResultadoGuardar {
        require(d.gramos in LIMITES_PESO) { "Peso fuera de los límites" }
        if (d.fecha > reloj.hoy()) return ResultadoGuardar.FechaFutura
        val r = db.withTransaction {
            val ahora = reloj.ahoraMs()
            val previo = id?.let { db.pesos().obtener(it) }
            val otro = db.pesos().activoEn(d.fecha)?.takeIf { it.id != previo?.id }
            if (otro != null) {
                if (!sustituir) return@withTransaction ResultadoGuardar.DiaOcupado(listOf(otro.id))
                db.pesos().actualizar(otro.borrado(ahora))
                db.anotar(otro.id, ahora, Anotacion("borrado"))
            }
            if (previo == null) {
                val nuevo = PesoEntity(UUID.randomUUID().toString(), d.fecha, d.hora, d.gramos, d.notas.trim(), ahora, ahora)
                db.pesos().guardarNuevo(nuevo)
                db.anotar(nuevo.id, ahora, Anotacion("creado", null, nuevo.gramos))
                ResultadoGuardar.Guardado(listOf(nuevo.id), Deshacer(pesos = listOfNotNull(otro), creados = listOf(nuevo.id)))
            } else {
                val editado = previo.copy(
                    fecha = d.fecha, hora = d.hora, gramos = d.gramos, notas = d.notas.trim(),
                    updatedAt = ahora, deletedAt = null, fechaActiva = d.fecha,
                )
                db.pesos().actualizar(editado)
                db.anotar(
                    previo.id, ahora,
                    *diferencias(
                        Anotacion("valor", previo.gramos, editado.gramos), Anotacion("fecha", previo.fecha, editado.fecha),
                        Anotacion("hora", previo.hora, editado.hora), Anotacion("notas", previo.notas, editado.notas),
                    ),
                )
                ResultadoGuardar.Guardado(listOf(previo.id), Deshacer(pesos = listOfNotNull(previo, otro)))
            }
        }
        if (r is ResultadoGuardar.Guardado) aviso.cambio()
        return r
    }

    /** A la papelera. */
    suspend fun borrar(id: String): Deshacer {
        val d = db.withTransaction {
            val p = db.pesos().obtener(id)?.takeIf { it.deletedAt == null } ?: return@withTransaction Deshacer()
            val ahora = reloj.ahoraMs()
            db.pesos().actualizar(p.borrado(ahora))
            db.anotar(id, ahora, Anotacion("borrado"))
            Deshacer(pesos = listOf(p))
        }
        aviso.cambio()
        return d
    }
}
