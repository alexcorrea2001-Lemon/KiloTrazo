package io.github.alexcorrea2001lemon.kilotrazo.ui.nav

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import io.github.alexcorrea2001lemon.kilotrazo.BuildConfig
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.AcercaScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.AjustesScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.AparienciaScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.DatosScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.SeguridadScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.UnidadesScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.altura.AlturaScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.bloqueo.LocalBloqueada
import io.github.alexcorrea2001lemon.kilotrazo.ui.calendario.CalendarioScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Hecho
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.IconosDeSistema
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.fondoTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.drive.ConflictosScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.drive.DriveScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.drive.DriveViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.drive.resumenDrive
import io.github.alexcorrea2001lemon.kilotrazo.ui.estadisticas.EstadisticasScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.FormularioPesoScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.DetalleScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.HistorialScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.inicio.InicioScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.papelera.PapeleraScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo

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
    // Con cada versión se empieza de nuevo: una pantalla guardada que ya no existe cerraría la app.
    val nav = key(BuildConfig.VERSION_CODE) { rememberNavController() }
    val avisos = remember { SnackbarHostState() }
    val entrada by nav.currentBackStackEntryAsState()
    val ruta = entrada?.destination?.route
    val esPrincipal = ruta in Rutas.PRINCIPALES
    LaunchedEffect(destino) { if (destino != null) { nav.navigate(destino) { launchSingleTop = true }; alLlegar() } }
    val conBarra = ruta == Rutas.INICIO
    // Las que tienen arriba la cabecera azul, de lado a lado.
    val conCabecera = esPrincipal || ruta == Rutas.DRIVE
    IconosDeSistema(conBarra, sobreCabecera = conCabecera && !LocalBloqueada.current)
    // Tablet, plegable abierto o móvil en horizontal: barra lateral y contenido centrado.
    val ancha = LocalConfiguration.current.screenWidthDp >= 600
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        // Sin la barra de abajo, el aviso y el botón deben apartarse de los botones de Android y del teclado.
        snackbarHost = { SnackbarHost(avisos, if (esPrincipal && !ancha) Modifier else Modifier.navigationBarsPadding().imePadding()) },
        bottomBar = {
            AnimatedVisibility(esPrincipal && !ancha, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
                NavigationBar(containerColor = LocalColoresKiloTrazo.current.hoja) {
                    pestanas.forEach { p -> NavigationBarItem(ruta == p.ruta, { irAPestana(nav, p.destino) }, { Icon(p.icono, null) }, label = { EtiquetaPestana(p.nombre) }) }
                }
            }
        },
    ) { relleno ->
        val c = LocalColoresKiloTrazo.current
        // En pantallas anchas la hora y la batería caen sobre partes claras: detrás sigue la cabecera de lado a lado.
        Column(Modifier.fillMaxSize().background(c.hoja)) {
        val franja = ancha && conCabecera
        if (franja) Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).then(if (conBarra) Modifier.background(c.fondoTrazo()) else Modifier.background(c.cabecera)))
        // En horizontal, los botones de Android y la cámara quedan a los lados.
        Row(Modifier.weight(1f).fillMaxWidth().then(if (franja) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
            if (ancha && esPrincipal) {
                NavigationRail(containerColor = LocalColoresKiloTrazo.current.hoja) {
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

/** Centrada y con un ancho cómodo de leer. Las que tienen cabecera y hoja usan toda la pantalla: en tablet van en dos columnas. */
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
        InicioScreen(
            hiltViewModel(), relleno, alAjustes = { nav.navigate(Rutas.AJUSTES) }, alPeso = { nav.navigate(Rutas.peso()) { launchSingleTop = true } }, alAltura = { nav.navigate(Rutas.ALTURA) },
            alDetalle = { nav.navigate(Rutas.detalle(it)) }, alCopias = { nav.navigate(Rutas.DATOS) }, alDrive = { nav.navigate(Rutas.DRIVE) }, alPeriodo = { irAPestana(nav, Rutas.estadisticas(it), recordar = false) },
        )
    }
    composable(Rutas.HISTORIAL) { HistorialScreen(hiltViewModel(), relleno, alPeso = { nav.navigate(Rutas.peso()) }, alDetalle = { nav.navigate(Rutas.detalle(it)) }, alBorrar = alCambiar) }
    composable(Rutas.CALENDARIO) {
        CalendarioScreen(hiltViewModel(), relleno, alPeso = { id, f -> nav.navigate(Rutas.peso(id, f)) { launchSingleTop = true } }, alDetalle = { nav.navigate(Rutas.detalle(it)) })
    }
    composable(Rutas.ESTADISTICAS, listOf(navArgument("periodo") { type = NavType.StringType; nullable = true; defaultValue = null })) {
        EstadisticasScreen(hiltViewModel(), relleno, alPeso = { nav.navigate(Rutas.peso()) })
    }
    pantalla(Rutas.PESO, formulario) { FormularioPesoScreen(hiltViewModel(), volver, guardado) }
    pantalla(Rutas.ALTURA) { AlturaScreen(hiltViewModel(), volver) }
    pantalla(Rutas.DETALLE) { e ->
        val id = e.arguments?.getString("id").orEmpty()
        DetalleScreen(hiltViewModel(), volver, alEditar = { nav.navigate(Rutas.peso(id)) }, alBorrar = alCambiar)
    }
    pantalla(Rutas.AJUSTES) {
        val drive by hiltViewModel<DriveViewModel>().ui.collectAsStateWithLifecycle()
        AjustesScreen(hiltViewModel(), resumenDrive(drive.e), volver) { nav.navigate(it) }
    }
    composable(Rutas.DRIVE) { DriveScreen(hiltViewModel(), volver) { nav.navigate(Rutas.CONFLICTOS) { launchSingleTop = true } } }
    pantalla(Rutas.CONFLICTOS) { ConflictosScreen(hiltViewModel(), volver) }
    pantalla(Rutas.ACERCA) { AcercaScreen(hiltViewModel(), hiltViewModel(), volver) }
    pantalla(Rutas.APARIENCIA) { AparienciaScreen(hiltViewModel(), volver) }
    pantalla(Rutas.UNIDADES) { UnidadesScreen(hiltViewModel(), volver) { nav.navigate(Rutas.ALTURA) } }
    pantalla(Rutas.SEGURIDAD) { SeguridadScreen(hiltViewModel(), volver) }
    pantalla(Rutas.DATOS) { DatosScreen(hiltViewModel(), volver) }
    pantalla(Rutas.PAPELERA) { PapeleraScreen(hiltViewModel(), volver) }
}
