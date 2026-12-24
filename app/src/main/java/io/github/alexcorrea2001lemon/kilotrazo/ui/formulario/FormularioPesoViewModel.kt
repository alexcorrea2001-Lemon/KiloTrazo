package io.github.alexcorrea2001lemon.kilotrazo.ui.formulario

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.db.PesoEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DatosPeso
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PesosRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoGuardar
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.ajustarDecima
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.esCambioRaro
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.leerPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.teclear
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

/** Preguntas antes de guardar. */
sealed interface AvisoForm {
    data class CambioRaro(val cercano: PesoEntity) : AvisoForm
    data class Ocupado(val existente: PesoEntity) : AvisoForm
}

data class EstadoFormPeso(
    val id: String? = null,
    val texto: String = "",
    val cursor: Int = 0,
    /** El texto es el último peso, no algo apuntado ese día. */
    val esSugerencia: Boolean = false,
    /** Aún no se ha tocado: la primera cifra lo sustituye entero, como si estuviera seleccionado. */
    val intacto: Boolean = false,
    val fecha: LocalDate = LocalDate.ofEpochDay(0),
    val hora: LocalTime? = null,
    val notas: String = "",
    val unidad: UnidadPeso = UnidadPeso.KG,
    val hoy: LocalDate = LocalDate.ofEpochDay(0),
    val error: String? = null,
    val aviso: AvisoForm? = null,
    val guardando: Boolean = false,
    val cargado: Boolean = false,
)

