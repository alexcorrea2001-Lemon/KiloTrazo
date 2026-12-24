package io.github.alexcorrea2001lemon.kilotrazo.ui.nav

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.AcercaScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.AjustesScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.AparienciaScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.DatosScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.SeguridadScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.TiposMedidaScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.calendario.CalendarioScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Hecho
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.rememberHaptica
import io.github.alexcorrea2001lemon.kilotrazo.ui.estadisticas.EstadisticasScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.FormularioMedidasScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.FormularioPesoScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.DetalleScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.HistorialScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.inicio.InicioScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.papelera.PapeleraScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio

/** [destino]: a dónde se va; [ruta]: la plantilla con la que se reconoce. */
private data class Pestana(val ruta: String, val nombre: String, val icono: ImageVector, val destino: String = ruta)

private val pestanas = listOf(
    Pestana(Rutas.INICIO, "Inicio", Iconos.Inicio),
    Pestana(Rutas.HISTORIAL, "Historial", Iconos.Historial),
    Pestana(Rutas.CALENDARIO, "Calendario", Iconos.Calendario),
    Pestana(Rutas.ESTADISTICAS, "Estadísticas", Iconos.Estadisticas, Rutas.estadisticas()),
)

/** [destino]: pantalla a la que ir nada más abrir. [alDeshacer] muestra el aviso con «Deshacer»; vive fuera para que siga aunque cambie la pantalla. */
@Composable
fun AppKiloTrazo(destino: String?, alLlegar: () -> Unit, alDeshacer: (SnackbarHostState, String, Deshacer) -> Unit) {
    val nav = rememberNavController()
    val avisos = remember { SnackbarHostState() }
    val entrada by nav.currentBackStackEntryAsState()
    val ruta = entrada?.destination?.route
    val esPrincipal = ruta in Rutas.PRINCIPALES
    var menuAbierto by rememberSaveable { mutableStateOf(false) }
    val haptica = rememberHaptica()
    LaunchedEffect(ruta) { if (ruta != null) menuAbierto = false }
    LaunchedEffect(destino) { if (destino != null) { nav.navigate(destino) { launchSingleTop = true }; alLlegar() } }
    // Tablet, plegable abierto o móvil en horizontal: barra lateral y contenido centrado.
    val ancha = LocalConfiguration.current.screenWidthDp >= 600
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        // Sin la barra de abajo, el aviso y el botón deben apartarse de los botones de Android y del teclado.
        snackbarHost = { SnackbarHost(avisos, if (esPrincipal && !ancha) Modifier else Modifier.navigationBarsPadding().imePadding()) },
        bottomBar = {
            AnimatedVisibility(esPrincipal && !ancha, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    pestanas.forEach { p -> NavigationBarItem(ruta == p.ruta, { irAPestana(nav, p.destino) }, { Icon(p.icono, null) }, label = { EtiquetaPestana(p.nombre) }) }
                }
            }
        },
        floatingActionButton = {
            AnimatedVisibility(esPrincipal, enter = scaleIn(spring(dampingRatio = 0.7f, stiffness = 500f)) + fadeIn(), exit = scaleOut(tween(150)) + fadeOut(tween(150)), modifier = if (ancha) Modifier.navigationBarsPadding() else Modifier) {
                MenuAnadir(menuAbierto, alAlternar = { haptica(); menuAbierto = !menuAbierto }) { menuAbierto = false; nav.navigate(it) { launchSingleTop = true } }
            }
        },
    ) { relleno ->
        Row(Modifier.fillMaxSize()) {
            if (ancha && esPrincipal) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Spacer(Modifier.weight(1f))
                    pestanas.forEach { p -> NavigationRailItem(ruta == p.ruta, { irAPestana(nav, p.destino) }, { Icon(p.icono, null) }, label = { Text(p.nombre) }) }
                    Spacer(Modifier.weight(1f))
                }
            }
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                NavHost(
                    nav, startDestination = Rutas.INICIO, modifier = Modifier.fillMaxSize(),
                    enterTransition = { fadeIn(tween(220)) + scaleIn(initialScale = 0.97f, animationSpec = tween(220)) },
                    exitTransition = { fadeOut(tween(160)) },
                    popEnterTransition = { fadeIn(tween(220)) },
                    popExitTransition = { fadeOut(tween(160)) + scaleOut(targetScale = 0.97f, animationSpec = tween(160)) },
                ) {
                    grafo(nav, relleno) { texto, d -> alDeshacer(avisos, texto, d) }
                }
            }
        }
        if (menuAbierto) BackHandler { menuAbierto = false }
        // Con el menú abierto, lo de detrás se oscurece: así las opciones se leen bien.
        AnimatedVisibility(menuAbierto, enter = fadeIn(tween(180)), exit = fadeOut(tween(150))) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Cerrar el menú") { menuAbierto = false },
            )
        }
    }
}

/** Cuatro pestañas en un móvil estrecho: la letra crece solo hasta donde «Estadísticas» cabe entera. */
@Composable
private fun EtiquetaPestana(texto: String) {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(1.15f))) { Text(texto, maxLines = 1, softWrap = false) }
}

/** Una sola vez cada pestaña en la pila: «Atrás» siempre vuelve a Inicio. Con [recordar], la pestaña sigue como se dejó. */
internal fun irAPestana(nav: NavHostController, ruta: String, recordar: Boolean = true) {
    // Si no, el estado de antes seguiría guardado y volvería a salir la próxima vez.
    if (!recordar) nav.graph.findNode(ruta)?.let { nav.clearBackStack(it.id) }
    nav.navigate(ruta) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = recordar
    }
}

