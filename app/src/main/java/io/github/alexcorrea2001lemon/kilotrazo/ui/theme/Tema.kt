package io.github.alexcorrea2001lemon.kilotrazo.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.alexcorrea2001lemon.kilotrazo.R
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.Ajustes

/** Colores con significado fijo en toda la app. */
@Immutable
data class ColoresKiloTrazo(
    val aviso: Color,
    val avisoFondo: Color,
    val heroe: Color,
    val borde: Color,
    val textoSuave: Color,
    val esOscuro: Boolean,
    /** La parte de arriba de las pantallas principales: azul noche, como los iconos. */
    val cabecera: Color,
    val sobreCabecera: Color,
    val cabeceraSuave: Color,
    /** Botones y rejilla sobre la cabecera. */
    val cabeceraAlta: Color,
    /** La parte de abajo, con los datos. */
    val hoja: Color,
    /** El trazo de los iconos, de un extremo al otro. También es el color de la cinta. */
    val trazoInicio: Color,
    val trazoFin: Color,
    /** El botón principal: un punto intermedio del trazo. */
    val accion: Color,
    /** Lo que se lee encima del trazo y del botón principal. */
    val sobreTrazo: Color,
    /** La aguja de la cinta: se ve sobre la hoja y sobre la cinta. */
    val marcador: Color,
)

val LocalColoresKiloTrazo = staticCompositionLocalOf { coloresDe(Tema.OSCURO, Acento.POR_DEFECTO.color, tinte = false).second }

/** Tokens de espaciado (múltiplos de 4 dp). */
object Espacio {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
}

/** Forma de las tarjetas, a gusto de cada uno (Apariencia). */
enum class FormaTarjetas(val nombre: String, val radio: Int) { REDONDA("Redondas", 28), NORMAL("Normales", 20), RECTA("Rectas", 8) }

private fun formas(f: FormaTarjetas) = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape((f.radio * 0.6f).dp),
    medium = RoundedCornerShape(f.radio.dp),
    large = RoundedCornerShape((f.radio + 8).dp),
    extraLarge = RoundedCornerShape((f.radio + 12).dp),
)

/** Preferencias de la interfaz que leen los componentes (vibración y listas compactas). */
data class PreferenciasUi(val vibracion: Boolean = true, val compacto: Boolean = false, val radio: Int = 20)
val LocalPreferenciasUi = androidx.compose.runtime.staticCompositionLocalOf { PreferenciasUi() }

/** Cifras tabulares en todos los estilos: los decimales quedan en columna. */
private fun TextStyle.tabular() = copy(fontFeatureSettings = "tnum")

private val tipografia = Typography().let { t ->
    Typography(
        displayLarge = t.displayLarge.tabular(), displayMedium = t.displayMedium.tabular(), displaySmall = t.displaySmall.tabular(),
        headlineLarge = t.headlineLarge.tabular(), headlineMedium = t.headlineMedium.tabular(), headlineSmall = t.headlineSmall.tabular(),
        titleLarge = t.titleLarge.tabular(), titleMedium = t.titleMedium.tabular(), titleSmall = t.titleSmall.tabular(),
        bodyLarge = t.bodyLarge.tabular(), bodyMedium = t.bodyMedium.tabular(), bodySmall = t.bodySmall.tabular(),
        labelLarge = t.labelLarge.tabular(), labelMedium = t.labelMedium.tabular(), labelSmall = t.labelSmall.tabular(),
    )
}

private val BARLOW = FontFamily(Font(R.font.barlow_400, FontWeight.Normal), Font(R.font.barlow_500, FontWeight.Medium), Font(R.font.barlow_600, FontWeight.SemiBold))

/** La misma escala de estilos con otra familia de letra (la del sistema es la de [tipografia]). */
internal fun tipografiaDe(letra: TipoLetra): Typography {
    val f = when (letra) {
        TipoLetra.KILOTRAZO -> BARLOW
        TipoLetra.SISTEMA -> return tipografia
        TipoLetra.SERIFA -> FontFamily.Serif
        TipoLetra.MONO -> FontFamily.Monospace
    }
    val t = tipografia
    return Typography(
        displayLarge = t.displayLarge.copy(fontFamily = f), displayMedium = t.displayMedium.copy(fontFamily = f), displaySmall = t.displaySmall.copy(fontFamily = f),
        headlineLarge = t.headlineLarge.copy(fontFamily = f), headlineMedium = t.headlineMedium.copy(fontFamily = f), headlineSmall = t.headlineSmall.copy(fontFamily = f),
        titleLarge = t.titleLarge.copy(fontFamily = f), titleMedium = t.titleMedium.copy(fontFamily = f), titleSmall = t.titleSmall.copy(fontFamily = f),
        bodyLarge = t.bodyLarge.copy(fontFamily = f), bodyMedium = t.bodyMedium.copy(fontFamily = f), bodySmall = t.bodySmall.copy(fontFamily = f),
        labelLarge = t.labelLarge.copy(fontFamily = f), labelMedium = t.labelMedium.copy(fontFamily = f), labelSmall = t.labelSmall.copy(fontFamily = f),
    )
}

