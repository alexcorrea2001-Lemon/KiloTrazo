package io.github.alexcorrea2001lemon.kilotrazo

import android.content.Context
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.alexcorrea2001lemon.kilotrazo.data.actualizar.Actualizador
import io.github.alexcorrea2001lemon.kilotrazo.data.actualizar.TrabajoActualizaciones
import io.github.alexcorrea2001lemon.kilotrazo.data.actualizar.esMasNueva
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.Ajustes
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiasPrevias
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.Sincronizador
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.TrabajoSync
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DeshacerRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.MedidasRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PapeleraRepo
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val ajustesRepo: AjustesRepo,
    private val medidas: MedidasRepo,
    private val papelera: PapeleraRepo,
    private val deshacer: DeshacerRepo,
    private val reloj: Reloj,
    private val actualizador: Actualizador,
    private val copiasPrevias: CopiasPrevias,
    drive: Sincronizador,
) : ViewModel() {
    /** Nulo mientras se leen los ajustes (la pantalla de inicio de Android sigue visible). */
    val ajustes: StateFlow<Ajustes?> = ajustesRepo.ajustes.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Va antes de init: lo usa la tarea que se lanza ahí. */
    private val turno = Mutex()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            medidas.prepararTipos()
            mantenimientoDiario()
            actualizador.limpiar()
            runCatching { copiasPrevias.cifrarAntiguas() }
            // Si ya está instalada la versión que se anunciaba (o una posterior), se quita el aviso.
            val anunciada = ajustesRepo.ajustes.first().versionDisponible
            if (anunciada != null && !esMasNueva(anunciada, BuildConfig.VERSION_NAME)) ajustesRepo.versionDisponible(null)
        }
        viewModelScope.launch {
            ajustesRepo.ajustes.map { it.buscarActualizaciones }.distinctUntilChanged().collect { TrabajoActualizaciones.programar(ctx, it && BuildConfig.SE_ACTUALIZA) }
        }
        viewModelScope.launch { drive.estado.map { it.conectado to it.soloWifi }.distinctUntilChanged().collect { (conectado, wifi) -> TrabajoSync.programar(ctx, conectado, wifi) } }
    }

    fun alVolver() { viewModelScope.launch(Dispatchers.IO) { mantenimientoDiario() } }

    /** Una vez al día, no en cada apertura. */
    private suspend fun mantenimientoDiario() = turno.withLock {
        val hoy = reloj.hoy().toEpochDay()
        if (ajustesRepo.ultimoMantenimiento() == hoy) return@withLock
        runCatching { papelera.purgar() }.onSuccess { ajustesRepo.ultimoMantenimiento(hoy) }
    }

    /** Aviso con «Deshacer». Vive aquí para seguir aunque se cierre la pantalla que lo lanzó. */
    fun ofrecerDeshacer(snackbar: SnackbarHostState, texto: String, d: Deshacer) = viewModelScope.launch {
        if (d.vacio) return@launch // un segundo toque en «Borrar» no debe quitar el «Deshacer» del primero
        snackbar.currentSnackbarData?.dismiss()
        if (snackbar.showSnackbar(texto, actionLabel = "Deshacer", duration = SnackbarDuration.Long) != SnackbarResult.ActionPerformed) return@launch
        if (!deshacer.deshacer(d)) snackbar.showSnackbar("No se ha podido deshacer: ese día ya tiene otro registro")
    }

    fun ocultarValores() { viewModelScope.launch { ajustesRepo.modoDiscreto(true) } }
    /** Hasta salir de la app. */
    fun mostrarValores() { viewModelScope.launch { ajustesRepo.mostrarValoresTemporal() } }

    /** Pantalla que hay que abrir al entrar. */
    val destino = MutableStateFlow<String?>(null)

    fun terminarBienvenida(ir: String? = null) { destino.value = ir; viewModelScope.launch { ajustesRepo.bienvenidaVista() } }
}
