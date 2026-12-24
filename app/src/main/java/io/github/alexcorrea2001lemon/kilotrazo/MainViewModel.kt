package io.github.alexcorrea2001lemon.kilotrazo

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.Ajustes
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DeshacerRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.MedidasRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PapeleraRepo
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val ajustesRepo: AjustesRepo,
    private val medidas: MedidasRepo,
    private val papelera: PapeleraRepo,
    private val deshacer: DeshacerRepo,
    private val reloj: Reloj,
) : ViewModel() {
    /** Nulo mientras se leen los ajustes (la pantalla de inicio de Android sigue visible). */
    val ajustes: StateFlow<Ajustes?> = ajustesRepo.ajustes.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Va antes de init: lo usa la tarea que se lanza ahí. */
    private val turno = Mutex()

    init {
        viewModelScope.launch(Dispatchers.IO) { medidas.prepararTipos(); mantenimientoDiario() }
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
        snackbar.currentSnackbarData?.dismiss()
        if (snackbar.showSnackbar(texto, actionLabel = "Deshacer", duration = SnackbarDuration.Long) != SnackbarResult.ActionPerformed) return@launch
        if (!deshacer.deshacer(d)) snackbar.showSnackbar("No se ha podido deshacer: ese día ya tiene otro registro")
    }

    fun terminarBienvenida() { viewModelScope.launch { ajustesRepo.bienvenidaVista() } }
}
