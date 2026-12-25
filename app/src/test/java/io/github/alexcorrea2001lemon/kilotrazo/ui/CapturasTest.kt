package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.Celda
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.AjustesScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.AjustesViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.AparienciaScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.DatosScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.DatosViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.UnidadesScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.altura.AlturaScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.altura.AlturaViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.calendario.CalendarioScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.calendario.CalendarioViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Formato
import io.github.alexcorrea2001lemon.kilotrazo.ui.drive.ConflictosScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.drive.DriveScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.drive.DriveViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.estadisticas.EstadisticasScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.estadisticas.EstadisticasViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.FormularioPesoScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.FormularioPesoViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.PanelFechaHora
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.Grafica
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.datosGrafica
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.DetalleScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.DetalleViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.HistorialScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.HistorialViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.inicio.InicioScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.inicio.InicioViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.nav.BarraPestanas
import io.github.alexcorrea2001lemon.kilotrazo.ui.nav.Bienvenida
import io.github.alexcorrea2001lemon.kilotrazo.ui.nav.Rutas
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Acento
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
import org.robolectric.shadows.ShadowDialog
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
        ajustes.altura(17_800)
    }

    private fun conDosPesos() = runBlocking { conPeso(14, 79_000); conPeso(15, 78_400); ajustes.altura(17_800) }

    /** [pestana]: con la barra de abajo, como en la app. */
    private fun capturar(nombre: String, a: Ajustes, pestana: String? = null, antes: (() -> Unit)? = null, pantalla: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false // hay animaciones que no terminan nunca
        compose.setContent { KiloTrazoTheme(a) { Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { if (pestana == null) pantalla() else Column { Box(Modifier.weight(1f)) { pantalla() }; BarraPestanas(pestana, {}, {}) } } } }
        repeat(12) { compose.mainClock.advanceTimeBy(150); Thread.sleep(60) }
        if (antes != null) { antes(); repeat(8) { compose.mainClock.advanceTimeBy(150); Thread.sleep(60) } }
        lateinit var b: Bitmap
        compose.runOnUiThread {
            // Si hay una ventana abierta desde abajo, es lo que se quiere ver.
            val v = (ShadowDialog.getLatestDialog()?.takeIf { it.isShowing }?.window ?: compose.activity.window).decorView
            b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(Canvas(b))
        }
        val colores = HashSet<Int>()
        for (y in 0 until b.height step 9) for (x in 0 until b.width step 9) colores += b.getPixel(x, y)
        assertTrue("$nombre parece vacía", colores.size > 5)
        File("build/capturas").apply { mkdirs() }.resolve("$nombre.webp").outputStream().use { b.compress(Bitmap.CompressFormat.WEBP_LOSSY, 82, it) }
    }

    private fun inicio(nombre: String, a: Ajustes) { datos(); val vm = crear(InicioViewModel(pesos, ajustes, drive, reloj)); capturar(nombre, a, Rutas.INICIO) { InicioScreen(vm, PaddingValues(), {}, {}, {}, {}, {}, {}, {}, {}) } }

    @Test fun inicioOscuro() = inicio("1_inicio_oscuro", oscuro)
    @Test fun inicioConDosPesos() {
        conDosPesos(); val vm = crear(InicioViewModel(pesos, ajustes, drive, reloj)); capturar("p_inicio_dos_pesos", oscuro) { InicioScreen(vm, PaddingValues(), {}, {}, {}, {}, {}, {}, {}, {}) }
    }
    @Test fun inicioDosDiasDespues() {
        runBlocking { conPeso(12, 79_000); conPeso(14, 78_400); ajustes.altura(17_800) }
        val vm = crear(InicioViewModel(pesos, ajustes, drive, reloj)); capturar("p_inicio_desde_el_martes", oscuro) { InicioScreen(vm, PaddingValues(), {}, {}, {}, {}, {}, {}, {}, {}) }
    }
    @Test fun inicioClaro() = inicio("2_inicio_claro", claro)
    @Test fun inicioConTextoMuyGrande() = inicio("3_inicio_texto_muy_grande", claro.copy(tamanoTexto = TamanoTexto.MUY_GRANDE))
    @Test fun inicioVacio() { val vm = crear(InicioViewModel(pesos, ajustes, drive, reloj)); capturar("4_inicio_vacio", oscuro) { InicioScreen(vm, PaddingValues(), {}, {}, {}, {}, {}, {}, {}, {}) } }
    @Test fun peso() { datos(); reloj.fecha = d(16); val vm = crear(FormularioPesoViewModel(SavedStateHandle(), pesos, ajustes, reloj)); capturar("5_apuntar_peso", oscuro) { FormularioPesoScreen(vm, {}, { _, _ -> }) } }
    @Test fun pesoConTextoMuyGrande() { datos(); val vm = crear(FormularioPesoViewModel(SavedStateHandle(), pesos, ajustes, reloj)); capturar("6_apuntar_texto_muy_grande", claro.copy(tamanoTexto = TamanoTexto.MUY_GRANDE)) { FormularioPesoScreen(vm, {}, { _, _ -> }) } }
    @Test fun historial() { datos(); val vm = crear(HistorialViewModel(pesos, ajustes, reloj)); capturar("7_historial", oscuro, Rutas.HISTORIAL) { HistorialScreen(vm, PaddingValues(), {}, {}, { _, _ -> }) } }
    @Test fun detalle() {
        datos()
        val id = runBlocking { pesos.enFecha(d(15))!!.id }
        val vm = crear(DetalleViewModel(SavedStateHandle(mapOf("id" to id)), pesos, ajustes, reloj))
        capturar("8_detalle", claro) { DetalleScreen(vm, {}, {}, { _, _ -> }) }
    }
    @Test fun apariencia() { val vm = crear(AjustesViewModel(ajustes)); capturar("9_apariencia", oscuro) { AparienciaScreen(vm) {} } }
    @Test fun altura() { datos(); val vm = crear(AlturaViewModel(SavedStateHandle(), pesos, ajustes)); capturar("a_altura", claro) { AlturaScreen(vm) {} } }
    @Test fun unidades() { datos(); val a = crear(AjustesViewModel(ajustes)); runBlocking { a.ajustes.hasta { it.altura != null } }; capturar("m_unidades", oscuro) { UnidadesScreen(a, {}, {}) } }
    @Test fun copias() { val vm = crear(DatosViewModel(ctx, CopiaLocal(db, ajustes) {}, CopiasPrevias(ctx) { ByteArray(32) }, ajustes, reloj, SavedStateHandle())); capturar("b_copias", oscuro) { DatosScreen(vm) {} } }
    @Test fun bienvenida() { val vm = crear(AjustesViewModel(ajustes)); capturar("c_bienvenida", oscuro) { Bienvenida(oscuro, vm, {}, {}, {}) } }

    /** Un año largo, con un mes entero sin registros en medio. */
    private fun unAnio() = runBlocking {
        (0L..405L step 3).filter { it !in 200L..235L }.forEach { n ->
            pesos.guardar(DatosPeso(d(12).minusDays(420).plusDays(n), LocalTime.of(8, 0), (82_600 - n * 9 + (n * 37 % 11) * 60).toInt()))
        }
    }
    private fun estadisticas(nombre: String, a: Ajustes, estado: SavedStateHandle = SavedStateHandle()) {
        datos(); val vm = crear(EstadisticasViewModel(estado, pesos, ajustes, reloj)); capturar(nombre, a, Rutas.ESTADISTICAS) { EstadisticasScreen(vm, PaddingValues()) {} }
    }
    private fun calendario(nombre: String, a: Ajustes) { datos(); val vm = crear(CalendarioViewModel(SavedStateHandle(), pesos, ajustes, reloj)); capturar(nombre, a, Rutas.CALENDARIO) { CalendarioScreen(vm, PaddingValues(), { _, _ -> }, {}) } }

    @Test @Config(qualifiers = "w400dp-h1500dp-xhdpi") fun inicioEntero() = inicio("d_inicio_entero", oscuro)
    @Test @Config(qualifiers = "w1100dp-h800dp-land-mdpi") fun inicioEnTablet() = inicio("e_inicio_tablet", claro)
    @Test @Config(qualifiers = "w400dp-h1500dp-xhdpi") fun estadisticasDelMes() { unAnio(); estadisticas("f_estadisticas_mes", oscuro) }
    @Test @Config(qualifiers = "w400dp-h1500dp-xhdpi") fun estadisticasDeTodo() { unAnio(); estadisticas("g_estadisticas_todo", claro, SavedStateHandle(mapOf("periodo" to "T"))) }
    @Test @Config(qualifiers = "w400dp-h1500dp-xhdpi") fun estadisticasConTextoMuyGrande() =
        estadisticas("h_estadisticas_texto_muy_grande", claro.copy(tamanoTexto = TamanoTexto.MUY_GRANDE), SavedStateHandle(mapOf("tipo" to "imc")))
    @Test fun calendarioOscuro() = calendario("i_calendario_oscuro", oscuro)
    @Test fun calendarioConTextoMuyGrande() = calendario("j_calendario_texto_muy_grande", claro.copy(tamanoTexto = TamanoTexto.MUY_GRANDE))
    private fun conDrive(antes: suspend () -> Unit = {}): DriveViewModel {
        datos(); runBlocking { drive.conectar(null); antes(); drive.sincronizar() }
        return crear(DriveViewModel(drive, PermisoFalso(), ajustes, reloj, SavedStateHandle()))
    }
    /** Un peso cambiado en los dos sitios, una fila que no se entiende y otra corregida. */
    private suspend fun conLios() {
        val p = pesos.enFecha(d(3))!!
        pesos.guardar(DatosPeso(d(3), LocalTime.of(8, 0), 79_000, "Después de correr"), p.id)
        nube.aMano { f -> f[2][2] = Celda("77.9"); f[4][2] = Celda("79.2"); f += mutableListOf(Celda("2/3/2030"), Celda(""), Celda("setenta")) }
    }
    private fun sinDrive() = crear(DriveViewModel(drive, PermisoFalso(), ajustes, reloj, SavedStateHandle()))
    @Test fun driveSinConectar() { val vm = sinDrive(); capturar("q_drive_elegir", oscuro) { DriveScreen(vm, {}, {}) } }
    @Test fun driveConectado() { val vm = conDrive(); capturar("r_drive", claro) { DriveScreen(vm, {}, {}) } }
    @Test @Config(qualifiers = "w400dp-h1500dp-xhdpi") fun driveConLios() { val vm = conDrive(::conLios); capturar("s_drive_lios", oscuro) { DriveScreen(vm, {}, {}) } }
    @Test @Config(qualifiers = "w400dp-h1500dp-xhdpi") fun driveConTextoMuyGrande() { val vm = conDrive(::conLios); capturar("t_drive_texto_muy_grande", claro.copy(tamanoTexto = TamanoTexto.MUY_GRANDE)) { DriveScreen(vm, {}, {}) } }
    @Test @Config(qualifiers = "w1100dp-h800dp-land-mdpi") fun driveEnTablet() { val vm = conDrive(); capturar("u_drive_tablet", claro) { DriveScreen(vm, {}, {}) } }
    @Test fun conflictos() { val vm = conDrive(::conLios); capturar("v_conflictos", oscuro) { ConflictosScreen(vm, {}) } }
    @Test fun ajustesLista() { val vm = crear(AjustesViewModel(ajustes)); capturar("w_ajustes", oscuro) { AjustesScreen(vm, "Al día", {}, {}) } }
    @Test fun inicioConAvisoDeDrive() {
        conDrive(::conLios); val vm = crear(InicioViewModel(pesos, ajustes, drive, reloj)); capturar("x_inicio_aviso_drive", oscuro) { InicioScreen(vm, PaddingValues(), {}, {}, {}, {}, {}, {}, {}, {}) }
    }
    @Test fun inicioAmoled() = inicio("k_inicio_amoled", oscuro.copy(tema = Tema.AMOLED, acento = Acento.TURQUESA))
    @Test fun inicioOculto() { runBlocking { ajustes.modoDiscreto(true) }; inicio("n_inicio_oculto", claro) }
    @Test fun pesoOculto() {
        datos(); runBlocking { ajustes.modoDiscreto(true) }
        val vm = crear(FormularioPesoViewModel(SavedStateHandle(), pesos, ajustes, reloj)); capturar("o_peso_oculto", oscuro) { FormularioPesoScreen(vm, {}, { _, _ -> }) }
    }

    /** Casi cuatro años pesándose más o menos una vez al mes: así usa la app mucha gente. En violeta en vez del coral. */
    private val violeta = oscuro.copy(acento = Acento.VIOLETA)
    private fun variosAnios() = runBlocking {
        val g = listOf(753, 756, 751, 748, 752, 747, 744, 746, 741, 743, 738, 735, 739, 736, 733, 737, 732, 734, 729, 731, 726, 728, 727, 724)
        g.forEachIndexed { i, x -> val hace = 40L - i * 40 / 24; pesos.guardar(DatosPeso(d(9).minusMonths(hace), LocalTime.of(9, 5), x * 100)) }
        pesos.guardar(DatosPeso(d(2), LocalTime.of(9, 12), 72_300, "Antes de desayunar"))
        ajustes.altura(17_200)
    }
    @Test fun inicioVariosAnios() { variosAnios(); val vm = crear(InicioViewModel(pesos, ajustes, drive, reloj)); capturar("ya_inicio", violeta, Rutas.INICIO) { InicioScreen(vm, PaddingValues(), {}, {}, {}, {}, {}, {}, {}, {}) } }
    @Test fun historialVariosAnios() { variosAnios(); val vm = crear(HistorialViewModel(pesos, ajustes, reloj)); capturar("yb_historial", violeta, Rutas.HISTORIAL) { HistorialScreen(vm, PaddingValues(), {}, {}, { _, _ -> }) } }
    @Test fun historialBuscando() {
        variosAnios(); val vm = crear(HistorialViewModel(pesos, ajustes, reloj)); vm.filtrar { it.copy(texto = "desayunar") }
        capturar("yc_historial_buscar", claro, Rutas.HISTORIAL) { HistorialScreen(vm, PaddingValues(), {}, {}, { _, _ -> }) }
    }
    @Test fun historialConTextoMuyGrande() { variosAnios(); val vm = crear(HistorialViewModel(pesos, ajustes, reloj)); capturar("yd_historial_texto_muy_grande", claro.copy(tamanoTexto = TamanoTexto.MUY_GRANDE), Rutas.HISTORIAL) { HistorialScreen(vm, PaddingValues(), {}, {}, { _, _ -> }) } }
    @Test fun calendarioVariosAnios() {
        variosAnios(); val vm = crear(CalendarioViewModel(SavedStateHandle(mapOf("dia" to d(2).toEpochDay())), pesos, ajustes, reloj))
        capturar("ye_calendario", violeta, Rutas.CALENDARIO) { CalendarioScreen(vm, PaddingValues(), { _, _ -> }, {}) }
    }
    @Test @Config(qualifiers = "w400dp-h1200dp-xhdpi") fun estadisticasVariosAnios() { variosAnios(); val vm = crear(EstadisticasViewModel(SavedStateHandle(mapOf("periodo" to "T")), pesos, ajustes, reloj)); capturar("yf_estadisticas", violeta, Rutas.ESTADISTICAS) { EstadisticasScreen(vm, PaddingValues()) {} } }
    private fun calendarioDe(nombre: String, a: Ajustes, dia: Int, anio: Boolean = false) {
        variosAnios(); val vm = crear(CalendarioViewModel(SavedStateHandle(mapOf("dia" to d(dia).toEpochDay())), pesos, ajustes, reloj))
        capturar(nombre, a, Rutas.CALENDARIO, antes = { if (anio) compose.onNodeWithText("Marzo 2030").performClick() }) { CalendarioScreen(vm, PaddingValues(), { _, _ -> }, {}) }
    }
    @Test fun calendarioSinPeso() = calendarioDe("yo_calendario_sin_peso", violeta, 15)
    @Test fun calendarioDelAnio() = calendarioDe("yp_calendario_anio", violeta, 2, anio = true)
    @Test fun calendarioAmarillo() = calendarioDe("yq_calendario_amarillo", oscuro.copy(acento = Acento.AMBAR), 2)
    @Test fun calendarioAzul() = calendarioDe("yr_calendario_azul", oscuro.copy(acento = Acento.AZUL), 2)
    @Test fun calendarioClaro() = calendarioDe("ys_calendario_claro", claro.copy(acento = Acento.LIMA), 2)
    @Test @Config(qualifiers = "w1100dp-h800dp-land-mdpi") fun calendarioEnTablet() = calendarioDe("yt_calendario_tablet", violeta, 2)
    private fun unAnioComparado(nombre: String, a: Ajustes) {
        variosAnios(); val vm = crear(EstadisticasViewModel(SavedStateHandle(mapOf("periodo" to "A_2029", "comparar" to "A_2028")), pesos, ajustes, reloj)); capturar(nombre, a, Rutas.ESTADISTICAS) { EstadisticasScreen(vm, PaddingValues()) {} }
    }
    @Test @Config(qualifiers = "w400dp-h1200dp-xhdpi") fun estadisticasComparando() = unAnioComparado("ym_estadisticas_comparar", violeta)
    @Test @Config(qualifiers = "w400dp-h1500dp-xhdpi") fun estadisticasComparandoConTextoMuyGrande() = unAnioComparado("yn_estadisticas_comparar_grande", claro.copy(tamanoTexto = TamanoTexto.MUY_GRANDE))
    private fun unPeso(nombre: String, a: Ajustes, antes: suspend () -> Unit = {}) {
        variosAnios(); val id = runBlocking { antes(); pesos.enFecha(d(2))!!.id }
        val vm = crear(DetalleViewModel(SavedStateHandle(mapOf("id" to id)), pesos, ajustes, reloj)); capturar(nombre, a) { DetalleScreen(vm, {}, {}, { _, _ -> }) }
    }
    @Test fun unPesoEnLaCinta() = unPeso("yg_un_peso", violeta)
    @Test fun unPesoCorregidoConTextoMuyGrande() = unPeso("yh_un_peso_texto_muy_grande", claro.copy(tamanoTexto = TamanoTexto.MUY_GRANDE)) { pesos.guardar(DatosPeso(d(2), LocalTime.of(9, 12), 72_500), pesos.enFecha(d(2))!!.id) }
    @Test fun unPesoOculto() = unPeso("yi_un_peso_oculto", oscuro) { ajustes.modoDiscreto(true) }
    @Test fun apuntarVioleta() { variosAnios(); val vm = crear(FormularioPesoViewModel(SavedStateHandle(), pesos, ajustes, reloj)); capturar("yj_apuntar", violeta) { FormularioPesoScreen(vm, {}, { _, _ -> }) } }
    @Test fun fechaYHora() = capturar("yk_fecha_y_hora", violeta) { PanelFechaHora(d(15), LocalTime.of(8, 12), d(15), setOf(d(2), d(9)), {}, {}, {}) }
    @Test fun driveVioleta() { val vm = conDrive(); capturar("yl_drive", violeta) { DriveScreen(vm, {}, {}) } }

    /** Un registro, todos iguales y un hueco en medio, con la letra más grande que admite el móvil. */
    @Test @Config(qualifiers = "w360dp-h900dp-xhdpi", fontScale = 2f) fun graficasRaras() {
        fun g(vararg p: Pair<Int, Int>) = datosGrafica(p.map { Punto(d(it.first), it.second) }, d(1).minusDays(20)..d(15), Agrupacion.DIA, TIPO_PESO, Formato(), d(15))
        capturar("l_graficas_raras", claro) {
            androidx.compose.foundation.layout.Column {
                Grafica(g(15 to 78_400), alto = 160.dp)
                Grafica(g(1 to 78_400, 5 to 78_400, 9 to 78_400), alto = 160.dp)
                Grafica(g(1 to 79_000, 2 to 78_800, 15 to 78_400), alto = 160.dp)
            }
        }
    }
}
