package io.github.alexcorrea2001lemon.kilotrazo.ui.calendario

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PesosRepo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.diferencia
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.imcMilesimas
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.TIPO_PESO
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.construirHistorial
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaBreve
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaDia
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoHora
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.formato
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.FilaUi
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.aFila
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

/** El peso de un día. [diferencia] y [anterior]: respecto al registro de antes y su fecha. [imc]: con la altura de ahora. */
data class PesoDia(val id: String, val valor: String, val hora: String?, val diferencia: String?, val anterior: String?, val imc: String?, val notas: String)
/** El último peso de un mes, sin la unidad, y cuántos hay. */
data class PesoMes(val valor: String, val cuantos: Int)
data class DiaElegido(val fecha: LocalDate, val titulo: String, val peso: PesoDia?)

data class CalendarioUi(
    val cargando: Boolean = true,
    val conPeso: Set<LocalDate> = emptySet(),
    /** El mes que se ve. Puede no ser el del día elegido. */
    val mes: YearMonth = YearMonth.of(1970, 1),
    /** Los pesos de ese mes, del más reciente al más antiguo, sin el del día elegido. */
    val delMes: List<FilaUi> = emptyList(),
    val porMes: Map<YearMonth, PesoMes> = emptyMap(),
    val unidad: String = "",
    val elegido: DiaElegido = DiaElegido(LocalDate.ofEpochDay(0), "", null),
    val hoy: LocalDate = LocalDate.ofEpochDay(0),
) {
    /** Si no, solo se ven los pesos del mes. */
    val elegidoALaVista get() = YearMonth.from(elegido.fecha) == mes
}

@HiltViewModel
class CalendarioViewModel @Inject constructor(private val guardado: SavedStateHandle, pesos: PesosRepo, ajustes: AjustesRepo, private val reloj: Reloj) : ViewModel() {
    private val hoy = MutableStateFlow(reloj.hoy())
    /** null: hoy, también cuando cambia el día con la app abierta. */
    private val dia = MutableStateFlow(guardado.get<Long>(DIA)?.let(LocalDate::ofEpochDay))

    /** null: el de hoy. */
    private val mes = MutableStateFlow(guardado.get<String>(MES)?.let(YearMonth::parse))

    fun alVolver() { hoy.value = reloj.hoy() }

    /** Un día futuro no se elige: aún no se puede apuntar nada. */
    fun elegir(f: LocalDate) {
        val hoy = reloj.hoy()
        if (f > hoy) return
        dia.value = f.takeIf { it != hoy }
        guardado[DIA] = dia.value?.toEpochDay()
        verMes(YearMonth.from(f))
    }

    fun verMes(m: YearMonth) {
        mes.value = m.takeIf { it < YearMonth.from(reloj.hoy()) }
        guardado[MES] = mes.value?.toString()
    }

    val ui: StateFlow<CalendarioUi> = combine(pesos.pesos(), ajustes.ajustes, dia, mes, hoy) { ps, a, dia, elMes, hoy ->
        val f = a.formato()
        val d = dia ?: hoy
        val m = elMes ?: YearMonth.from(hoy)
        val filas = construirHistorial(ps, emptyList(), emptyList()).asReversed()
        CalendarioUi(
            cargando = false,
            conPeso = ps.mapTo(HashSet()) { it.fecha },
            mes = m,
            delMes = filas.filter { YearMonth.from(it.fecha) == m && it.fecha != d }.map { it.aFila(f, hoy) },
            porMes = filas.groupBy { YearMonth.from(it.fecha) }.mapValues { (_, l) -> PesoMes(f.peso(l.first().valor).substringBefore(' '), l.size) },
            unidad = f.unidadPeso.simbolo,
            elegido = DiaElegido(
                d, fechaDia(d, hoy),
                filas.firstOrNull { it.fecha == d }?.let { x ->
                    PesoDia(
                        x.id, f.peso(x.valor), x.hora?.let(::textoHora), x.diferencia?.let { f.diferencia(TIPO_PESO, it) }, ps.filter { it.fecha < d }.maxOfOrNull { it.fecha }?.let { fechaBreve(it, hoy) },
                        a.altura?.let { f.imc(imcMilesimas(x.valor, it)) }, x.notas,
                    )
                },
            ),
            hoy = hoy,
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarioUi())

    private companion object { const val DIA = "dia"; const val MES = "mes" }
}
