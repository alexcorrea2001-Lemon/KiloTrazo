package io.github.alexcorrea2001lemon.kilotrazo.ui.formulario

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.db.MedidaEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.MedidasRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoGuardar
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.leerLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

/** [anterior] es solo una referencia: «84,5 cm». [yaGuardada]: ese día ya tiene esta medida y se está corrigiendo. */
data class CampoMedida(
    val tipoId: String, val nombre: String, val texto: String = "", val anterior: String? = null,
    val error: String? = null, val yaGuardada: Boolean = false,
)

data class EstadoFormMedidas(
    /** Si se corrige una sola medida, su id. */
    val id: String? = null,
    val campos: List<CampoMedida> = emptyList(),
    val fecha: LocalDate = LocalDate.ofEpochDay(0),
    val hora: LocalTime? = null,
    val notas: String = "",
    val unidad: UnidadLongitud = UnidadLongitud.CM,
    /** Valores ocultos: no se enseña nada que no haya escrito la persona ahora mismo. */
    val discreto: Boolean = false,
    val hoy: LocalDate = LocalDate.ofEpochDay(0),
    /** Nombres de las medidas que ese día ya tienen valor: hay que decidir si se sustituyen. */
    val ocupadas: List<String> = emptyList(),
    val error: String? = null,
    val guardando: Boolean = false,
    val cargado: Boolean = false,
) {
    val puedeGuardar get() = cargado && !guardando && campos.any { it.texto.isNotBlank() || it.yaGuardada }
}

