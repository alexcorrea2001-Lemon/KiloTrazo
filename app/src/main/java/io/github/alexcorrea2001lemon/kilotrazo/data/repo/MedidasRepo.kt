package io.github.alexcorrea2001lemon.kilotrazo.data.repo

import androidx.room.withTransaction
import io.github.alexcorrea2001lemon.kilotrazo.data.db.CambioEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
import io.github.alexcorrea2001lemon.kilotrazo.data.db.MedidaEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.TipoMedidaEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.borrado
import io.github.alexcorrea2001lemon.kilotrazo.data.db.claveMedida
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.LIMITES_LONGITUD
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import io.github.alexcorrea2001lemon.kilotrazo.domain.texto.claveTexto
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ResultadoTipo {
    data class Hecho(val id: String) : ResultadoTipo
    data object NombreRepetido : ResultadoTipo
    data object NombreVacio : ResultadoTipo
}

@Singleton
class MedidasRepo @Inject constructor(
    private val db: KiloTrazoDb,
    private val reloj: Reloj,
    private val aviso: AvisoCambios,
) {
    // ---------- Tipos de medida ----------

    /** Crea las medidas de serie la primera vez. */
    suspend fun prepararTipos() = db.withTransaction {
        if (db.tipos().volcar().isNotEmpty()) return@withTransaction
        val ahora = reloj.ahoraMs()
        listOf("Cintura", "Pecho", "Cadera", "Brazo", "Muslo").forEachIndexed { i, n ->
            db.tipos().guardarNuevo(TipoMedidaEntity(claveTexto(n), n, claveTexto(n), i, visible = true, predefinido = true, ahora, ahora))
        }
    }

    fun tipos(): Flow<List<TipoMedidaEntity>> = db.tipos().todos()

    suspend fun crearTipo(nombre: String): ResultadoTipo {
        val limpio = limpiar(nombre)
        if (limpio.isEmpty()) return ResultadoTipo.NombreVacio
        val r = db.withTransaction {
            if (db.tipos().conClave(claveTexto(limpio)) != null) return@withTransaction ResultadoTipo.NombreRepetido
            val ahora = reloj.ahoraMs()
            val orden = (db.tipos().volcar().maxOfOrNull { it.orden } ?: -1) + 1
            val t = TipoMedidaEntity(UUID.randomUUID().toString(), limpio, claveTexto(limpio), orden, visible = true, predefinido = false, ahora, ahora)
            db.tipos().guardarNuevo(t)
            ResultadoTipo.Hecho(t.id)
        }
        if (r is ResultadoTipo.Hecho) aviso.cambio()
        return r
    }

    suspend fun renombrarTipo(id: String, nombre: String): ResultadoTipo {
        val limpio = limpiar(nombre)
        if (limpio.isEmpty()) return ResultadoTipo.NombreVacio
        val r = db.withTransaction {
            val otro = db.tipos().conClave(claveTexto(limpio))
            if (otro != null && otro.id != id) return@withTransaction ResultadoTipo.NombreRepetido
            cambiarTipo(id) { it.copy(nombre = limpio, clave = claveTexto(limpio)) }
            ResultadoTipo.Hecho(id)
        }
        if (r is ResultadoTipo.Hecho) aviso.cambio()
        return r
    }

    /** Ocultar un tipo lo quita del formulario; sus registros siguen en el historial. */
    suspend fun mostrarTipo(id: String, visible: Boolean) {
        db.withTransaction { cambiarTipo(id) { it.copy(visible = visible) } }
        aviso.cambio()
    }

    suspend fun ordenarTipos(ids: List<String>) {
        db.withTransaction { ids.forEachIndexed { i, id -> cambiarTipo(id) { it.copy(orden = i) } } }
        aviso.cambio()
    }

    /** Solo si es propio y no tiene registros, ni siquiera en la papelera. */
    suspend fun borrarTipo(id: String): Boolean {
        val hecho = db.withTransaction {
            val t = db.tipos().obtener(id) ?: return@withTransaction false
            if (t.predefinido || db.medidas().cuantasDe(id) > 0) return@withTransaction false
            db.tipos().eliminar(id)
            true
        }
        if (hecho) aviso.cambio()
        return hecho
    }

    private fun limpiar(nombre: String) = nombre.trim().replace(Regex("\\s+"), " ")

    private suspend fun cambiarTipo(id: String, cambio: (TipoMedidaEntity) -> TipoMedidaEntity) {
        db.tipos().obtener(id)?.let { db.tipos().actualizar(cambio(it).copy(updatedAt = reloj.ahoraMs())) }
    }

    // ---------- Medidas ----------

    /** Activas, de la más reciente a la más antigua. */
    fun medidas(): Flow<List<MedidaEntity>> = db.medidas().activas()
    fun cambios(id: String): Flow<List<CambioEntity>> = db.cambios().de(id)
    suspend fun obtener(id: String): MedidaEntity? = db.medidas().obtener(id)
    suspend fun enFecha(f: LocalDate): List<MedidaEntity> = db.medidas().activasEn(f)

    /**
     * Guarda varias medidas de un día, todas o ninguna. [valores]: tipo → décimas de milímetro. Las de [editando] son las
     * que el formulario ya mostraba y se corrigen; cualquier otra que ya exista ese día hace falta [sustituir]la.
     * Las que se corrigen solo cambian de hora o de notas si se pide con [cambiarHora] y [cambiarNotas].
     */
    suspend fun guardar(
        fecha: LocalDate, hora: LocalTime?, valores: Map<String, Int>, notas: String,
        editando: Set<String> = emptySet(), sustituir: Boolean = false,
        cambiarHora: Boolean = true, cambiarNotas: Boolean = true,
    ): ResultadoGuardar {
        require(valores.values.all { it in LIMITES_LONGITUD }) { "Medida fuera de los límites" }
        if (fecha > reloj.hoy()) return ResultadoGuardar.FechaFutura
        val r = db.withTransaction {
            val ahora = reloj.ahoraMs()
            val delDia = db.medidas().activasEn(fecha).associateBy { it.tipoId }
            val ocupadas = valores.keys.mapNotNull { delDia[it] }.filter { it.id !in editando }
            if (ocupadas.isNotEmpty() && !sustituir) return@withTransaction ResultadoGuardar.DiaOcupado(ocupadas.map { it.id })
            ocupadas.forEach { aLaPapelera(it, ahora) }
            val antes = ArrayList(ocupadas)
            val creados = ArrayList<String>()
            val ids = valores.map { (tipo, valor) ->
                val previa = delDia[tipo]?.takeIf { it.id in editando }
                if (previa != null) {
                    antes += previa
                    corregir(previa, fecha, if (cambiarHora) hora else previa.hora, valor, if (cambiarNotas) notas else previa.notas, ahora)
                    previa.id
                } else {
                    val m = MedidaEntity(UUID.randomUUID().toString(), tipo, fecha, hora, valor, notas.trim(), ahora, ahora)
                    db.medidas().guardarNueva(m)
                    db.anotar(m.id, ahora, Anotacion("creado", null, valor))
                    creados += m.id
                    m.id
                }
            }
            ResultadoGuardar.Guardado(ids, Deshacer(medidas = antes, creados = creados))
        }
        if (r is ResultadoGuardar.Guardado) aviso.cambio()
        return r
    }

    /** Corrige una sola medida, también su fecha. */
    suspend fun editar(id: String, fecha: LocalDate, hora: LocalTime?, decimasMm: Int, notas: String, sustituir: Boolean = false): ResultadoGuardar {
        require(decimasMm in LIMITES_LONGITUD) { "Medida fuera de los límites" }
        if (fecha > reloj.hoy()) return ResultadoGuardar.FechaFutura
        val r = db.withTransaction {
            val ahora = reloj.ahoraMs()
            val previa = db.medidas().obtener(id) ?: return@withTransaction ResultadoGuardar.Guardado(emptyList(), Deshacer())
            val otra = db.medidas().activa(claveMedida(previa.tipoId, fecha))?.takeIf { it.id != id }
            if (otra != null) {
                if (!sustituir) return@withTransaction ResultadoGuardar.DiaOcupado(listOf(otra.id))
                aLaPapelera(otra, ahora)
            }
            corregir(previa, fecha, hora, decimasMm, notas, ahora)
            ResultadoGuardar.Guardado(listOf(id), Deshacer(medidas = listOfNotNull(previa, otra)))
        }
        if (r is ResultadoGuardar.Guardado) aviso.cambio()
        return r
    }

    suspend fun borrar(id: String): Deshacer {
        val d = db.withTransaction {
            val m = db.medidas().obtener(id)?.takeIf { it.deletedAt == null } ?: return@withTransaction Deshacer()
            aLaPapelera(m, reloj.ahoraMs())
            Deshacer(medidas = listOf(m))
        }
        aviso.cambio()
        return d
    }

    private suspend fun aLaPapelera(m: MedidaEntity, ahora: Long) {
        db.medidas().actualizar(m.borrado(ahora))
        db.anotar(m.id, ahora, Anotacion("borrado"))
    }

    private suspend fun corregir(a: MedidaEntity, fecha: LocalDate, hora: LocalTime?, valor: Int, notas: String, ahora: Long) {
        val b = a.copy(
            fecha = fecha, hora = hora, decimasMm = valor, notas = notas.trim(),
            updatedAt = ahora, deletedAt = null, claveActiva = claveMedida(a.tipoId, fecha),
        )
        db.medidas().actualizar(b)
        db.anotar(
            a.id, ahora,
            *diferencias(
                Anotacion("valor", a.decimasMm, b.decimasMm), Anotacion("fecha", a.fecha, b.fecha),
                Anotacion("hora", a.hora, b.hora), Anotacion("notas", a.notas, b.notas),
            ),
        )
    }
}
