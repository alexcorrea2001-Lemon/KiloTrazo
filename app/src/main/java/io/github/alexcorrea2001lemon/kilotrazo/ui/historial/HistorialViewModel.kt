package io.github.alexcorrea2001lemon.kilotrazo.ui.historial

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PesosRepo
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.FilaHistorial
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.FiltroHistorial
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.construirHistorial
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaCabecera
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.filtrarHistorial
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.nombreMes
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
    val id: String, val esPeso: Boolean, val nombre: String, val fecha: String, val valor: String, val diferencia: String?, val notas: String,
)
data class MesUi(val nombre: String, val filas: List<FilaUi>)

data class HistorialUi(
    val cargando: Boolean = true,
    val meses: List<MesUi> = emptyList(),
    /** No hay ningún registro, con o sin filtros. */
    val sinRegistros: Boolean = false,
)

internal fun FilaHistorial.aFila(f: Formato, hoy: LocalDate) =
    FilaUi(id, esPeso, nombre, fechaCabecera(fecha, hoy), f.valor(tipoId, valor), diferencia?.let { f.diferencia(tipoId, it) }, notas)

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
            meses = filtrarHistorial(filas, filtro).map { g -> MesUi(nombreMes(g.mes), g.filas.map { it.aFila(f, reloj.hoy()) }) },
            sinRegistros = filas.isEmpty(),
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistorialUi())

    fun filtrar(f: (FiltroHistorial) -> FiltroHistorial) = _filtro.update(f)
    /** Quita los filtros; el orden se queda como estaba. */
    fun limpiar() = filtrar { FiltroHistorial(ascendente = it.ascendente) }

    suspend fun borrar(fila: FilaUi): Deshacer = pesos.borrar(fila.id)
}
