package io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.Ajustes
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.BloqueoTras
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Acento
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.FormaTarjetas
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Logo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.TamanoTexto
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Tema
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.TipoLetra
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AjustesViewModel @Inject constructor(private val repo: AjustesRepo) : ViewModel() {
    val ajustes: StateFlow<Ajustes> = repo.ajustes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Ajustes())

    fun tema(t: Tema) = viewModelScope.launch { repo.tema(t) }
    fun acento(a: Acento) = viewModelScope.launch { repo.acento(a) }
    fun acentoPersonalizado(argb: Long) = viewModelScope.launch { repo.acentoPersonalizado(argb) }
    fun acentoFondo() = viewModelScope.launch { repo.acentoFondoPantalla() }
    fun icono(l: Logo) = viewModelScope.launch { repo.icono(l) }
    fun tamano(t: TamanoTexto) = viewModelScope.launch { repo.tamanoTexto(t) }
    fun letra(l: TipoLetra) = viewModelScope.launch { repo.letra(l) }
    fun formaTarjetas(f: FormaTarjetas) = viewModelScope.launch { repo.formaTarjetas(f) }
    fun tinteFondo(v: Boolean) = viewModelScope.launch { repo.tinteFondo(v) }
    fun compacto(v: Boolean) = viewModelScope.launch { repo.compacto(v) }
    fun vibracion(v: Boolean) = viewModelScope.launch { repo.vibracion(v) }
    fun unidadPeso(u: UnidadPeso) = viewModelScope.launch { repo.unidadPeso(u) }
    fun unidadLongitud(u: UnidadLongitud) = viewModelScope.launch { repo.unidadLongitud(u) }
    fun discreto(v: Boolean) = viewModelScope.launch { repo.modoDiscreto(v) }
    fun bloqueo(v: Boolean) = viewModelScope.launch { repo.bloqueo(v) }
    fun bloqueoTras(b: BloqueoTras) = viewModelScope.launch { repo.bloqueoTras(b) }
    fun ocultarEnRecientes(v: Boolean) = viewModelScope.launch { repo.ocultarEnRecientes(v) }
    fun buscarActualizaciones(v: Boolean) = viewModelScope.launch { repo.buscarActualizaciones(v) }
    fun soloWifi(v: Boolean) = viewModelScope.launch { repo.actualizacionesSoloWifi(v) }
}