private val NOCHE = Color(0xFF1E2450)
private val TINTA = Color(0xFF181B3A)

internal fun contraste(a: Color, b: Color): Float {
    val (x, y) = listOf(a.luminance(), b.luminance()).sorted()
    return (y + 0.05f) / (x + 0.05f)
}

/** Texto que se lee sobre [c]: azul noche casi siempre; si no contrasta, negro o blanco. */
internal fun sobre(c: Color): Color = listOf(TINTA, Color.White, Color.Black).let { l -> l.firstOrNull { contraste(it, c) >= 4.5f } ?: l.maxBy { contraste(it, c) } }

/** El mismo color, aclarado lo justo para que se vea sobre [fondo] (oscuro). El color propio puede ser cualquiera. */
private fun aclarar(c: Color, fondo: Color, minimo: Float): Color = (0..20).map { lerp(c, Color.White, it / 20f) }.first { contraste(it, fondo) >= minimo }

/** El otro extremo del trazo: el mismo color, un poco girado hacia el siguiente y más claro (coral → naranja). */
private fun extremo(c: Color): Color {
    val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(c.toArgb(), it) }
    return Color(android.graphics.Color.HSVToColor(floatArrayOf((hsv[0] + 21f) % 360f, hsv[1] * 0.95f, (hsv[2] * 1.02f).coerceAtMost(1f))))
}

/** Un toque del color de la app sobre una superficie (solo con «Fondo con tu color»). */
private fun tinte(acento: Color, base: Color, alfa: Float, activo: Boolean) = if (activo) acento.copy(alpha = alfa).compositeOver(base) else base

