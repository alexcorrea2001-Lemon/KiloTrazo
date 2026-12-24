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
import kotlinx.coroutines.flow.first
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
    val hoy: LocalDate = LocalDate.ofEpochDay(0),
    /** Nombres de las medidas que ese día ya tienen valor: hay que decidir si se sustituyen. */
    val ocupadas: List<String> = emptyList(),
    val error: String? = null,
    val guardando: Boolean = false,
    val cargado: Boolean = false,
) {
    val puedeGuardar get() = cargado && !guardando && campos.any { it.texto.isNotBlank() }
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

    /** Lo que la persona ha escrito a mano: al cambiar de día no se pisa. */
    private val escritas = LinkedHashMap<String, String>()
    /** Medidas de ese día que el formulario muestra para corregir (tipo → registro). */
    private var delDia: Map<String, MedidaEntity> = emptyMap()

    /** Lectura del día elegido. Guardar la espera: si no, usaría valores del día anterior. */
    private var carga: Job? = null

    init { viewModelScope.launch { cargar() } }

    private suspend fun cargar() {
        val unidad = ajustes.ajustes.first().unidadLongitud
        val hoy = reloj.hoy()
        val una = guardado.get<String>("id")?.takeIf { it.isNotBlank() }?.let { repo.obtener(it) }
        val pedida = guardado.get<String>("fecha")?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }?.takeIf { it <= hoy }
        val empezado = guardado.get<Boolean>(EMPEZADO) == true
        val fecha = if (empezado) LocalDate.ofEpochDay(guardado.get<Long>(FECHA)!!) else una?.fecha ?: pedida ?: hoy
        guardado.get<ArrayList<String>>(ESCRITAS)?.chunked(2)?.forEach { (t, v) -> escritas[t] = v }
        val tipos = repo.tipos().first().filter { if (una != null) it.id == una.tipoId else it.visible }
        delDia = if (una != null) mapOf(una.tipoId to una) else repo.enFecha(fecha).associateBy { it.tipoId }
        val e = EstadoFormMedidas(id = una?.id, campos = tipos.map { CampoMedida(it.id, it.nombre) }, unidad = unidad, hoy = hoy, cargado = true)
        poner(
            e.copy(
                fecha = fecha, campos = rellenar(e, fecha, repo.medidas().first()),
                hora = if (empezado) guardado.get<Int>(HORA)?.let { LocalTime.of(it / 60, it % 60) } else if (una != null) una.hora else horaDe(fecha),
                notas = if (empezado) guardado.get<String>(NOTAS).orEmpty() else una?.notas ?: notasComunes(),
            ),
        )
    }

    private fun horaDe(f: LocalDate): LocalTime? = if (f == reloj.hoy()) reloj.hora() else null
    private fun notasComunes(): String = delDia.values.map { it.notas }.distinct().singleOrNull().orEmpty()

    /** Lo escrito a mano manda; si no, lo que ya hay ese día. */
    private fun rellenar(e: EstadoFormMedidas, fecha: LocalDate, todas: List<MedidaEntity>): List<CampoMedida> {
        return e.campos.map { c ->
            val existente = delDia[c.tipoId]
            val anterior = todas.firstOrNull { it.tipoId == c.tipoId && it.fecha < fecha && it.id != existente?.id }
            c.copy(
                texto = escritas[c.tipoId] ?: existente?.let { formatearLongitud(it.decimasMm, e.unidad, conUnidad = false) }.orEmpty(),
                anterior = anterior?.let { formatearLongitud(it.decimasMm, e.unidad) }, yaGuardada = existente != null, error = null,
            )
        }
    }

    private fun poner(e: EstadoFormMedidas) {
        _estado.value = e
        guardado[EMPEZADO] = true
        guardado[FECHA] = e.fecha.toEpochDay(); guardado[HORA] = e.hora?.let { it.hour * 60 + it.minute }; guardado[NOTAS] = e.notas
        guardado[ESCRITAS] = ArrayList(escritas.flatMap { listOf(it.key, it.value) })
    }

    fun escribir(tipoId: String, texto: String) {
        val limpio = texto.filter { it.isDigit() || it == ',' || it == '.' }.take(LARGO)
        escritas[tipoId] = limpio
        val e = _estado.value
        poner(e.copy(campos = e.campos.map { if (it.tipoId == tipoId) it.copy(texto = limpio, error = null) else it }, error = null))
    }

    fun fecha(f: LocalDate) {
        val e = _estado.value
        poner(e.copy(fecha = f, hora = if (e.id == null) horaDe(f) else e.hora, error = null))
        if (e.id != null) return // al corregir una sola, cambiar la fecha la mueve
        carga?.cancel()
        carga = viewModelScope.launch {
            val existentes = repo.enFecha(f)
            val todas = repo.medidas().first()
            // Desde aquí ya no se espera a nada: se parte del estado de este momento, no del de antes de leer.
            // Solo se corrigen las que se ven tal cual; si se había escrito otra cosa, al guardar se pregunta.
            delDia = existentes.filter { it.tipoId !in escritas }.associateBy { it.tipoId }
            poner(_estado.value.let { it.copy(campos = rellenar(it, f, todas)) })
        }
    }

    fun hora(h: LocalTime?) = poner(_estado.value.copy(hora = h))
    fun notas(n: String) = poner(_estado.value.copy(notas = n))
    fun cerrarAviso() = poner(_estado.value.copy(ocupadas = emptyList()))

    fun guardar(sustituir: Boolean = false) {
        if (_estado.value.let { it.guardando || !it.cargado }) return
        _estado.value = _estado.value.copy(guardando = true, ocupadas = emptyList(), error = null)
        viewModelScope.launch { carga?.join(); guardarAhora(sustituir) }
    }

    private suspend fun guardarAhora(sustituir: Boolean) {
        val e = _estado.value
        val leidos = e.campos.filter { it.texto.isNotBlank() }.associate { it.tipoId to leerLongitud(it.texto, e.unidad) }
        if (leidos.values.any { it.isFailure }) {
            poner(e.copy(guardando = false, campos = e.campos.map { it.copy(error = leidos[it.tipoId]?.exceptionOrNull()?.message) }))
            return
        }
        if (leidos.isEmpty()) return poner(e.copy(guardando = false, error = "Rellena al menos una medida"))
        val valores = leidos.mapValues { it.value.getOrThrow() }
        val r = if (e.id != null) repo.editar(e.id, e.fecha, e.hora, valores.values.single(), e.notas, sustituir)
        else repo.guardar(e.fecha, e.hora, valores, e.notas, editando = delDia.values.map { it.id }.toSet(), sustituir = sustituir)
        when (r) {
            // «guardando» se queda en true: ya está hecho y otro toque no debe guardar de nuevo.
            is ResultadoGuardar.Guardado -> _hecho.send(r.deshacer)
            is ResultadoGuardar.DiaOcupado -> {
                val tipos = r.existentes.mapNotNull { repo.obtener(it)?.tipoId }
                poner(_estado.value.copy(guardando = false, ocupadas = e.campos.filter { it.tipoId in tipos }.map { it.nombre }))
            }
            ResultadoGuardar.FechaFutura -> poner(_estado.value.copy(guardando = false, error = "La fecha no puede ser futura"))
        }
    }

    private companion object {
        const val LARGO = 7
        const val EMPEZADO = "s_empezado"
        const val ESCRITAS = "s_escritas"
        const val FECHA = "s_fecha"
        const val HORA = "s_hora"
        const val NOTAS = "s_notas"
    }
}
