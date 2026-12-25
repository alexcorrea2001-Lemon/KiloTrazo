package io.github.alexcorrea2001lemon.kilotrazo.ui.historial

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PesosRepo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.diferencia
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.FilaHistorial
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.FiltroHistorial
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.construirHistorial
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.diaSemana
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.filtrarHistorial
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.mesCorto
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Formato
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.formato
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import javax.inject.Inject

data class FilaUi(
    val id: String, val nombre: String, val dia: String, val mes: String, val cuando: String, val valor: String, val diferencia: String?, val notas: String,
)
data class AnioUi(val anio: Int, val filas: List<FilaUi>)

data class HistorialUi(
    val cargando: Boolean = true,
    val anios: List<AnioUi> = emptyList(),
    val ascendente: Boolean = false,
    /** No hay ningún registro, con o sin filtros. */
    val sinRegistros: Boolean = false,
)

internal fun FilaHistorial.aFila(f: Formato, hoy: LocalDate) =
    FilaUi(id, nombre, "${fecha.dayOfMonth}", mesCorto(fecha), diaSemana(fecha, hoy), f.valor(tipoId, valor), diferencia?.let { f.diferencia(tipoId, it) }, notas)

@HiltViewModel
class HistorialViewModel @Inject constructor(
    private val pesos: PesosRepo,
    ajustes: AjustesRepo,
    private val reloj: Reloj,
) : ViewModel() {
    private val _filtro = MutableStateFlow(FiltroHistorial())
    val filtro: StateFlow<FiltroHistorial> = _filtro
    val hoy: LocalDate get() = reloj.hoy()

    private val filas = pesos.pesos().map { construirHistorial(it, emptyList(), emptyList()) }

    val ui: StateFlow<HistorialUi> = combine(filas, _filtro, ajustes.ajustes) { filas, filtro, a ->
        val f = a.formato()
        HistorialUi(
            cargando = false,
            anios = filtrarHistorial(filas, filtro).map { g -> AnioUi(g.anio, g.filas.map { it.aFila(f, reloj.hoy()) }) },
            ascendente = filtro.ascendente,
            sinRegistros = filas.isEmpty(),
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistorialUi())

    fun filtrar(f: (FiltroHistorial) -> FiltroHistorial) = _filtro.update(f)
    /** Quita los filtros; el orden se queda como estaba. */
    fun limpiar() = filtrar { FiltroHistorial(ascendente = it.ascendente) }

    suspend fun borrar(fila: FilaUi): Deshacer = pesos.borrar(fila.id)
}
