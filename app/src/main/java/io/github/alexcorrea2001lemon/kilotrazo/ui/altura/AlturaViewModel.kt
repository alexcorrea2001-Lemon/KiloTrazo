package io.github.alexcorrea2001lemon.kilotrazo.ui.altura

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PesosRepo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.imcMilesimas
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.LIMITES_ALTURA
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearAltura
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.pulgadas
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.formato
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** [pasos]: centímetros o pulgadas. [elegida]: la persona la ha movido o ya estaba guardada; si no, el valor es solo un punto de partida. */
data class AlturaUi(
    val cargando: Boolean = true, val unidad: UnidadLongitud = UnidadLongitud.CM, val pasos: Int = 0, val limites: IntRange = 0..1,
    val elegida: Boolean = false, val texto: String = "", val imc: String? = null, val guardada: Boolean = false,
    /** Hay una altura guardada que no se enseña porque los valores están ocultos. */
    val oculta: Boolean = false,
)

@HiltViewModel
class AlturaViewModel @Inject constructor(private val guardado: SavedStateHandle, pesos: PesosRepo, private val ajustes: AjustesRepo) : ViewModel() {
    private val movida = MutableStateFlow(guardado.get<Int>(DECIMAS))
    private val _hecho = Channel<Unit>(Channel.BUFFERED)
    val hecho: Flow<Unit> = _hecho.receiveAsFlow()

    val ui: StateFlow<AlturaUi> = combine(pesos.pesos(), ajustes.ajustes, movida) { ps, a, movida ->
        val oculta = a.modoDiscreto && a.altura != null && movida == null
        val altura = movida ?: a.altura.takeUnless { a.modoDiscreto }
        val mostrada = altura ?: INICIAL
        AlturaUi(
            cargando = false, unidad = a.unidadLongitud, pasos = a.unidadLongitud.pasos(mostrada), limites = a.unidadLongitud.limites, elegida = altura != null,
            texto = formatearAltura(mostrada, a.unidadLongitud),
            imc = if (altura != null) ps.firstOrNull()?.let { a.formato().imc(imcMilesimas(it.gramos, altura)) } else null,
            guardada = a.altura != null, oculta = oculta,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AlturaUi())

    /** Ya se está cerrando: ni otro toque ni la inercia de la cinta cambian nada. */
    private var terminado = false

    fun mover(pasos: Int) {
        if (terminado) return
        val u = ui.value
        poner((pasos.coerceIn(u.limites) * u.unidad.decimas))
    }
    private fun poner(altura: Int) { guardado[DECIMAS] = altura; movida.value = altura }

    /** Sin moverla no cambia nada: 178 cm vistos en pulgadas no se guardan redondeados. */
    fun guardar() = terminar { movida.value?.let { ajustes.altura(it) } }
    fun quitar() = terminar { ajustes.altura(null) }
    private fun terminar(accion: suspend () -> Unit) {
        if (terminado) return
        terminado = true
        viewModelScope.launch { accion(); _hecho.send(Unit) }
    }

    private val UnidadLongitud.decimas get() = if (this == UnidadLongitud.CM) 100 else 254
    private fun UnidadLongitud.pasos(altura: Int) = if (this == UnidadLongitud.CM) (altura + 50) / 100 else pulgadas(altura)
    private val UnidadLongitud.limites get() = (LIMITES_ALTURA.first + decimas - 1) / decimas..LIMITES_ALTURA.last / decimas

    private companion object {
        const val DECIMAS = "altura"
        const val INICIAL = 17_000
    }
}