/** Todos los colores de un tema a partir del color elegido. Sin Compose: se prueba que siempre se lea. */
internal fun coloresDe(tema: Tema, acento: Color, tinte: Boolean): Pair<ColorScheme, ColoresKiloTrazo> {
    val oscuro = tema != Tema.CLARO
    val amoled = tema == Tema.AMOLED
    val cabecera = if (amoled) Color.Black else tinte(acento, NOCHE, 0.10f, tinte)
    // 3,4 sobre el azul noche asegura también que el negro se lea encima del trazo.
    val inicio = aclarar(acento, tinte(acento, NOCHE, 0.10f, tinte), 3.4f)
    val fin = aclarar(extremo(inicio), tinte(acento, NOCHE, 0.10f, tinte), 3.4f)
    val fondo = when {
        amoled -> Color.Black
        oscuro -> tinte(acento, Color(0xFF11142B), 0.05f, tinte)
        else -> tinte(acento, Color(0xFFEDF3FA), 0.08f, tinte)
    }
    val hoja = if (amoled) Color(0xFF10121F) else fondo
    val esquema = if (oscuro) {
        val tarjeta = tinte(acento, if (amoled) Color(0xFF15182A) else Color(0xFF1A1E3C), 0.05f, tinte)
        val alta = tinte(acento, if (amoled) Color(0xFF1F2338) else Color(0xFF252A50), 0.07f, tinte)
        val principal = aclarar(acento, alta, 4.5f)
        val texto = Color(0xFFF0F3FB)
        val suave = Color(0xFFB9C1DE)
        darkColorScheme(
            primary = principal, onPrimary = sobre(principal),
            primaryContainer = acento.copy(alpha = 0.22f).compositeOver(tarjeta), onPrimaryContainer = texto,
            secondary = principal, onSecondary = sobre(principal),
            secondaryContainer = acento.copy(alpha = 0.26f).compositeOver(tarjeta), onSecondaryContainer = texto,
            background = fondo, onBackground = texto, surface = fondo, onSurface = texto,
            surfaceVariant = alta, onSurfaceVariant = suave,
            surfaceContainerLowest = fondo, surfaceContainerLow = tarjeta, surfaceContainer = tarjeta, surfaceContainerHigh = alta, surfaceContainerHighest = alta,
            inverseSurface = Color(0xFFEDF3FA), inverseOnSurface = TINTA, inversePrimary = NOCHE,
            outline = Color(0xFF5A649A), outlineVariant = Color(0xFF2E3460),
            error = Color(0xFFFF9A9A), onError = Color(0xFF2B0A0A),
        )
    } else {
        val tarjeta = tinte(acento, Color.White, 0.04f, tinte)
        lightColorScheme(
            primary = NOCHE, onPrimary = Color.White,
            primaryContainer = acento.copy(alpha = 0.24f).compositeOver(Color.White), onPrimaryContainer = TINTA,
            secondary = NOCHE, onSecondary = Color.White,
            secondaryContainer = acento.copy(alpha = 0.32f).compositeOver(Color.White), onSecondaryContainer = TINTA,
            background = fondo, onBackground = TINTA, surface = fondo, onSurface = TINTA,
            surfaceVariant = Color(0xFFDCE6F2), onSurfaceVariant = Color(0xFF4A5373),
            surfaceContainerLowest = tarjeta, surfaceContainerLow = tarjeta, surfaceContainer = tarjeta,
            surfaceContainerHigh = Color(0xFFE2EAF4), surfaceContainerHighest = Color(0xFFD8E3EF),
            inverseSurface = NOCHE, inverseOnSurface = Color.White, inversePrimary = inicio,
            outline = Color(0xFF7C86A3), outlineVariant = Color(0xFFCBD6E6),
            error = Color(0xFFB3261E), onError = Color.White,
        )
    }
    return esquema to ColoresKiloTrazo(
        aviso = if (oscuro) Color(0xFFFBBF24) else Color(0xFF7A3A00),
        avisoFondo = if (oscuro) Color(0x33FBBF24) else Color(0xFFFDEBCB),
        heroe = acento.copy(alpha = if (oscuro) 0.14f else 0.16f).compositeOver(esquema.surfaceContainer),
        borde = esquema.outlineVariant, textoSuave = esquema.onSurfaceVariant, esOscuro = oscuro,
        cabecera = cabecera, sobreCabecera = Color.White, cabeceraSuave = Color(0xFFC9D0EB),
        cabeceraAlta = tinte(acento, if (amoled) Color(0xFF23273F) else Color(0xFF353D70), 0.08f, tinte),
        hoja = hoja, trazoInicio = inicio, trazoFin = fin, accion = lerp(inicio, fin, 0.45f),
        sobreTrazo = if (minOf(contraste(TINTA, inicio), contraste(TINTA, fin)) >= 4.5f) TINTA else Color.Black,
        marcador = if (oscuro) Color.White else TINTA,
    )
}

@Composable
fun KiloTrazoTheme(ajustes: Ajustes, contenido: @Composable () -> Unit) {
    val oscuro = when (ajustes.tema) {
        Tema.AUTOMATICO -> isSystemInDarkTheme()
        Tema.CLARO -> false
        Tema.OSCURO, Tema.AMOLED -> true
    }
    val ctx = LocalContext.current
    val acento = when (ajustes.modoAcento) {
        ModoAcento.PALETA -> ajustes.acento.color
        ModoAcento.PERSONALIZADO -> Color(ajustes.acentoPersonalizado)
        // El tono claro de Android: es el que se ve bien sobre el azul noche.
        ModoAcento.FONDO_PANTALLA -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) dynamicDarkColorScheme(ctx).primary else ajustes.acento.color
    }
    val tema = when { !oscuro -> Tema.CLARO; ajustes.tema == Tema.AMOLED -> Tema.AMOLED; else -> Tema.OSCURO }
    val (esquema, colores) = remember(tema, acento, ajustes.tinteFondo) { coloresDe(tema, acento, ajustes.tinteFondo) }
    val densidad = LocalDensity.current
    CompositionLocalProvider(
        LocalColoresKiloTrazo provides colores,
        LocalPreferenciasUi provides PreferenciasUi(ajustes.vibracion, ajustes.compacto, ajustes.formaTarjetas.radio),
        LocalDensity provides Density(densidad.density, densidad.fontScale * ajustes.tamanoTexto.escala),
    ) {
        MaterialTheme(colorScheme = esquema, typography = remember(ajustes.letra) { tipografiaDe(ajustes.letra) }, shapes = formas(ajustes.formaTarjetas), content = contenido)
    }
}
