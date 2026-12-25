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
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.decimasDe
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.esCambioRaro
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.leerPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.limpiarValor
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.textoDecimas
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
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
    /** El registro que se corrige; nulo si es nuevo. */
    val id: String? = null,
    /** Se abrió un registro concreto: cambiar la fecha lo mueve. Si no, cambiar la fecha es elegir otro día. */
    val fijo: Boolean = false,
    val texto: String = "",
    /** El texto es el último peso, no algo apuntado ese día. */
    val esSugerencia: Boolean = false,
    /** Aún no se ha tocado: al guardar se conserva el valor exacto. */
    val intacto: Boolean = false,
    /** Valor exacto de un texto intacto: 172,84 lb es un redondeo de 78 400 g y no debe volver a guardarse redondeado. */
    val gramosIntactos: Int = 0,
    val fecha: LocalDate = LocalDate.ofEpochDay(0),
    val hora: LocalTime? = null,
    val notas: String = "",
    val notasTocadas: Boolean = false,
    val unidad: UnidadPeso = UnidadPeso.KG,
    /** Valores ocultos: no se enseña nada que no haya escrito la persona ahora mismo. */
    val discreto: Boolean = false,
    val hoy: LocalDate = LocalDate.ofEpochDay(0),
    val error: String? = null,
    val aviso: AvisoForm? = null,
    val guardando: Boolean = false,
    val cargado: Boolean = false,
) {
    val tapado get() = discreto && intacto

    /** Dónde está la cinta, en décimas de la unidad. Sin nada escrito, en un punto cualquiera: no se guarda hasta moverla. */
    val decimas: Float get() = decimasDe(texto)?.toFloat() ?: inicial.toFloat()
    val inicial get() = if (unidad == UnidadPeso.KG) 700 else 1_540
    /** Con los valores ocultos la cinta no se pone donde está el peso: por su posición se sabría. */
    val posicionCinta get() = if (tapado) inicial.toFloat() else decimas
    /** Solo pesos que se pueden guardar: de 2 a 500 kg. */
    val limites get() = if (unidad == UnidadPeso.KG) 20..5_000 else 45..11_023
    val sePuedeGuardar get() = cargado && !guardando && texto.isNotEmpty()
}

