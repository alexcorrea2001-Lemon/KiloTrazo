package io.github.alexcorrea2001lemon.kilotrazo.data.repo

import androidx.room.withTransaction
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
import io.github.alexcorrea2001lemon.kilotrazo.data.db.borrado
import io.github.alexcorrea2001lemon.kilotrazo.data.db.claveMedida
import io.github.alexcorrea2001lemon.kilotrazo.data.db.recuperado
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

const val DIAS_PAPELERA = 30
private const val DIA_MS = 86_400_000L

/** Un registro de la papelera. [tipoId] nulo = peso; [valor] en gramos o décimas de milímetro. */
data class Borrado(val id: String, val tipoId: String?, val fecha: LocalDate, val valor: Int, val borradoEn: Long, val diasRestantes: Int)

@Singleton
class PapeleraRepo @Inject constructor(
    private val db: KiloTrazoDb,
    private val reloj: Reloj,
    private val aviso: AvisoCambios,
) {
    /** Lo último borrado, primero. */
    fun borrados(): Flow<List<Borrado>> = combine(db.pesos().borrados(), db.medidas().borradas()) { ps, ms ->
        val ahora = reloj.ahoraMs()
        fun quedan(ts: Long) = (DIAS_PAPELERA - ((ahora - ts) / DIA_MS).toInt()).coerceIn(0, DIAS_PAPELERA)
        (ps.map { Borrado(it.id, null, it.fecha, it.gramos, it.deletedAt!!, quedan(it.deletedAt)) } +
            ms.map { Borrado(it.id, it.tipoId, it.fecha, it.decimasMm, it.deletedAt!!, quedan(it.deletedAt)) })
            .sortedByDescending { it.borradoEn }
    }

    /** Si el día ya tiene otro registro, no cambia nada y lo dice, salvo que se pida [sustituir]. */
    suspend fun recuperar(id: String, sustituir: Boolean = false): ResultadoGuardar {
        val r = db.withTransaction { recuperarPeso(id, sustituir) ?: recuperarMedida(id, sustituir) }
            ?: ResultadoGuardar.Guardado(emptyList(), Deshacer())
        if (r is ResultadoGuardar.Guardado) aviso.cambio()
        return r
    }

    private suspend fun recuperarPeso(id: String, sustituir: Boolean): ResultadoGuardar? {
        val p = db.pesos().obtener(id)?.takeIf { it.deletedAt != null } ?: return null
        val ahora = reloj.ahoraMs()
        val otro = db.pesos().activoEn(p.fecha)
        if (otro != null) {
            if (!sustituir) return ResultadoGuardar.DiaOcupado(listOf(otro.id))
            db.pesos().actualizar(otro.borrado(ahora))
            db.anotar(otro.id, ahora, Anotacion("borrado"))
        }
        db.pesos().actualizar(p.recuperado(ahora))
        db.anotar(id, ahora, Anotacion("recuperado"))
        return ResultadoGuardar.Guardado(listOf(id), Deshacer(pesos = listOfNotNull(p, otro)))
    }

    private suspend fun recuperarMedida(id: String, sustituir: Boolean): ResultadoGuardar? {
        val m = db.medidas().obtener(id)?.takeIf { it.deletedAt != null } ?: return null
        val ahora = reloj.ahoraMs()
        val otra = db.medidas().activa(claveMedida(m.tipoId, m.fecha))
        if (otra != null) {
            if (!sustituir) return ResultadoGuardar.DiaOcupado(listOf(otra.id))
            db.medidas().actualizar(otra.borrado(ahora))
            db.anotar(otra.id, ahora, Anotacion("borrado"))
        }
        db.medidas().actualizar(m.recuperado(ahora))
        db.anotar(id, ahora, Anotacion("recuperado"))
        return ResultadoGuardar.Guardado(listOf(id), Deshacer(medidas = listOfNotNull(m, otra)))
    }

    /** Para siempre. Solo alcanza a lo que está en la papelera. */
    suspend fun eliminar(ids: List<String>) {
        db.withTransaction {
            ids.chunked(500).forEach { db.pesos().eliminarBorrados(it); db.medidas().eliminarBorradas(it) }
            db.cambios().eliminarHuerfanos()
        }
        aviso.cambio()
    }

    /** Lo que lleva más de [dias] días en la papelera desaparece. */
    suspend fun purgar(dias: Int = DIAS_PAPELERA) {
        val limite = reloj.ahoraMs() - dias * DIA_MS
        val ids = db.pesos().borradosAntesDe(limite) + db.medidas().borradasAntesDe(limite)
        if (ids.isNotEmpty()) eliminar(ids)
    }
}
