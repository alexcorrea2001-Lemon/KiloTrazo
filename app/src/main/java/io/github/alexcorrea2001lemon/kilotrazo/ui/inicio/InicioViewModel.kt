package io.github.alexcorrea2001lemon.kilotrazo.ui.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.convieneCopia
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PesosRepo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Punto
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Tramo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.anterior
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.diferencia
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.imcMilesimas
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.lunesDe
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.rango
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.resumir
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.TIPO_PESO
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoFecha
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoVariacion
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Formato
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.formato
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.DatosGrafica
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.datosGrafica
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.hayHueco
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

internal const val SIN_REGISTROS = "Sin registros"

/** [diferencia]: respecto a la media de la semana o del mes anterior; null si alguna de las dos no tiene registros. */
data class ResumenCorto(val titulo: String, val media: String, val diferencia: String?)

data class InicioUi(
    val cargando: Boolean = true,
    val ultimoId: String? = null,
    val ultimo: String? = null,
    val gramos: Int = 0,
    val fecha: String = "",
    val variacion: String? = null,
    val textoBoton: String = "",
    /** Con la altura de ahora y el último peso; null si no se ha dicho la altura o no hay pesos. */
    val imc: String? = null,
    val altura: String? = null,
    val formato: Formato = Formato(),
    val semana: ResumenCorto? = null,
    val mes: ResumenCorto? = null,
    /** Los últimos treinta días; null con menos de dos registros. */
    val grafica: DatosGrafica? = null,
    /** El último registro de antes de esos treinta días, si no hay un hueco largo en medio: el trazo entra desde el borde. */
    val previo: Punto? = null,
    val hoy: LocalDate = LocalDate.ofEpochDay(0),
    val primerRegistro: LocalDate? = null,
    /** Hace un mes o más que no se guarda una copia (o nunca se ha hecho). */
    val avisoCopia: Boolean = false,
)

@HiltViewModel
class InicioViewModel @Inject constructor(
    pesos: PesosRepo,
    ajustes: AjustesRepo,
    private val reloj: Reloj,
) : ViewModel() {
    /** Cambia si la app sigue abierta al pasar la medianoche. */
    private val hoy = MutableStateFlow(reloj.hoy())
    fun alVolver() { hoy.value = reloj.hoy() }

    val ui: StateFlow<InicioUi> = combine(pesos.pesos(), ajustes.ajustes, hoy) { ps, a, hoy ->
        val f = a.formato()
        val ultimo = ps.firstOrNull()
        val anterior = ps.getOrNull(1)
        val puntos = ps.map { Punto(it.fecha, it.gramos) }
        val dias = ultimosDias(hoy)
        val dentro = datosGrafica(puntos, dias, Agrupacion.DIA, TIPO_PESO, f, hoy)
        val previo = puntos.firstOrNull { it.fecha < dias.start }?.takeIf { p -> dentro.tramos.firstOrNull()?.let { !hayHueco(Tramo(p.fecha, p.fecha, p.valor, 1), it) } ?: false }
        InicioUi(
            cargando = false,
            ultimoId = ultimo?.id,
            ultimo = ultimo?.let { f.peso(it.gramos) },
            gramos = ultimo?.gramos ?: 0,
            fecha = ultimo?.let { textoFecha(it.fecha, it.hora, hoy) }.orEmpty(),
            variacion = if (ultimo != null && anterior != null) textoVariacion(f.diferencia(TIPO_PESO, ultimo.gramos - anterior.gramos), anterior.fecha, hoy) else null,
            textoBoton = if (ultimo?.fecha == hoy) "Editar el peso de hoy" else "Apuntar el peso de hoy",
            imc = a.altura?.let { h -> ultimo?.let { f.imc(imcMilesimas(it.gramos, h)) } },
            altura = a.altura?.let(f::altura),
            formato = f,
            semana = resumenCorto("Media de esta semana", puntos, Periodo.Semana(lunesDe(hoy)), hoy, f),
            mes = resumenCorto("Media de este mes", puntos, Periodo.Mes(YearMonth.from(hoy)), hoy, f),
            grafica = dentro.takeIf { it.tramos.size + (if (previo != null) 1 else 0) > 1 },
            previo = previo,
            hoy = hoy,
            primerRegistro = ps.lastOrNull()?.fecha,
        )
    }.combine(ajustes.ultimaCopia) { u, copia ->
        u.copy(avisoCopia = convieneCopia(copia?.let(LocalDate::ofEpochDay), u.primerRegistro, reloj.hoy()))
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InicioUi())

    private fun resumenCorto(titulo: String, puntos: List<Punto>, p: Periodo, hoy: LocalDate, f: Formato): ResumenCorto? {
        if (puntos.isEmpty()) return null
        val ahora = resumir(puntos, p.rango(hoy, hoy)) ?: return ResumenCorto(titulo, SIN_REGISTROS, null)
        val antes = p.anterior()?.let { resumir(puntos, it.rango(hoy, hoy)) }
        return ResumenCorto(titulo, f.media(TIPO_PESO, ahora.media.valor), antes?.let { f.diferenciaMedia(TIPO_PESO, diferencia(ahora.media, it.media)) })
    }

    companion object {
        private const val DIAS_GRAFICA = 30L
        fun ultimosDias(hoy: LocalDate): ClosedRange<LocalDate> = hoy.minusDays(DIAS_GRAFICA - 1)..hoy
    }
}