@HiltViewModel
class FormularioMedidasViewModel @Inject constructor(
    private val guardado: SavedStateHandle,
    private val repo: MedidasRepo,
    private val ajustes: AjustesRepo,
    private val reloj: Reloj,
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoFormMedidas())
    val estado: StateFlow<EstadoFormMedidas> = _estado

    private val _hecho = Channel<Deshacer>(Channel.BUFFERED)
    val hecho: Flow<Deshacer> = _hecho.receiveAsFlow()

    /** Lo que la persona ha escrito a mano (tipo → texto). Lo demás es lo que ya había y no se vuelve a guardar. */
    private val escritas = LinkedHashMap<String, String>()
    private var horaTocada = false
    private var notasTocadas = false
    /** Medidas de ese día que el formulario muestra para corregir (tipo → registro). */
    private var delDia: Map<String, MedidaEntity> = emptyMap()

    /** Lectura del día elegido. Guardar la espera: si no, usaría valores del día anterior. */
    private var carga: Job? = null

    init {
        viewModelScope.launch {
            cargar()
            // Desde «Elegir medidas» se pueden cambiar las medidas visibles y las unidades con el formulario abierto.
            combine(repo.tipos(), ajustes.ajustes.map { it.unidadLongitud to it.modoDiscreto }.distinctUntilChanged()) { t, a -> t to a }.collect { (tipos, a) ->
                val todas = repo.medidas().first()
                val e = _estado.value
                if (e.guardando) return@collect
                convertir(e.unidad, a.first)
                val visibles = tipos.filter { if (e.id != null) it.id in delDia else it.visible }
                val errores = e.campos.associate { it.tipoId to it.error }
                val base = e.copy(unidad = a.first, discreto = a.second, campos = visibles.map { CampoMedida(it.id, it.nombre, error = errores[it.id]) }, cargado = true)
                poner(base.copy(campos = rellenar(base, e.fecha, todas)))
            }
        }
    }

    private suspend fun cargar() {
        val hoy = reloj.hoy()
        val una = guardado.get<String>("id")?.takeIf { it.isNotBlank() }?.let { repo.obtener(it) }
        val pedida = guardado.get<String>("fecha")?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }?.takeIf { it <= hoy }
        val empezado = guardado.get<Boolean>(EMPEZADO) == true
        val fecha = if (empezado) LocalDate.ofEpochDay(guardado.get<Long>(FECHA)!!) else una?.fecha ?: pedida ?: hoy
        guardado.get<ArrayList<String>>(ESCRITAS)?.chunked(2)?.forEach { (t, v) -> escritas[t] = v }
        horaTocada = guardado[HORA_TOCADA] ?: false
        notasTocadas = guardado[NOTAS_TOCADAS] ?: false
        // Tras un cierre, solo se siguen corrigiendo las que ya se estaban corrigiendo. Con las demás se pregunta.
        val corrigiendo = guardado.get<ArrayList<String>>(CORRIGIENDO).orEmpty().toSet()
        delDia = if (una != null) mapOf(una.tipoId to una) else repo.enFecha(fecha).filter { it.tipoId !in escritas || it.id in corrigiendo }.associateBy { it.tipoId }
        _estado.value = EstadoFormMedidas(
            id = una?.id, fecha = fecha, hoy = hoy,
            hora = if (empezado) guardado.get<Int>(HORA)?.let { LocalTime.of(it / 60, it % 60) } else if (una != null) una.hora else horaDe(fecha),
            notas = if (empezado) guardado.get<String>(NOTAS).orEmpty() else una?.notas ?: notasComunes(),
            // La unidad con la que se escribió; si ha cambiado, lo escrito se convierte enseguida.
            unidad = guardado.get<String>(UNIDAD)?.let { u -> UnidadLongitud.entries.firstOrNull { it.name == u } } ?: ajustes.ajustes.first().unidadLongitud,
        )
    }

    private fun horaDe(f: LocalDate): LocalTime? = if (f == reloj.hoy()) reloj.hora() else null
    private fun notasComunes(): String = delDia.values.map { it.notas }.distinct().singleOrNull().orEmpty()

    /** «84» escrito en cm sigue siendo la misma medida si se pasa a pulgadas. */
    private fun convertir(de: UnidadLongitud, a: UnidadLongitud) {
        if (de != a) escritas.entries.forEach { x -> leerLongitud(x.value, de).onSuccess { x.setValue(formatearLongitud(it, a, conUnidad = false)) } }
    }

    /** Lo escrito a mano manda; si no, lo que ya hay ese día. */
    private fun rellenar(e: EstadoFormMedidas, fecha: LocalDate, todas: List<MedidaEntity>): List<CampoMedida> = e.campos.map { c ->
        val existente = delDia[c.tipoId]
        val anterior = todas.firstOrNull { it.tipoId == c.tipoId && it.fecha < fecha && it.id != existente?.id }
        c.copy(
            texto = escritas[c.tipoId] ?: existente?.takeUnless { e.discreto }?.let { formatearLongitud(it.decimasMm, e.unidad, conUnidad = false) }.orEmpty(),
            anterior = anterior?.takeUnless { e.discreto }?.let { formatearLongitud(it.decimasMm, e.unidad) }, yaGuardada = existente != null,
        )
    }

    private fun poner(e: EstadoFormMedidas) {
        _estado.value = e
        guardado[EMPEZADO] = true
        guardado[FECHA] = e.fecha.toEpochDay(); guardado[HORA] = e.hora?.let { it.hour * 60 + it.minute }; guardado[NOTAS] = e.notas
        guardado[HORA_TOCADA] = horaTocada; guardado[NOTAS_TOCADAS] = notasTocadas; guardado[UNIDAD] = e.unidad.name
        guardado[ESCRITAS] = ArrayList(escritas.flatMap { listOf(it.key, it.value) })
        guardado[CORRIGIENDO] = ArrayList(delDia.values.map { it.id })
    }

    fun escribir(tipoId: String, texto: String) {
        val limpio = texto.filter { it in '0'..'9' || it == ',' || it == '.' }.take(LARGO)
        escritas[tipoId] = limpio
        val e = _estado.value
        poner(e.copy(campos = e.campos.map { if (it.tipoId == tipoId) it.copy(texto = limpio, error = null) else it }, error = null))
    }

    /** Al volver a la app puede ser otro día: «Hoy» debe serlo de verdad. La fecha elegida no cambia. */
    fun alVolver() { if (_estado.value.cargado) poner(_estado.value.copy(hoy = reloj.hoy())) }

    fun fecha(f: LocalDate) {
        val e = _estado.value
        if (e.id != null) return poner(e.copy(fecha = f, error = null)) // al corregir una sola, cambiar la fecha la mueve
        horaTocada = false
        poner(e.copy(fecha = f, hora = horaDe(f), error = null))
        carga?.cancel()
        carga = viewModelScope.launch {
            val existentes = repo.enFecha(f)
            val todas = repo.medidas().first()
            // Desde aquí ya no se espera a nada: se parte del estado de este momento, no del de antes de leer.
            // Solo se corrigen las que se ven tal cual; si se había escrito otra cosa, al guardar se pregunta.
            delDia = existentes.filter { it.tipoId !in escritas }.associateBy { it.tipoId }
            poner(_estado.value.let { it.copy(campos = rellenar(it, f, todas), notas = if (notasTocadas) it.notas else notasComunes()) })
        }
    }

    fun hora(h: LocalTime?) { horaTocada = true; poner(_estado.value.copy(hora = h)) }
    fun notas(n: String) { notasTocadas = true; poner(_estado.value.copy(notas = n)) }
    fun cerrarAviso() = poner(_estado.value.copy(ocupadas = emptyList()))

    fun guardar(sustituir: Boolean = false) {
        if (_estado.value.let { it.guardando || !it.cargado }) return
        _estado.value = _estado.value.copy(guardando = true, ocupadas = emptyList(), error = null)
        viewModelScope.launch { carga?.join(); guardarAhora(sustituir) }
    }

    private suspend fun guardarAhora(sustituir: Boolean) {
        val e = _estado.value
        val leidos = e.campos.filter { c -> escritas[c.tipoId]?.isNotBlank() == true || (e.id != null && c.tipoId in escritas) }
            .associate { it.tipoId to leerLongitud(it.texto, e.unidad) }
        if (leidos.values.any { it.isFailure }) {
            return poner(e.copy(guardando = false, campos = e.campos.map { it.copy(error = leidos[it.tipoId]?.exceptionOrNull()?.message) }))
        }
        val valores = leidos.mapValues { it.value.getOrThrow() }
        val r = if (e.id != null) {
            val actual = delDia.values.single()
            repo.editar(e.id, e.fecha, e.hora, valores[actual.tipoId] ?: actual.decimasMm, e.notas, sustituir)
        } else {
            // Las que ya estaban solo se guardan si se han corregido o si se han cambiado la hora o las notas del día.
            val sinCorregir = if (horaTocada || notasTocadas) delDia.filterKeys { t -> t !in valores && e.campos.any { it.tipoId == t } }.mapValues { it.value.decimasMm } else emptyMap()
            if (valores.isEmpty() && delDia.isEmpty()) return poner(e.copy(guardando = false, error = "Rellena al menos una medida"))
            repo.guardar(
                e.fecha, e.hora, valores + sinCorregir, e.notas, editando = delDia.values.map { it.id }.toSet(), sustituir = sustituir,
                cambiarHora = horaTocada, cambiarNotas = notasTocadas,
            )
        }
        when (r) {
            // «guardando» se queda en true: ya está hecho y otro toque no debe guardar de nuevo.
            is ResultadoGuardar.Guardado -> _hecho.send(r.deshacer)
            is ResultadoGuardar.DiaOcupado -> {
                val tipos = r.existentes.mapNotNull { repo.obtener(it)?.tipoId }
                poner(_estado.value.copy(guardando = false, ocupadas = e.campos.filter { it.tipoId in tipos }.map { it.nombre }))
            }
            ResultadoGuardar.FechaFutura -> poner(_estado.value.copy(guardando = false, error = "La fecha no puede ser futura"))
            ResultadoGuardar.NoExiste -> poner(_estado.value.copy(guardando = false, error = "Ese registro ya no existe"))
        }
    }

    private companion object {
        const val LARGO = 7
        const val EMPEZADO = "s_empezado"
        const val ESCRITAS = "s_escritas"
        const val CORRIGIENDO = "s_corrigiendo"
        const val UNIDAD = "s_unidad"
        const val FECHA = "s_fecha"
        const val HORA = "s_hora"
        const val HORA_TOCADA = "s_hora_tocada"
        const val NOTAS = "s_notas"
        const val NOTAS_TOCADAS = "s_notas_tocadas"
    }
}
