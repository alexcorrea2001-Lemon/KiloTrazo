package io.github.alexcorrea2001lemon.kilotrazo.ui.calendario

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.MedidasRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PesosRepo
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.construirHistorial
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaLarga
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.formato
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.FilaUi
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.aFila
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

/** Los registros de un día. [idPeso]: el peso de ese día, si lo hay. */
data class DiaElegido(val fecha: LocalDate, val titulo: String, val idPeso: String?, val filas: List<FilaUi>)

data class CalendarioUi(
    val cargando: Boolean = true,
    val conPeso: Set<LocalDate> = emptySet(),
    val conMedidas: Set<LocalDate> = emptySet(),
    val elegido: DiaElegido? = null,
    val hoy: LocalDate = LocalDate.ofEpochDay(0),
)

@HiltViewModel
class CalendarioViewModel @Inject constructor(pesos: PesosRepo, medidas: MedidasRepo, ajustes: AjustesRepo, private val reloj: Reloj) : ViewModel() {
    private val hoy = MutableStateFlow(reloj.hoy())
    private val dia = MutableStateFlow<LocalDate?>(null)

    fun alVolver() { hoy.value = reloj.hoy() }
    /** null cierra el detalle. Un día futuro no se elige: aún no se puede apuntar nada. */
    fun elegir(f: LocalDate?) { if (f == null || f <= reloj.hoy()) dia.value = f }

    private val filas = combine(pesos.pesos(), medidas.medidas(), medidas.tipos(), ::construirHistorial)

    val ui: StateFlow<CalendarioUi> = combine(filas, ajustes.ajustes, dia, hoy) { filas, a, dia, hoy ->
        val (deMedidas, dePeso) = filas.partition { !it.esPeso }
        CalendarioUi(
            cargando = false,
            conPeso = dePeso.mapTo(HashSet()) { it.fecha },
            conMedidas = deMedidas.mapTo(HashSet()) { it.fecha },
            elegido = dia?.let { d ->
                val suyas = filas.filter { it.fecha == d }
                DiaElegido(d, fechaLarga(d), suyas.firstOrNull { it.esPeso }?.id, suyas.map { it.aFila(a.formato(), hoy) })
            },
            hoy = hoy,
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarioUi())
}
