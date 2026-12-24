package io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes

import android.content.Context
import android.content.pm.PackageInstaller
import android.net.ConnectivityManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.alexcorrea2001lemon.kilotrazo.BuildConfig
import io.github.alexcorrea2001lemon.kilotrazo.data.actualizar.Actualizador
import io.github.alexcorrea2001lemon.kilotrazo.data.actualizar.EstadoActualizacion
import io.github.alexcorrea2001lemon.kilotrazo.data.actualizar.Instalador
import io.github.alexcorrea2001lemon.kilotrazo.data.actualizar.Lanzamiento
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaLocal
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiasPrevias
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed interface EstadoPantallaActualizar {
    data object Inicial : EstadoPantallaActualizar
    data object Comprobando : EstadoPantallaActualizar
    data object AlDia : EstadoPantallaActualizar
    data class Disponible(val etiqueta: String, val notas: String) : EstadoPantallaActualizar
    data class Descargando(val progreso: Float) : EstadoPantallaActualizar
    data object NecesitaPermiso : EstadoPantallaActualizar
    data object Instalando : EstadoPantallaActualizar
    data class Error(val mensaje: String) : EstadoPantallaActualizar
}

/** Si se cancela, la actualización sigue ahí; cualquier otro final es un fallo. */
internal fun trasInstalar(resultado: Int, l: Lanzamiento): EstadoPantallaActualizar =
    if (resultado == PackageInstaller.STATUS_FAILURE_ABORTED) EstadoPantallaActualizar.Disponible(l.etiqueta, l.notas)
    else EstadoPantallaActualizar.Error("No se pudo instalar la actualización.")

@HiltViewModel
class ActualizarViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val actualizador: Actualizador,
    private val ajustes: AjustesRepo,
    private val copia: CopiaLocal,
    private val copiasPrevias: CopiasPrevias,
    private val reloj: Reloj,
) : ViewModel() {
    private val _estado = MutableStateFlow<EstadoPantallaActualizar>(EstadoPantallaActualizar.Inicial)
    val estado = _estado.asStateFlow()
    private var lanzamiento: Lanzamiento? = null

    init {
        viewModelScope.launch {
            Instalador.resultados.collect { r -> lanzamiento?.let { if (_estado.value == EstadoPantallaActualizar.Instalando) _estado.value = trasInstalar(r, it) } }
        }
    }

    fun comprobar() = viewModelScope.launch {
        _estado.value = EstadoPantallaActualizar.Comprobando
        _estado.value = when (val e = actualizador.comprobar()) {
            EstadoActualizacion.AlDia -> { ajustes.versionDisponible(null); EstadoPantallaActualizar.AlDia }
            is EstadoActualizacion.NoSePudoComprobar -> EstadoPantallaActualizar.Error(e.motivo)
            is EstadoActualizacion.Disponible -> {
                lanzamiento = e.lanzamiento
                ajustes.versionDisponible(e.lanzamiento.etiqueta)
                EstadoPantallaActualizar.Disponible(e.lanzamiento.etiqueta, e.lanzamiento.notas)
            }
        }
    }

    fun abrirPermiso() = Instalador.abrirPermiso(context)

    fun actualizar() = viewModelScope.launch {
        val l = lanzamiento ?: return@launch
        if (BuildConfig.DEBUG) {
            _estado.value = EstadoPantallaActualizar.Error("La versión de pruebas no se puede actualizar sola. Instala la versión publicada.")
            return@launch
        }
        val cm = context.getSystemService(ConnectivityManager::class.java)
        if (ajustes.ajustes.first().actualizacionesSoloWifi && cm.isActiveNetworkMetered) {
            _estado.value = EstadoPantallaActualizar.Error("Conéctate a una red Wi-Fi o desactiva «Descargar solo con Wi-Fi».")
            return@launch
        }
        if (!Instalador.puedeInstalar(context)) {
            _estado.value = EstadoPantallaActualizar.NecesitaPermiso
            Instalador.abrirPermiso(context)
            return@launch
        }
        _estado.value = EstadoPantallaActualizar.Descargando(0f)
        actualizador.descargar(l) { p -> _estado.value = EstadoPantallaActualizar.Descargando(p) }.fold(
            onSuccess = { apk ->
                val firmaOk = withContext(Dispatchers.IO) { Instalador.mismaFirma(context, apk) }
                if (!firmaOk) {
                    apk.delete()
                    _estado.value = EstadoPantallaActualizar.Error("La actualización no está firmada por KiloTrazo. No se instalará.")
                } else {
                    _estado.value = EstadoPantallaActualizar.Instalando
                    runCatching {
                        // Antes de instalar se guarda en el móvil una copia de todo.
                        val ahora = reloj.ahoraMs()
                        val bytes = copia.exportar(ahora)
                        withContext(Dispatchers.IO) { copiasPrevias.guardar("actualizar", ahora, bytes); Instalador.instalar(context, apk) }
                    }.onFailure {
                        apk.delete()
                        _estado.value = EstadoPantallaActualizar.Error("No se pudo instalar la actualización.")
                    }
                }
            },
            onFailure = { _estado.value = EstadoPantallaActualizar.Error(it.message ?: "No se pudo descargar.") },
        )
    }
}
