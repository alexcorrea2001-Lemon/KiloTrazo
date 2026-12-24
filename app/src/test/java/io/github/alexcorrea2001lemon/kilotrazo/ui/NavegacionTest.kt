package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo
import io.github.alexcorrea2001lemon.kilotrazo.ui.nav.Rutas
import io.github.alexcorrea2001lemon.kilotrazo.ui.nav.irAPestana
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Las pestañas recuerdan cómo se dejaron, con el NavHost de verdad y pantallas de mentira. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class NavegacionTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var nav: NavHostController

    private fun preparar() = compose.setContent {
        nav = rememberNavController()
        NavHost(nav, Rutas.INICIO) {
            listOf(Rutas.INICIO, Rutas.HISTORIAL, Rutas.CALENDARIO).forEach { r -> composable(r) { Text(r) } }
            composable(Rutas.ESTADISTICAS, listOf(navArgument("periodo") { type = NavType.StringType; nullable = true; defaultValue = null })) { Text("estadísticas") }
        }
    }
    private fun ir(ruta: String, recordar: Boolean = true) { compose.runOnUiThread { irAPestana(nav, ruta, recordar) }; compose.waitForIdle() }
    private val tipo get() = nav.currentBackStackEntry!!.savedStateHandle.get<String>("tipo")
    private val periodo get() = nav.currentBackStackEntry!!.arguments?.getString("periodo")

    @Test fun laPestanaSigueComoSeDejo() {
        preparar(); compose.waitForIdle()
        ir(Rutas.estadisticas())
        nav.currentBackStackEntry!!.savedStateHandle["tipo"] = "cintura"
        ir(Rutas.CALENDARIO)
        ir(Rutas.estadisticas())
        assertEquals("cintura", tipo)
    }

    @Test fun loAbiertoDesdeInicioSustituyeALoDeAntes() {
        preparar(); compose.waitForIdle()
        ir(Rutas.estadisticas())
        nav.currentBackStackEntry!!.savedStateHandle["tipo"] = "cintura"
        ir(Rutas.INICIO)
        ir(Rutas.estadisticas(Periodo.Semana(d(11))), recordar = false)
        assertEquals("S_2030-03-11", periodo)
        assertNull(tipo)
        ir(Rutas.CALENDARIO)
        ir(Rutas.estadisticas())
        assertEquals("al volver, lo último que se miraba", "S_2030-03-11", periodo)
        assertNull(tipo)
        ir(Rutas.estadisticas())
        assertEquals("y al tocar la pestaña ya marcada", "S_2030-03-11", periodo)
    }
}
