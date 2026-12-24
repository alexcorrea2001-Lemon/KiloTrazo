package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.Ajustes
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaLocal
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiasPrevias
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DatosPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Punto
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.TIPO_PESO
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.AjustesViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.AparienciaScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.DatosScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.DatosViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.TiposMedidaScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.TiposMedidaViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.calendario.CalendarioScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.calendario.CalendarioViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.calendario.PanelDia
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Formato
import io.github.alexcorrea2001lemon.kilotrazo.ui.estadisticas.EstadisticasScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.estadisticas.EstadisticasViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.FormularioMedidasScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.FormularioMedidasViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.FormularioPesoScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.FormularioPesoViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.DetalleScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.DetalleViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.HistorialScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.HistorialViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.inicio.InicioScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.inicio.InicioViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.Grafica
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.datosGrafica
import io.github.alexcorrea2001lemon.kilotrazo.ui.nav.Bienvenida
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.KiloTrazoTheme
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.TamanoTexto
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Tema
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalTime

/** Dibuja las pantallas con datos inventados y las guarda en build/capturas, para revisarlas a ojo. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h860dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CapturasTest : BaseUi() {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val oscuro = Ajustes(tema = Tema.OSCURO)
    private val claro = Ajustes(tema = Tema.CLARO)

    private fun datos() = runBlocking {
        listOf(1 to 79_600, 3 to 79_400, 5 to 79_500, 8 to 79_100, 10 to 78_900, 12 to 78_700, 14 to 78_600).forEach { (n, g) -> conPeso(n, g) }
        pesos.guardar(DatosPeso(d(15), LocalTime.of(8, 12), 78_400, "Antes de desayunar"))
        conMedida("cintura", 1, 8_550); conMedida("cintura", 14, 8_400); conMedida("pecho", 14, 10_150); conMedida("brazo", 14, 3_280)
    }

    private fun capturar(nombre: String, a: Ajustes, pantalla: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false // hay animaciones que no terminan nunca
        compose.setContent { KiloTrazoTheme(a) { Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { pantalla() } } }
        repeat(12) { compose.mainClock.advanceTimeBy(150); Thread.sleep(60) }
        lateinit var b: Bitmap
        compose.runOnUiThread {
            val v = compose.activity.window.decorView
            b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(Canvas(b))
        }
        val colores = HashSet<Int>()
        for (y in 0 until b.height step 9) for (x in 0 until b.width step 9) colores += b.getPixel(x, y)
        assertTrue("$nombre parece vacía", colores.size > 5)
        File("build/capturas").apply { mkdirs() }.resolve("$nombre.webp").outputStream().use { b.compress(Bitmap.CompressFormat.WEBP_LOSSY, 82, it) }
    }

    private fun inicio(nombre: String, a: Ajustes) { datos(); val vm = crear(InicioViewModel(pesos, medidas, ajustes, reloj)); capturar(nombre, a) { InicioScreen(vm, PaddingValues(), {}, {}, {}, {}, {}, {}, {}) } }

    @Test fun inicioOscuro() = inicio("1_inicio_oscuro", oscuro)
    @Test fun inicioClaro() = inicio("2_inicio_claro", claro)
    @Test fun inicioConTextoMuyGrande() = inicio("3_inicio_texto_muy_grande", claro.copy(tamanoTexto = TamanoTexto.MUY_GRANDE))
    @Test fun inicioVacio() { val vm = crear(InicioViewModel(pesos, medidas, ajustes, reloj)); capturar("4_inicio_vacio", oscuro) { InicioScreen(vm, PaddingValues(), {}, {}, {}, {}, {}, {}, {}) } }
    @Test fun peso() { datos(); reloj.fecha = d(16); val vm = crear(FormularioPesoViewModel(SavedStateHandle(), pesos, ajustes, reloj)); capturar("5_apuntar_peso", oscuro) { FormularioPesoScreen(vm, {}, { _, _ -> }) } }
    @Test fun medidas() { datos(); val vm = crear(FormularioMedidasViewModel(SavedStateHandle(), medidas, ajustes, reloj)); capturar("6_apuntar_medidas", claro) { FormularioMedidasScreen(vm, {}, {}, { _, _ -> }) } }
    @Test fun historial() { datos(); val vm = crear(HistorialViewModel(pesos, medidas, ajustes, reloj)); capturar("7_historial", oscuro) { HistorialScreen(vm, PaddingValues(), {}, {}, { _, _ -> }) } }
    @Test fun detalle() {
        datos()
        val id = runBlocking { pesos.enFecha(d(15))!!.id }
        val vm = crear(DetalleViewModel(SavedStateHandle(mapOf("id" to id)), pesos, medidas, ajustes, reloj))
        capturar("8_detalle", claro) { DetalleScreen(vm, {}, {}, { _, _ -> }) }
    }
    @Test fun apariencia() { val vm = crear(AjustesViewModel(ajustes)); capturar("9_apariencia", oscuro) { AparienciaScreen(vm) {} } }
    @Test fun tipos() { val vm = crear(TiposMedidaViewModel(medidas)); val a = crear(AjustesViewModel(ajustes)); capturar("a_medidas_y_unidades", claro) { TiposMedidaScreen(vm, a) {} } }
    @Test fun copias() { val vm = crear(DatosViewModel(ctx, CopiaLocal(db, ajustes) {}, CopiasPrevias(ctx) { ByteArray(32) }, ajustes, reloj, SavedStateHandle())); capturar("b_copias", oscuro) { DatosScreen(vm) {} } }
    @Test fun bienvenida() { val vm = crear(AjustesViewModel(ajustes)); capturar("c_bienvenida", oscuro) { Bienvenida(oscuro, vm, {}, {}) } }

    /** Un año largo, con un mes entero sin registros en medio. */
    private fun unAnio() = runBlocking {
        (0L..405L step 3).filter { it !in 200L..235L }.forEach { n ->
            pesos.guardar(DatosPeso(d(12).minusDays(420).plusDays(n), LocalTime.of(8, 0), (82_600 - n * 9 + (n * 37 % 11) * 60).toInt()))
        }
    }
    private fun estadisticas(nombre: String, a: Ajustes, estado: SavedStateHandle = SavedStateHandle()) {
        datos(); val vm = crear(EstadisticasViewModel(estado, pesos, medidas, ajustes, reloj)); capturar(nombre, a) { EstadisticasScreen(vm, PaddingValues()) {} }
    }
    private fun calendario(nombre: String, a: Ajustes) { datos(); val vm = crear(CalendarioViewModel(pesos, medidas, ajustes, reloj)); capturar(nombre, a) { CalendarioScreen(vm, PaddingValues(), { _, _ -> }, {}, {}) } }

    @Test @Config(qualifiers = "w400dp-h1500dp-xhdpi") fun inicioEntero() = inicio("d_inicio_entero", oscuro)
    @Test @Config(qualifiers = "w1100dp-h800dp-land-mdpi") fun inicioEnTablet() = inicio("e_inicio_tablet", claro)
    @Test @Config(qualifiers = "w400dp-h1500dp-xhdpi") fun estadisticasDelMes() { unAnio(); estadisticas("f_estadisticas_mes", oscuro) }
    @Test @Config(qualifiers = "w400dp-h1500dp-xhdpi") fun estadisticasDeTodo() { unAnio(); estadisticas("g_estadisticas_todo", claro, SavedStateHandle(mapOf("periodo" to "T"))) }
    @Test @Config(qualifiers = "w400dp-h1500dp-xhdpi") fun estadisticasConTextoMuyGrande() =
        estadisticas("h_estadisticas_texto_muy_grande", claro.copy(tamanoTexto = TamanoTexto.MUY_GRANDE), SavedStateHandle(mapOf("tipo" to "cintura")))
    @Test fun calendarioOscuro() = calendario("i_calendario_oscuro", oscuro)
    @Test fun calendarioConTextoMuyGrande() = calendario("j_calendario_texto_muy_grande", claro.copy(tamanoTexto = TamanoTexto.MUY_GRANDE))
    @Test fun panelDelDia() {
        datos()
        val vm = crear(CalendarioViewModel(pesos, medidas, ajustes, reloj)).apply { elegir(d(14)) }
        val e = runBlocking { vm.ui.hasta { it.elegido != null }.elegido!! }
        capturar("k_panel_del_dia", oscuro) { androidx.compose.foundation.layout.Column { PanelDia(e, {}, {}, {}) } }
    }

    /** Un registro, todos iguales y un hueco en medio, con la letra más grande que admite el móvil. */
    @Test @Config(qualifiers = "w360dp-h900dp-xhdpi", fontScale = 2f) fun graficasRaras() {
        fun g(vararg p: Pair<Int, Int>) = datosGrafica(p.map { Punto(d(it.first), it.second) }, d(1).minusDays(20)..d(15), Agrupacion.DIA, TIPO_PESO, Formato(), d(15))
        capturar("l_graficas_raras", claro) {
            androidx.compose.foundation.layout.Column {
                Grafica(g(15 to 78_400), alto = 160.dp, interactiva = false)
                Grafica(g(1 to 78_400, 5 to 78_400, 9 to 78_400), alto = 160.dp, interactiva = false)
                Grafica(g(1 to 79_000, 2 to 78_800, 15 to 78_400), alto = 160.dp, interactiva = false)
            }
        }
    }
}