@HiltViewModel
class FormularioPesoViewModel @Inject constructor(
    private val guardado: SavedStateHandle,
    private val repo: PesosRepo,
    private val ajustes: AjustesRepo,
    private val reloj: Reloj,
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoFormPeso())
    val estado: StateFlow<EstadoFormPeso> = _estado

    /** Se emite una vez, al guardar. */
    private val _hecho = Channel<Deshacer>(Channel.BUFFERED)
    val hecho: Flow<Deshacer> = _hecho.receiveAsFlow()

    init { viewModelScope.launch { cargar() } }

    private suspend fun cargar() {
        val unidad = ajustes.ajustes.first().unidadPeso
        val hoy = reloj.hoy()
        val base = EstadoFormPeso(unidad = unidad, hoy = hoy, cargado = true)
        if (guardado.get<Boolean>(EMPEZADO) == true) { // Android cerró la app a medio escribir
            val texto = guardado.get<String>(TEXTO).orEmpty()
            _estado.value = base.copy(
                id = guardado[ID_EDITADO], texto = texto, cursor = texto.length, esSugerencia = guardado[SUGERENCIA] ?: false, intacto = guardado[INTACTO] ?: false,
                fecha = LocalDate.ofEpochDay(guardado.get<Long>(FECHA)!!), hora = guardado.get<Int>(HORA)?.let { LocalTime.of(it / 60, it % 60) },
                notas = guardado.get<String>(NOTAS).orEmpty(),
            )
            return
        }
        val pedida = guardado.get<String>("fecha")?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val fecha = pedida?.takeIf { it <= hoy } ?: hoy
        val existente = guardado.get<String>("id")?.takeIf { it.isNotBlank() }?.let { repo.obtener(it) } ?: repo.enFecha(fecha)
        val sugerencia = if (existente == null) repo.masCercano(fecha, null) else null
        val texto = (existente ?: sugerencia)?.let { formatearPeso(it.gramos, unidad, conUnidad = false) }.orEmpty()
        cambiar {
            base.copy(
                id = existente?.id, texto = texto, cursor = texto.length, esSugerencia = sugerencia != null, intacto = texto.isNotEmpty(),
                fecha = existente?.fecha ?: fecha, hora = if (existente != null) existente.hora else horaDe(fecha), notas = existente?.notas.orEmpty(),
            )
        }
    }

    /** La hora de ahora solo tiene sentido hoy. */
    private fun horaDe(f: LocalDate): LocalTime? = if (f == reloj.hoy()) reloj.hora() else null

    private fun cambiar(f: (EstadoFormPeso) -> EstadoFormPeso) {
        val e = f(_estado.value)
        _estado.value = e
        guardado[EMPEZADO] = true
        guardado[ID_EDITADO] = e.id; guardado[TEXTO] = e.texto; guardado[SUGERENCIA] = e.esSugerencia; guardado[INTACTO] = e.intacto
        guardado[FECHA] = e.fecha.toEpochDay(); guardado[HORA] = e.hora?.let { it.hour * 60 + it.minute }; guardado[NOTAS] = e.notas
    }

    /** Cifras, «,», «⌫», y «+» y «−» para mover una décima. */
    fun teclear(tecla: String) = cambiar { e ->
        val (texto, cursor) = when {
            tecla == "+" || tecla == "−" -> ajustarDecima(e.texto, if (tecla == "+") 1 else -1).let { it to it.length }
            e.intacto && tecla != "⌫" -> teclear("", 0, tecla).let { it.texto to it.cursor }
            else -> teclear(e.texto, e.cursor, tecla).let { it.texto to it.cursor }
        }
        e.copy(texto = texto, cursor = cursor, esSugerencia = false, intacto = false, error = null)
    }

    fun cursor(posicion: Int) = cambiar { it.copy(cursor = posicion.coerceIn(0, it.texto.length), esSugerencia = false, intacto = false) }
    fun fecha(f: LocalDate) = cambiar { it.copy(fecha = f, hora = if (it.id == null) horaDe(f) else it.hora, error = null) }
    fun hora(h: LocalTime?) = cambiar { it.copy(hora = h) }
    fun notas(n: String) = cambiar { it.copy(notas = n) }
    fun cerrarAviso() = cambiar { it.copy(aviso = null) }

    /** Pasa a corregir el registro que ya había ese día. */
    fun abrirExistente(p: PesoEntity) = cambiar { e ->
        val texto = formatearPeso(p.gramos, e.unidad, conUnidad = false)
        e.copy(id = p.id, texto = texto, cursor = texto.length, esSugerencia = false, intacto = true, fecha = p.fecha, hora = p.hora, notas = p.notas, aviso = null)
    }

    fun guardar(confirmado: Boolean = false, sustituir: Boolean = false) {
        val e = _estado.value
        if (e.guardando || !e.cargado) return
        val gramos = leerPeso(e.texto, e.unidad).getOrElse { x -> _estado.value = e.copy(error = x.message, aviso = null); return }
        _estado.value = e.copy(guardando = true, error = null, aviso = null)
        viewModelScope.launch {
            val cercano = repo.masCercano(e.fecha, e.id)
            if (!confirmado && esCambioRaro(gramos, cercano?.gramos)) return@launch preguntar(AvisoForm.CambioRaro(cercano!!))
            when (val r = repo.guardar(DatosPeso(e.fecha, e.hora, gramos, e.notas), e.id, sustituir)) {
                // «guardando» se queda en true: ya está hecho y otro toque no debe guardar de nuevo.
                is ResultadoGuardar.Guardado -> _hecho.send(r.deshacer)
                is ResultadoGuardar.DiaOcupado -> preguntar(repo.obtener(r.existentes.first())?.let(AvisoForm::Ocupado))
                ResultadoGuardar.FechaFutura -> _estado.value = _estado.value.copy(guardando = false, error = "La fecha no puede ser futura")
            }
        }
    }

    private fun preguntar(a: AvisoForm?) { _estado.value = _estado.value.copy(guardando = false, aviso = a) }

    private companion object {
        const val EMPEZADO = "s_empezado"
        const val ID_EDITADO = "s_id"
        const val TEXTO = "s_texto"
        const val SUGERENCIA = "s_sugerencia"
        const val INTACTO = "s_intacto"
        const val FECHA = "s_fecha"
        const val HORA = "s_hora"
        const val NOTAS = "s_notas"
    }
}
