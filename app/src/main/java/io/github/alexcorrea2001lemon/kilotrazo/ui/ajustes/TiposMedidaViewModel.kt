package io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.db.TipoMedidaEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.MedidasRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoTipo
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

@HiltViewModel
class TiposMedidaViewModel @Inject constructor(private val repo: MedidasRepo) : ViewModel() {
    val tipos: StateFlow<List<TipoMedidaEntity>> = repo.tipos().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _mensaje = Channel<String>(Channel.BUFFERED)
    val mensaje: Flow<String> = _mensaje.receiveAsFlow()
    /** Los toques seguidos en subir o bajar se aplican uno tras otro. */
    private val turno = Mutex()

    fun crear(nombre: String) = viewModelScope.launch { avisar(repo.crearTipo(nombre)) }
    fun renombrar(id: String, nombre: String) = viewModelScope.launch { avisar(repo.renombrarTipo(id, nombre)) }
    fun mostrar(id: String, visible: Boolean) = viewModelScope.launch { repo.mostrarTipo(id, visible) }

    /** [pasos]: −1 sube y 1 baja. */
    fun mover(id: String, pasos: Int) = viewModelScope.launch {
        turno.withLock {
            val ids = repo.tipos().first().map { it.id }.toMutableList()
            val i = ids.indexOf(id)
            val j = i + pasos
            if (i < 0 || j !in ids.indices) return@withLock
            ids.add(j, ids.removeAt(i))
            repo.ordenarTipos(ids)
        }
    }

    fun borrar(id: String) = viewModelScope.launch {
        val t = repo.tipos().first().firstOrNull { it.id == id } ?: return@launch
        if (!repo.borrarTipo(id)) _mensaje.send(if (t.predefinido) "Las medidas de serie no se borran. Puedes ocultarla." else "Tiene registros. Puedes ocultarla.")
    }

    private suspend fun avisar(r: ResultadoTipo) {
        when (r) {
            ResultadoTipo.NombreRepetido -> _mensaje.send("Ya hay una medida con ese nombre")
            ResultadoTipo.NombreVacio -> _mensaje.send("Escribe un nombre")
            is ResultadoTipo.Hecho -> Unit
        }
    }
}
