package io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.Copia
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaCifrada
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaInvalida
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaLocal
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.guardarCopiaPrevia
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

data class CopiaPrevia(val archivo: File, val motivo: String, val fecha: Long)

data class EstadoDatos(
    val ocupado: Boolean = false,
    val mensaje: String? = null,
    val esError: Boolean = false,
    /** Copia ya leída y comprobada, a falta de confirmar. */
    val porRestaurar: Copia? = null,
    /** Se ha elegido una copia protegida y falta su contraseña. */
    val pideContrasena: Boolean = false,
    val previas: List<CopiaPrevia> = emptyList(),
)

@HiltViewModel
class DatosViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val copia: CopiaLocal,
    private val ajustes: AjustesRepo,
    private val reloj: Reloj,
    private val guardado: SavedStateHandle,
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoDatos())
    val estado: StateFlow<EstadoDatos> = _estado
    /** Días desde la última copia en archivo; nulo si no hay ninguna. */
    val dias: StateFlow<Long?> = ajustes.ultimaCopia.map { it?.let { d -> reloj.hoy().toEpochDay() - d } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private var elegida: ByteArray? = null

    init { viewModelScope.launch { leerPrevias() } }

    fun nombreArchivo(): String = "KiloTrazo_copia_${LocalDateTime.of(reloj.hoy(), reloj.hora()).format(FORMATO)}.kilotrazo"

    /** Solo en memoria: una contraseña no debe quedar escrita en ningún sitio. */
    private var clave: String? = null

    /** Antes de elegir dónde se guarda. Se anota si la copia debía ir protegida, aunque Android cierre la app mientras tanto. */
    fun preparar(contrasena: String?) { clave = contrasena; guardado[PROTEGIDA] = contrasena != null }

    fun guardar(destino: Uri) = trabajar {
        val contrasena = clave
        clave = null
        if (guardado.get<Boolean>(PROTEGIDA) == true && contrasena == null) {
            // Se ha perdido la contraseña: nunca se guarda sin proteger lo que se pidió protegido.
            withContext(Dispatchers.IO) { runCatching { DocumentsContract.deleteDocument(ctx.contentResolver, destino) } }
            throw CopiaInvalida("No se ha guardado la copia porque Android cerró la app a medias. Vuelve a escribir la contraseña.")
        }
        val bytes = copia.exportar(reloj.ahoraMs(), contrasena)
        withContext(Dispatchers.IO) { ctx.contentResolver.openOutputStream(destino, "wt")!!.use { it.write(bytes) } }
        ajustes.ultimaCopiaLocal(reloj.hoy().toEpochDay())
        "Copia guardada"
    }

    fun abrir(origen: Uri) = trabajar {
        val bytes = withContext(Dispatchers.IO) { ctx.contentResolver.openInputStream(origen)!!.use { it.readBytes() } }
        elegida = bytes
        leerElegida(null)
        null
    }

    fun conContrasena(clave: String) = trabajar { leerElegida(clave); null }

    fun abrirPrevia(p: CopiaPrevia) = trabajar {
        elegida = withContext(Dispatchers.IO) { p.archivo.readBytes() }
        leerElegida(null)
        null
    }

    private suspend fun leerElegida(clave: String?) {
        val bytes = elegida ?: return
        try {
            val c = withContext(Dispatchers.Default) { copia.leer(bytes, clave) }
            _estado.value = _estado.value.copy(porRestaurar = c, pideContrasena = false)
        } catch (e: CopiaCifrada) {
            _estado.value = _estado.value.copy(pideContrasena = true)
        }
    }

    /** Antes se guarda en el móvil una copia de lo que hay, para poder volver atrás. */
    fun confirmar() {
        val c = _estado.value.porRestaurar ?: return
        trabajar {
            val ahora = reloj.ahoraMs()
            val actual = copia.exportar(ahora)
            withContext(Dispatchers.IO) { guardarCopiaPrevia(ctx.filesDir, "antes_de_restaurar_$ahora.kilotrazo", actual) }
            copia.restaurar(c)
            cancelar()
            leerPrevias()
            "Copia restaurada"
        }
    }

    fun cancelar() { elegida = null; _estado.value = _estado.value.copy(porRestaurar = null, pideContrasena = false) }

    private suspend fun leerPrevias() {
        val previas = withContext(Dispatchers.IO) {
            File(ctx.filesDir, "copias").listFiles().orEmpty().mapNotNull { f -> PREVIA.find(f.name)?.let { CopiaPrevia(f, it.groupValues[1], it.groupValues[2].toLong()) } }
        }
        _estado.value = _estado.value.copy(previas = previas.sortedByDescending { it.fecha })
    }

    /** [accion] devuelve el mensaje final, o nulo si no hay nada que decir. */
    private fun trabajar(accion: suspend () -> String?) {
        if (_estado.value.ocupado) return
        _estado.value = _estado.value.copy(ocupado = true, mensaje = null, esError = false)
        viewModelScope.launch {
            val (mensaje, error) = try {
                accion() to false
            } catch (e: CancellationException) {
                throw e
            } catch (e: CopiaInvalida) {
                e.message to true
            } catch (e: Exception) {
                "No se ha podido completar. Comprueba el archivo e inténtalo de nuevo." to true
            }
            _estado.value = _estado.value.copy(ocupado = false, mensaje = mensaje, esError = error)
        }
    }

    private companion object {
        const val PROTEGIDA = "copia_protegida"
        val FORMATO: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm")
        val PREVIA = Regex("""antes_de_(restaurar|actualizar)_(\d+)\.kilotrazo""")
    }
}
