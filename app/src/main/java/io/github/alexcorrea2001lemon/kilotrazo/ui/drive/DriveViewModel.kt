package io.github.alexcorrea2001lemon.kilotrazo.ui.drive

import android.content.Intent
import android.content.IntentSender
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.EstadoDrive
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.Modo
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.PermisoGoogle
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.ResultadoConexion
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.ResultadoSync
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.Sincronizador
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaCorta
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoFecha
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoHora
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.Conflicto
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.PesoHoja
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.esAntesDeVolver
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Formato
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Hecho
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.formato
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject

data class CopiaDrive(val id: String, val cuando: String)
/** Las dos versiones de un peso, ya escritas. */
data class ConflictoUi(val id: String, val movil: List<String>, val hoja: List<String>)

data class DriveUi(
    val cargando: Boolean = true,
    val e: EstadoDrive = EstadoDrive(),
    val trabajando: Boolean = false,
    val mensaje: String? = null,
    val esError: Boolean = false,
    /** null: no se están viendo. */
    val copias: List<CopiaDrive>? = null,
) {
    val ocupado get() = trabajando || e.ocupado
}

@HiltViewModel
class DriveViewModel @Inject constructor(
    private val drive: Sincronizador,
    private val permiso: PermisoGoogle,
    ajustes: AjustesRepo,
    private val reloj: Reloj,
    private val guardado: SavedStateHandle,
) : ViewModel() {
    private data class Propio(val trabajando: Boolean = false, val mensaje: String? = null, val esError: Boolean = false, val copias: List<CopiaDrive>? = null)
    private val propio = MutableStateFlow(Propio())

    val ui: StateFlow<DriveUi> = combine(drive.estado, propio) { e, p -> DriveUi(false, e, p.trabajando, p.mensaje, p.esError, p.copias) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DriveUi())
    /** null mientras se leen. */
    val conflictos: StateFlow<List<ConflictoUi>?> = combine(drive.conflictos, ajustes.ajustes) { l, a -> l.map { it.enTexto(a.formato()) } }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** La ventana de Google que hay que abrir. */
    private val _ventana = MutableStateFlow<IntentSender?>(null)
    val ventana: StateFlow<IntentSender?> = _ventana
    fun ventanaAbierta() { _ventana.value = null }

    /** [recuperar]: solo si en esa cuenta ya hay datos de la app. */
    fun conectar(elegirCarpeta: Boolean, recuperar: Boolean = false) = trabajar {
        // Android puede cerrar la app mientras se elige la carpeta.
        guardado[ELEGIR] = elegirCarpeta
        guardado[RECUPERAR] = recuperar
        seguir(permiso.conectar(drive.estado.first().cuenta, elegirCarpeta))
    }

    fun respuestaDeGoogle(datos: Intent?) = trabajar { seguir(permiso.resultado(datos)) }

    private suspend fun seguir(r: ResultadoConexion): Aviso? = when (r) {
        is ResultadoConexion.PideConsentimiento -> { _ventana.value = r.ventana.intentSender; null }
        ResultadoConexion.Cancelado -> null
        is ResultadoConexion.Error -> Aviso(r.mensaje, true)
        is ResultadoConexion.Conectado ->
            if (guardado.get<Boolean>(ELEGIR) == true && r.carpeta == null) Aviso("Google no ha dicho qué carpeta has elegido, así que todo sigue donde estaba. Puedes mover la carpeta de KiloTrazo desde Drive.", true)
            else { val recuperar = guardado.get<Boolean>(RECUPERAR) == true; guardado[ELEGIR] = false; contar(drive.conectar(r.carpeta, soloSiHayDatos = recuperar), if (recuperar) "Tus datos ya están en este móvil" else "Tus datos ya están en tu Drive") }
    }

    fun guardarAhora() = trabajar { contar(drive.sincronizar(copiaYa = true), "Todo guardado") }
    fun borrarLosQueFaltan() = trabajar { contar(drive.sincronizar(Modo.BORRAR_LOS_QUE_FALTAN), "Hecho. Están en la papelera") }
    fun reponerLosQueFaltan() = trabajar { contar(drive.sincronizar(Modo.REPONER_LOS_QUE_FALTAN), "Hecho. Vuelven a estar en la hoja") }
    fun notaLeida() { viewModelScope.launch { drive.notaLeida() } }
    fun soloWifi(v: Boolean) { viewModelScope.launch { drive.soloWifi(v) } }

    fun desconectar() = trabajar { drive.desconectar(); permiso.olvidar(); null }

    fun verCopias() = trabajar {
        val l = drive.copias().map { (a, f) -> CopiaDrive(a.id, cuando(f) + if (esAntesDeVolver(a.nombre)) ", antes de volver a otra copia" else "") }
        propio.value = propio.value.copy(copias = l)
        null
    }
    fun cerrarCopias() { propio.value = propio.value.copy(copias = null) }
    fun volverA(id: String) { cerrarCopias(); trabajar { contar(drive.volverA(id), "El móvil y la hoja están como en esa copia") } }

    /** Al resolver el último, se guarda en la hoja sin tener que pedirlo. */
    fun resolver(id: String, conMovil: Boolean) = trabajar {
        val problema = drive.resolver(id, conMovil)
        when {
            problema != null -> Aviso(problema, true)
            drive.conflictos.first().isEmpty() -> contar(drive.sincronizar(), "Todo guardado")
            else -> null
        }
    }

    private data class Aviso(val texto: String, val esError: Boolean)

    private fun contar(r: ResultadoSync, bien: String): Aviso? = when (r) {
        is ResultadoSync.Hecho -> if (r.conflictos == 0) Aviso(bien, false) else null
        // Ya se ve en la pantalla, con lo que se puede hacer.
        is ResultadoSync.Pregunta, ResultadoSync.NoConectado -> null
        is ResultadoSync.Fallo -> Aviso(r.mensaje, true)
    }

    private fun trabajar(accion: suspend () -> Aviso?) {
        if (propio.value.trabajando) return
        propio.value = propio.value.copy(trabajando = true, mensaje = null)
        viewModelScope.launch {
            val a = try {
                accion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Aviso("No se ha podido hablar con Google. Comprueba la conexión e inténtalo otra vez.", true)
            }
            propio.value = propio.value.copy(trabajando = false, mensaje = a?.texto, esError = a?.esError == true)
        }
    }

    fun cuando(ms: Long): String = cuando(LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault()))
    private fun cuando(t: LocalDateTime) = textoFecha(t.toLocalDate(), t.toLocalTime(), reloj.hoy())

    private fun Conflicto.enTexto(f: Formato) = ConflictoUi(id, lado(movil, f), lado(hoja, f))
    private fun lado(p: PesoHoja?, f: Formato): List<String> =
        if (p == null) listOf("Borrado") else listOfNotNull(f.peso(p.gramos), fechaCorta(p.fecha) + p.hora?.let { ", ${textoHora(it)}" }.orEmpty(), p.notas.takeIf { it.isNotEmpty() }?.let { "«$it»" })

    private companion object { const val ELEGIR = "eligiendo_carpeta"; const val RECUPERAR = "recuperando" }
}

/** Lo que se lee en la lista de Ajustes. */
internal fun resumenDrive(e: EstadoDrive): String = when {
    !e.conectado -> "Guarda tus pesos en tu Drive"
    e.reconectar -> "Google pide que vuelvas a dar permiso"
    e.faltan > 0 || e.conflictos > 0 -> "Hay algo que tienes que decidir"
    e.error != null -> "No se ha podido guardar la última vez"
    e.alDia -> "Al día"
    else -> "Hay cambios por guardar"
}
