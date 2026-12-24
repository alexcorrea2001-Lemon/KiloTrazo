package io.github.alexcorrea2001lemon.kilotrazo.ui.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.convieneCopia
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.MedidasRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PesosRepo
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.TIPO_PESO
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaCabecera
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoFecha
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoVariacion
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Formato
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.formato
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class PesoReciente(val id: String, val fecha: String, val valor: String, val diferencia: String?)
data class UltimaMedida(val id: String, val nombre: String, val valor: String, val fecha: String)

data class InicioUi(
    val cargando: Boolean = true,
    val ultimoId: String? = null,
    val ultimo: String? = null,
    val gramos: Int = 0,
    val fecha: String = "",
    val variacion: String? = null,
    val textoBoton: String = "",
    val recientes: List<PesoReciente> = emptyList(),
    val medidas: List<UltimaMedida> = emptyList(),
    val formato: Formato = Formato(),
    val primerRegistro: LocalDate? = null,
    /** Hace un mes o más que no se guarda una copia (o nunca se ha hecho). */
    val avisoCopia: Boolean = false,
)

@HiltViewModel
class InicioViewModel @Inject constructor(
    pesos: PesosRepo,
    medidas: MedidasRepo,
    ajustes: AjustesRepo,
    private val reloj: Reloj,
) : ViewModel() {
    /** Cambia si la app sigue abierta al pasar la medianoche. */
    private val hoy = MutableStateFlow(reloj.hoy())
    fun alVolver() { hoy.value = reloj.hoy() }

    val ui: StateFlow<InicioUi> = combine(pesos.pesos(), medidas.medidas(), medidas.tipos(), ajustes.ajustes, hoy) { ps, ms, tipos, a, hoy ->
        val f = a.formato()
        val ultimo = ps.firstOrNull()
        val anterior = ps.getOrNull(1)
        InicioUi(
            cargando = false,
            ultimoId = ultimo?.id,
            ultimo = ultimo?.let { f.peso(it.gramos) },
            gramos = ultimo?.gramos ?: 0,
            fecha = ultimo?.let { textoFecha(it.fecha, it.hora, hoy) }.orEmpty(),
            variacion = if (ultimo != null && anterior != null) textoVariacion(f.diferencia(TIPO_PESO, ultimo.gramos - anterior.gramos), anterior.fecha, hoy) else null,
            textoBoton = if (ultimo?.fecha == hoy) "Editar el peso de hoy" else "Apuntar el peso de hoy",
            recientes = ps.take(RECIENTES).mapIndexed { i, p ->
                PesoReciente(p.id, fechaCabecera(p.fecha, hoy), f.peso(p.gramos), ps.getOrNull(i + 1)?.let { f.diferencia(TIPO_PESO, p.gramos - it.gramos) })
            },
            medidas = tipos.filter { it.visible }.mapNotNull { t ->
                ms.firstOrNull { it.tipoId == t.id }?.let { UltimaMedida(it.id, t.nombre, f.longitud(it.decimasMm), fechaCabecera(it.fecha, hoy)) }
            },
            formato = f,
            primerRegistro = listOfNotNull(ps.lastOrNull()?.fecha, ms.lastOrNull()?.fecha).minOrNull(),
        )
    }.combine(ajustes.ultimaCopia) { u, copia ->
        u.copy(avisoCopia = convieneCopia(copia?.let(LocalDate::ofEpochDay), u.primerRegistro, reloj.hoy()))
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InicioUi())

    private companion object { const val RECIENTES = 5 }
}
