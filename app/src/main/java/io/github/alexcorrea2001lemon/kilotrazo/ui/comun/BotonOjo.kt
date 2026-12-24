package io.github.alexcorrea2001lemon.kilotrazo.ui.comun

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.ui.bloqueo.Bloqueo
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Oculta y muestra los valores: el mismo ajuste en toda la app. */
@HiltViewModel
class OjoViewModel @Inject constructor(private val ajustesRepo: AjustesRepo) : ViewModel() {
    fun ocultar() { viewModelScope.launch { ajustesRepo.modoDiscreto(true) } }
    fun mostrar() { viewModelScope.launch { ajustesRepo.mostrarValoresTemporal() } }
}

/**
 * Lo que pasa al tocar el ojo. Ocultar es inmediato; para ver los valores de nuevo se pide la huella o el PIN
 * y dura hasta salir de la app.
 */
@Composable
fun rememberAlternarValores(vm: OjoViewModel = hiltViewModel()): () -> Unit {
    val discreto = LocalDiscreto.current
    val ctx = LocalContext.current
    val haptica = rememberHaptica()
    return remember(vm, discreto, ctx, haptica) {
        {
            if (discreto) Bloqueo.siEresTu(ctx, "Mostrar los valores") { haptica(); vm.mostrar() }
            else { haptica(); vm.ocultar() }
        }
    }
}

/** Ojo para ver u ocultar los valores desde cualquier pantalla. */
@Composable
fun BotonOjo(tinte: Color = LocalContentColor.current) {
    val discreto = LocalDiscreto.current
    IconButton(onClick = rememberAlternarValores()) {
        Icon(if (discreto) Iconos.OjoTachado else Iconos.Ojo, if (discreto) "Mostrar los valores" else "Ocultar los valores", tint = tinte)
    }
}
