package io.github.alexcorrea2001lemon.kilotrazo.ui.papelera

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.MedidasRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PapeleraRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoGuardar
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.TIPO_PESO
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaCorta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.formato
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FilaPapelera(val id: String, val esPeso: Boolean, val nombre: String, val valor: String, val fecha: String, val diasRestantes: Int)
/** [ocupado]: se quiso recuperar este registro, pero su día ya tiene otro. */
data class PapeleraUi(val cargando: Boolean = true, val filas: List<FilaPapelera> = emptyList(), val ocupado: String? = null)

@HiltViewModel
class PapeleraViewModel @Inject constructor(
    private val repo: PapeleraRepo,
    medidas: MedidasRepo,
    ajustes: AjustesRepo,
) : ViewModel() {
    private val ocupado = MutableStateFlow<String?>(null)

    val ui: StateFlow<PapeleraUi> = combine(repo.borrados(), medidas.tipos(), ajustes.ajustes, ocupado) { borrados, tipos, a, ocupado ->
        val f = a.formato()
        val nombres = tipos.associate { it.id to it.nombre }
        PapeleraUi(
            cargando = false,
            filas = borrados.map {
                FilaPapelera(
                    it.id, it.tipoId == null, if (it.tipoId == null) "Peso" else nombres[it.tipoId] ?: "Medida",
                    f.valor(it.tipoId ?: TIPO_PESO, it.valor), fechaCorta(it.fecha), it.diasRestantes,
                )
            },
            ocupado = ocupado,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PapeleraUi())

    fun recuperar(id: String, sustituir: Boolean = false) = viewModelScope.launch {
        ocupado.value = if (repo.recuperar(id, sustituir) is ResultadoGuardar.DiaOcupado) id else null
    }
    fun cerrarAviso() { ocupado.value = null }
    fun eliminar(id: String) = viewModelScope.launch { repo.eliminar(listOf(id)) }
    fun vaciar() = viewModelScope.launch { repo.eliminar(ui.value.filas.map { it.id }) }
}
