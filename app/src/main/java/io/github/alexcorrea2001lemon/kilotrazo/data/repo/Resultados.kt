package io.github.alexcorrea2001lemon.kilotrazo.data.repo

import io.github.alexcorrea2001lemon.kilotrazo.data.db.CambioEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
import io.github.alexcorrea2001lemon.kilotrazo.data.db.MedidaEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.Origen
import io.github.alexcorrea2001lemon.kilotrazo.data.db.PesoEntity

/** Se llama después de cada cambio en los registros. */
fun interface AvisoCambios {
    fun cambio()
}

/** Lo necesario para dejar todo como estaba: las filas de antes y los registros que se crearon. */
data class Deshacer(
    val pesos: List<PesoEntity> = emptyList(),
    val medidas: List<MedidaEntity> = emptyList(),
    val creados: List<String> = emptyList(),
) {
    /** No hubo ningún cambio. */
    val vacio get() = pesos.isEmpty() && medidas.isEmpty() && creados.isEmpty()
}

sealed interface ResultadoGuardar {
    data class Guardado(val ids: List<String>, val deshacer: Deshacer) : ResultadoGuardar
    /** Ya hay otro registro ese día. No se ha cambiado nada: decide la persona. */
    data class DiaOcupado(val existentes: List<String>) : ResultadoGuardar
    data object FechaFutura : ResultadoGuardar
    /** Lo que se quería corregir ya no está (se vació la papelera, por ejemplo). */
    data object NoExiste : ResultadoGuardar
}

/** Una línea del historial de cambios de un registro. */
internal data class Anotacion(val campo: String, val antes: Any? = null, val despues: Any? = null)

internal suspend fun KiloTrazoDb.anotar(entidadId: String, momento: Long, vararg a: Anotacion, origen: Origen = Origen.MOVIL) =
    cambios().insertar(a.map { CambioEntity(0, entidadId, it.campo, it.antes?.toString(), it.despues?.toString(), origen, momento) })

/** Solo los campos que de verdad cambian. */
internal fun diferencias(vararg a: Anotacion): Array<Anotacion> = a.filter { it.antes != it.despues }.toTypedArray()