@HiltViewModel
class FormularioPesoViewModel @Inject constructor(
    private val guardado: SavedStateHandle,
    private val repo: PesosRepo,
    private val ajustes: AjustesRepo,
    private val reloj: Reloj,
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoFormPeso())
    val estado: StateFlow<EstadoFormPeso> = _estado

    /** Los días que ya tienen un peso: se marcan al elegir la fecha. */
    val conPeso: StateFlow<Set<LocalDate>> = repo.pesos().map { l -> l.mapTo(HashSet()) { it.fecha } }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** Se emite una vez, al guardar. */
    private val _hecho = Channel<Deshacer>(Channel.BUFFERED)
    val hecho: Flow<Deshacer> = _hecho.receiveAsFlow()

    /** Lectura del día elegido. Guardar la espera. */
    private var carga: Job? = null

    init { viewModelScope.launch { cargar() } }

    private suspend fun cargar() {
        val a = ajustes.ajustes.first()
        val hoy = reloj.hoy()
        val base = EstadoFormPeso(unidad = a.unidadPeso, discreto = a.modoDiscreto, hoy = hoy, cargado = true)
        if (guardado.get<Boolean>(EMPEZADO) == true) { // Android cerró la app a medio escribir
            val texto = guardado.get<String>(TEXTO).orEmpty()
            _estado.value = base.copy(
                id = guardado[ID_EDITADO], fijo = guardado[FIJO] ?: false, texto = texto,
                esSugerencia = guardado[SUGERENCIA] ?: false, intacto = guardado[INTACTO] ?: false, gramosIntactos = guardado[GRAMOS] ?: 0,
                fecha = LocalDate.ofEpochDay(guardado.get<Long>(FECHA)!!), hora = guardado.get<Int>(HORA)?.let { LocalTime.of(it / 60, it % 60) },
                notas = guardado.get<String>(NOTAS).orEmpty(), notasTocadas = guardado[NOTAS_TOCADAS] ?: false,
                // La unidad con la que se escribió: el texto solo tiene sentido con ella.
                unidad = guardado.get<String>(UNIDAD)?.let { u -> UnidadPeso.entries.firstOrNull { it.name == u } } ?: a.unidadPeso,
            )
            return
        }
        val concreto = guardado.get<String>("id")?.takeIf { it.isNotBlank() }?.let { repo.obtener(it) }
        if (concreto != null) return cambiar { base.con(concreto).copy(fijo = true) }
        val pedida = guardado.get<String>("fecha")?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val fecha = pedida?.takeIf { it <= hoy } ?: hoy
        val (existente, sugerencia) = leerDia(fecha)
        cambiar { base.copy(fecha = fecha).conDia(existente, sugerencia) }
    }

    private suspend fun leerDia(f: LocalDate): Pair<PesoEntity?, PesoEntity?> = repo.enFecha(f).let { it to if (it == null) repo.masCercano(f, null) else null }

    private fun EstadoFormPeso.conValor(p: PesoEntity?, sugerencia: Boolean): EstadoFormPeso {
        val t = p?.let { formatearPeso(it.gramos, unidad, conUnidad = false) }.orEmpty()
        return copy(texto = t, esSugerencia = sugerencia && p != null, intacto = p != null, gramosIntactos = p?.gramos ?: 0)
    }

    private fun EstadoFormPeso.con(p: PesoEntity) = conValor(p, sugerencia = false).copy(id = p.id, fecha = p.fecha, hora = p.hora, notas = p.notas, notasTocadas = false)

    /** Lo que hay ese día o, si no hay nada, un registro nuevo que parte del peso más cercano. */
    private fun EstadoFormPeso.conDia(existente: PesoEntity?, sugerencia: PesoEntity?): EstadoFormPeso =
        if (existente != null) con(existente)
        else conValor(sugerencia.takeUnless { discreto }, sugerencia = true).copy(id = null, hora = horaDe(fecha), notas = "", notasTocadas = false)

    /** La hora de ahora solo tiene sentido hoy. */
    private fun horaDe(f: LocalDate): LocalTime? = if (f == reloj.hoy()) reloj.hora() else null

    private fun cambiar(f: (EstadoFormPeso) -> EstadoFormPeso) {
        val e = f(_estado.value)
        guardado[EMPEZADO] = true
        guardado[ID_EDITADO] = e.id; guardado[FIJO] = e.fijo; guardado[TEXTO] = e.texto; guardado[SUGERENCIA] = e.esSugerencia
        guardado[INTACTO] = e.intacto; guardado[GRAMOS] = e.gramosIntactos; guardado[UNIDAD] = e.unidad.name
        guardado[FECHA] = e.fecha.toEpochDay(); guardado[HORA] = e.hora?.let { it.hour * 60 + it.minute }
        guardado[NOTAS] = e.notas; guardado[NOTAS_TOCADAS] = e.notasTocadas
        _estado.value = e // lo último: quien ve el estado nuevo ya lo tiene guardado
    }

    /** Al volver a la app puede ser otro día: «Hoy» debe serlo de verdad. La fecha elegida no cambia. */
    fun alVolver() {
        if (!_estado.value.cargado) return
        cambiar { it.copy(hoy = reloj.hoy()) }
        // Al salir se vuelven a ocultar los valores que se mostraron con la huella.
        viewModelScope.launch { val oculto = ajustes.ajustes.first().modoDiscreto; cambiar { it.copy(discreto = oculto) } }
    }

    /** Lo escrito con el teclado del móvil. */
    fun escribir(texto: String) = poner { limpiarValor(texto) }

    /** Botones − y +. Ajustar un valor oculto lo enseñaría, así que no hacen nada. */
    fun ajustar(pasos: Int) = poner { e -> if (e.tapado) null else ajustarDecima(e.texto.ifEmpty { textoDecimas(e.inicial) }, pasos) }

    /** La cinta se ha parado en esta décima. */
    fun deslizar(decimas: Int) = poner { e -> if (e.tapado) null else textoDecimas(decimas) }

    private fun poner(nuevo: (EstadoFormPeso) -> String?) = cambiar { e -> if (e.guardando) e else nuevo(e)?.let { e.copy(texto = it, esSugerencia = false, intacto = false, error = null) } ?: e }

    fun fecha(f: LocalDate) {
        val e = _estado.value
        if (e.fijo) return cambiar { it.copy(fecha = f, error = null) }
        // Se elige otro día: deja de corregirse el registro del anterior.
        cambiar { it.copy(id = null, fecha = f, hora = horaDe(f), error = null) }
        carga?.cancel()
        carga = viewModelScope.launch {
            val (existente, sugerencia) = leerDia(f)
            cambiar { x ->
                when {
                    x.intacto || x.texto.isEmpty() -> x.conDia(existente, sugerencia).let { if (x.notasTocadas) it.copy(notas = x.notas, notasTocadas = true) else it }
                    // Con algo ya escrito no se pisa nada: si el día está ocupado, se pregunta al guardar.
                    x.notasTocadas -> x
                    else -> x.copy(notas = "")
                }
            }
        }
    }

    fun hora(h: LocalTime?) = cambiar { it.copy(hora = h) }
    fun notas(n: String) = cambiar { it.copy(notas = n, notasTocadas = true) }
    fun cerrarAviso() = cambiar { it.copy(aviso = null) }

    /** Pasa a corregir el registro que ya había ese día. */
    fun abrirExistente(p: PesoEntity) = cambiar { it.con(p).copy(aviso = null) }

    fun guardar(confirmado: Boolean = false, sustituir: Boolean = false) {
        if (_estado.value.let { it.guardando || !it.cargado }) return
        _estado.value = _estado.value.copy(guardando = true, error = null, aviso = null)
        viewModelScope.launch { carga?.join(); guardarAhora(confirmado, sustituir) }
    }

    private suspend fun guardarAhora(confirmado: Boolean, sustituir: Boolean) {
        val e = _estado.value
        val gramos = if (e.intacto) e.gramosIntactos else leerPeso(e.texto, e.unidad).getOrElse { x -> return fallo(x.message) }
        val cercano = repo.masCercano(e.fecha, e.id)
        if (!confirmado && !e.intacto && esCambioRaro(gramos, cercano?.gramos)) return preguntar(AvisoForm.CambioRaro(cercano!!))
        when (val r = repo.guardar(DatosPeso(e.fecha, e.hora, gramos, e.notas), e.id, sustituir)) {
            // «guardando» se queda en true: ya está hecho y otro toque no debe guardar de nuevo.
            is ResultadoGuardar.Guardado -> _hecho.send(r.deshacer)
            is ResultadoGuardar.DiaOcupado -> preguntar(repo.obtener(r.existentes.first())?.let(AvisoForm::Ocupado))
            ResultadoGuardar.FechaFutura -> fallo("La fecha no puede ser futura")
            ResultadoGuardar.NoExiste -> fallo("Ese registro ya no existe")
        }
    }

    private fun fallo(mensaje: String?) { _estado.value = _estado.value.copy(guardando = false, error = mensaje) }
    private fun preguntar(a: AvisoForm?) { _estado.value = _estado.value.copy(guardando = false, aviso = a) }

    private companion object {
        const val EMPEZADO = "s_empezado"
        const val ID_EDITADO = "s_id"
        const val FIJO = "s_fijo"
        const val TEXTO = "s_texto"
        const val SUGERENCIA = "s_sugerencia"
        const val INTACTO = "s_intacto"
        const val GRAMOS = "s_gramos"
        const val UNIDAD = "s_unidad"
        const val FECHA = "s_fecha"
        const val HORA = "s_hora"
        const val NOTAS = "s_notas"
        const val NOTAS_TOCADAS = "s_notas_tocadas"
    }
}