/** Todas las pantallas van centradas y con un ancho cómodo de leer. Inicio decide el suyo: en tablet tiene dos columnas. */
private fun NavGraphBuilder.pantalla(ruta: String, argumentos: List<NamedNavArgument> = emptyList(), contenido: @Composable (NavBackStackEntry) -> Unit) =
    composable(ruta, argumentos) { e ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { Box(Modifier.widthIn(max = 760.dp).fillMaxSize()) { contenido(e) } }
    }

private fun NavGraphBuilder.grafo(nav: NavHostController, relleno: PaddingValues, alCambiar: (String, Deshacer) -> Unit) {
    // «Atrás» solo si aún hay algo detrás: un doble toque no deja la app en blanco.
    val volver: () -> Unit = { if (nav.previousBackStackEntry != null) nav.popBackStack() }
    val guardado: (String, Deshacer) -> Unit = { texto, d -> if (!d.vacio) { Hecho.avisar(texto); alCambiar(texto, d) } }
    val formulario = listOf(navArgument("id") { defaultValue = "" }, navArgument("fecha") { defaultValue = "" })
    composable(Rutas.INICIO) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { InicioScreen(
            hiltViewModel(), relleno, alAjustes = { nav.navigate(Rutas.AJUSTES) }, alPeso = { nav.navigate(Rutas.peso()) }, alMedidas = { nav.navigate(Rutas.medidas()) },
            alHistorial = { irAPestana(nav, Rutas.HISTORIAL) }, alDetalle = { nav.navigate(Rutas.detalle(it)) }, alCopias = { nav.navigate(Rutas.DATOS) },
            alPeriodo = { irAPestana(nav, Rutas.estadisticas(it), recordar = false) },
        ) }
    }
    pantalla(Rutas.HISTORIAL) { HistorialScreen(hiltViewModel(), relleno, alPeso = { nav.navigate(Rutas.peso()) }, alDetalle = { nav.navigate(Rutas.detalle(it)) }, alBorrar = alCambiar) }
    pantalla(Rutas.CALENDARIO) {
        CalendarioScreen(
            hiltViewModel(), relleno, alPeso = { id, f -> nav.navigate(Rutas.peso(id, f)) }, alMedidas = { nav.navigate(Rutas.medidas(fecha = it)) }, alDetalle = { nav.navigate(Rutas.detalle(it)) },
        )
    }
    pantalla(Rutas.ESTADISTICAS, listOf(navArgument("periodo") { type = NavType.StringType; nullable = true; defaultValue = null })) {
        EstadisticasScreen(hiltViewModel(), relleno, alPeso = { nav.navigate(Rutas.peso()) })
    }
    pantalla(Rutas.PESO, formulario) { FormularioPesoScreen(hiltViewModel(), volver, guardado) }
    pantalla(Rutas.MEDIDAS, formulario) { FormularioMedidasScreen(hiltViewModel(), volver, alTipos = { nav.navigate(Rutas.TIPOS) }, alGuardar = guardado) }
    pantalla(Rutas.DETALLE) { e ->
        val id = e.arguments?.getString("id").orEmpty()
        DetalleScreen(hiltViewModel(), volver, alEditar = { esPeso -> nav.navigate(if (esPeso) Rutas.peso(id) else Rutas.medidas(id)) }, alBorrar = alCambiar)
    }
    pantalla(Rutas.AJUSTES) { AjustesScreen(hiltViewModel(), volver) { nav.navigate(it) } }
    pantalla(Rutas.ACERCA) { AcercaScreen(hiltViewModel(), hiltViewModel(), volver) }
    pantalla(Rutas.APARIENCIA) { AparienciaScreen(hiltViewModel(), volver) }
    pantalla(Rutas.TIPOS) { TiposMedidaScreen(hiltViewModel(), hiltViewModel(), volver) }
    pantalla(Rutas.SEGURIDAD) { SeguridadScreen(hiltViewModel(), volver) }
    pantalla(Rutas.DATOS) { DatosScreen(hiltViewModel(), volver) }
    pantalla(Rutas.PAPELERA) { PapeleraScreen(hiltViewModel(), volver) }
}

@Composable
private fun MenuAnadir(abierto: Boolean, alAlternar: () -> Unit, alElegir: (String) -> Unit) {
    val giro by animateFloatAsState(if (abierto) 45f else 0f, spring(dampingRatio = 0.6f, stiffness = 400f), label = "giro")
    val opciones = listOf(Triple("Medidas", Iconos.Medida, Rutas.medidas()), Triple("Peso", Iconos.Peso, Rutas.peso()))
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Espacio.m)) {
        opciones.forEachIndexed { i, (texto, icono, destino) ->
            AnimatedVisibility(
                abierto,
                enter = fadeIn(tween(160, delayMillis = (opciones.size - i) * 30)) + slideInVertically(spring(dampingRatio = 0.75f, stiffness = 500f)) { it / 2 },
                exit = fadeOut(tween(120)) + slideOutVertically { it / 2 },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.m)) {
                    Surface(
                        onClick = { alElegir(destino) }, shape = MaterialTheme.shapes.small, shadowElevation = 4.dp,
                        // TalkBack ya lee el botón redondo de al lado: la etiqueta no se repite.
                        modifier = Modifier.clearAndSetSemantics {},
                        color = MaterialTheme.colorScheme.inverseSurface, contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    ) { Text(texto, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = Espacio.m, vertical = Espacio.s)) }
                    SmallFloatingActionButton(
                        onClick = { alElegir(destino) },
                        containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) { Icon(icono, texto) }
                }
            }
        }
        FloatingActionButton(onClick = alAlternar, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
            Icon(Iconos.Mas, if (abierto) "Cerrar el menú" else "Apuntar", Modifier.size(28.dp).rotate(giro))
        }
    }
}
