package io.github.alexcorrea2001lemon.kilotrazo.ui.comun

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/** Oculta o muestra los valores en toda la app. Lo pone MainActivity. */
val LocalAlternarValores = staticCompositionLocalOf<() -> Unit> { {} }

/** Ojo para ver u ocultar los valores desde cualquier pantalla. */
@Composable
fun BotonOjo() {
    val oculto = LocalDiscreto.current
    val haptica = rememberHaptica()
    val alternar = LocalAlternarValores.current
    IconButton(onClick = { haptica(); alternar() }) {
        Icon(if (oculto) Iconos.OjoTachado else Iconos.Ojo, if (oculto) "Mostrar los valores" else "Ocultar los valores")
    }
}
