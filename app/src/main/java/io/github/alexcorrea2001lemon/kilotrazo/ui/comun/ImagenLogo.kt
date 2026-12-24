package io.github.alexcorrea2001lemon.kilotrazo.ui.comun

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import io.github.alexcorrea2001lemon.kilotrazo.R
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Logo

/** Fondo y figura del icono. */
fun recursoIcono(logo: Logo): Pair<Int, Int> = R.drawable.ic_app_fondo to figura(logo)

@DrawableRes
private fun figura(logo: Logo): Int = when (logo) {
    Logo.BASCULA -> R.drawable.ic_app_bascula
    Logo.SILUETA -> R.drawable.ic_app_silueta
    Logo.CINTA -> R.drawable.ic_app_cinta
}

/** El icono de la app con recorte redondo, como en el móvil: de los 108 dp del dibujo se ven los 72 centrales. */
@Composable
fun ImagenLogo(logo: Logo, modifier: Modifier = Modifier, descripcion: String? = null) {
    val (fondo, dibujo) = recursoIcono(logo)
    Box(modifier.clip(CircleShape)) {
        Image(painterResource(fondo), null, Modifier.fillMaxSize().scale(1.5f))
        Image(painterResource(dibujo), descripcion, Modifier.fillMaxSize().scale(1.5f))
    }
}
