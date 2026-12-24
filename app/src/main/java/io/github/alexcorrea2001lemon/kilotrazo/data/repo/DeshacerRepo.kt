package io.github.alexcorrea2001lemon.kilotrazo.data.repo

import androidx.room.withTransaction
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeshacerRepo @Inject constructor(
    private val db: KiloTrazoDb,
    private val reloj: Reloj,
    private val aviso: AvisoCambios,
) {
    /** Deja todo como estaba. Devuelve false, sin cambiar nada, si el día se ha vuelto a ocupar con otro registro. */
    suspend fun deshacer(d: Deshacer): Boolean {
        val hecho = db.withTransaction {
            val afectados = (d.pesos.map { it.id } + d.medidas.map { it.id } + d.creados).toSet()
            val ocupado = d.pesos.any { p -> p.fechaActiva?.let { db.pesos().activoEn(it) }?.let { it.id !in afectados } == true } ||
                d.medidas.any { m -> m.claveActiva?.let { db.medidas().activa(it) }?.let { it.id !in afectados } == true }
            if (ocupado) return@withTransaction false
            // Primero se liberan los días de todos los afectados: así da igual el orden en que se reescriban.
            db.pesos().liberar(afectados.toList())
            db.medidas().liberar(afectados.toList())
            db.pesos().eliminar(d.creados)
            db.medidas().eliminar(d.creados)
            db.cambios().eliminarDe(d.creados)
            val ahora = reloj.ahoraMs()
            d.pesos.forEach {
                if (db.pesos().obtener(it.id) == null) db.pesos().guardarNuevo(it) else db.pesos().actualizar(it)
                db.anotar(it.id, ahora, Anotacion("deshecho"))
            }
            d.medidas.forEach {
                if (db.medidas().obtener(it.id) == null) db.medidas().guardarNueva(it) else db.medidas().actualizar(it)
                db.anotar(it.id, ahora, Anotacion("deshecho"))
            }
            true
        }
        if (hecho) aviso.cambio()
        return hecho
    }
}
