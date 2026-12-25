package io.github.alexcorrea2001lemon.kilotrazo.ui.historial

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.db.CambioEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.Origen
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PesosRepo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.diferencia
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.imcMilesimas
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.centesimasPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.construirHistorial
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaBreve
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaCorta
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaLarga
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoFecha
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoHora
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Formato
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.formato
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject

data class CambioUi(val texto: String, val cuando: String)

/** El peso de antes o el de después. [decimas]: dónde cae en la cinta, en décimas de la unidad elegida. */
data class VecinoUi(val fecha: String, val valor: String, val decimas: Float)

data class DetalleUi(
    val id: String, val nombre: String, val valor: String, val fecha: String, val hora: String?,
    val variacion: String?, val imc: String?, val notas: String, val cambios: List<CambioUi>,
    /** null con los valores ocultos: por su sitio en la cinta se sabría el peso. */
    val decimas: Float? = null, val vecinos: List<VecinoUi> = emptyList(),
)

@HiltViewModel
class DetalleViewModel @Inject constructor(
    s: SavedStateHandle,
    private val pesos: PesosRepo,
    ajustes: AjustesRepo,
    reloj: Reloj,
) : ViewModel() {
    private val id: String = checkNotNull(s["id"])
    private val filas = pesos.pesos().map { construirHistorial(it, emptyList(), emptyList()) }

    /** Nulo mientras carga y también si el registro se borra: la pantalla se cierra. */
    val ui: StateFlow<DetalleUi?> = combine(filas, pesos.cambios(id), ajustes.ajustes) { filas, cambios, a ->
        val f = a.formato()
        val x = filas.firstOrNull { it.id == id } ?: return@combine null
        val hoy = reloj.hoy()
        fun decimas(gramos: Int) = centesimasPeso(gramos, a.unidadPeso) / 10f
        val anterior = filas.filter { it.fecha < x.fecha }.maxByOrNull { it.fecha }
        val siguiente = filas.filter { it.fecha > x.fecha }.minByOrNull { it.fecha }
        DetalleUi(
            id, x.nombre, f.valor(x.tipoId, x.valor), fechaLarga(x.fecha), x.hora?.let(::textoHora),
            if (x.diferencia != null && anterior != null) "${f.diferencia(x.tipoId, x.diferencia)} desde el ${fechaBreve(anterior.fecha, hoy)}" else null,
            a.altura?.let { f.imc(imcMilesimas(x.valor, it)) }, x.notas, cambios.map { CambioUi(texto(it, x.nombre, x.tipoId, f), momento(it.momento, hoy) + if (it.origen == Origen.ORDENADOR) ", desde la hoja de Drive" else "") },
            decimas(x.valor).takeUnless { a.modoDiscreto }, listOfNotNull(anterior, siguiente).map { VecinoUi(fechaBreve(it.fecha, hoy), f.peso(it.valor), decimas(it.valor)) },
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    suspend fun borrar(): Deshacer = pesos.borrar(id)

    private fun momento(ms: Long, hoy: LocalDate): String =
        Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).let { textoFecha(it.toLocalDate(), it.toLocalTime(), hoy) }

    private fun texto(c: CambioEntity, nombre: String, tipoId: String, f: Formato): String {
        fun valor(v: String?) = v?.toIntOrNull()?.let { f.valor(tipoId, it) } ?: "—"
        fun fecha(v: String?) = v?.let { fechaCorta(LocalDate.parse(it)) } ?: "—"
        fun hora(v: String?) = v?.let { textoHora(LocalTime.parse(it)) } ?: "sin hora"
        fun nota(v: String?) = if (v.isNullOrBlank()) "sin notas" else "«$v»"
        return when (c.campo) {
            "creado" -> "Creado con ${valor(c.despues)}"
            "valor" -> "$nombre: ${valor(c.antes)} → ${valor(c.despues)}"
            "fecha" -> "Fecha: ${fecha(c.antes)} → ${fecha(c.despues)}"
            "hora" -> "Hora: ${hora(c.antes)} → ${hora(c.despues)}"
            "notas" -> "Notas: ${nota(c.antes)} → ${nota(c.despues)}"
            "borrado" -> "Enviado a la papelera"
            "recuperado" -> "Recuperado de la papelera"
            "deshecho" -> "Último cambio deshecho"
            else -> c.campo
        }
    }
}
