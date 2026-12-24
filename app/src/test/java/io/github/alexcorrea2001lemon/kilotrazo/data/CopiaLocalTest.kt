package io.github.alexcorrea2001lemon.kilotrazo.data

import io.github.alexcorrea2001lemon.kilotrazo.data.copia.Copia
import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaCifrada
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaInvalida
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaLocal
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.convieneCopia
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DatosPeso
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.MedidasRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PesosRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoGuardar.Guardado
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoTipo.Hecho
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Logo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Tema
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalTime
import java.util.zip.GZIPOutputStream

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class CopiaLocalTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var db: KiloTrazoDb
    private lateinit var pesos: PesosRepo
    private lateinit var medidas: MedidasRepo
    private lateinit var ajustes: AjustesRepo
    private lateinit var copia: CopiaLocal

    @Before fun preparar() {
        db = dbPrueba()
        val reloj = RelojFijo()
        pesos = PesosRepo(db, reloj) {}
        medidas = MedidasRepo(db, reloj) {}
        ajustes = AjustesRepo(PreferenceDataStoreFactory.create { File(tmp.root, "ajustes.preferences_pb") })
        copia = CopiaLocal(db, ajustes) {}
        runBlocking { medidas.prepararTipos() }
    }
    @After fun cerrar() = db.close()

    private suspend fun peso(n: Int, g: Int) = (pesos.guardar(DatosPeso(d(n), LocalTime.of(8, 5), g, "nota «rara» ñ")) as Guardado).ids.single()
    private suspend fun volcado() = listOf(
        db.pesos().volcar().sortedBy { it.id }, db.medidas().volcar().sortedBy { it.id }, db.tipos().volcar(), db.cambios().volcar().map { it.copy(id = 0) },
    )
    private fun gz(json: String) = ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write(json.toByteArray()) } }.toByteArray()
    private fun json(pesos: String = "", medidas: String = "", formato: String = "kilotrazo", version: Int = 1) = gz(
        """{"formato":"$formato","version":$version,"creada":1,"pesos":[$pesos],"medidas":[$medidas],"cambios":[],"tipos":[{"id":"cintura","nombre":"Cintura","orden":0,"visible":true,"predefinido":true,"createdAt":1,"updatedAt":1}],"ajustes":{}}""",
    )
    private fun p(id: String, fecha: Int = 21_990, gramos: Int = 78_400) = """{"id":"$id","fecha":$fecha,"hora":null,"gramos":$gramos,"notas":"","createdAt":1,"updatedAt":1,"deletedAt":null}"""

    @Test fun idaYVueltaLoConservaTodo() = runBlocking {
        val a = peso(14, 78_400); peso(15, 78_100)
        val t = (medidas.crearTipo("Gemelo") as Hecho).id
        medidas.guardar(d(15), null, mapOf(t to 3_700, "cintura" to 8_400), "")
        medidas.mostrarTipo(t, false)
        pesos.borrar(a)
        ajustes.unidadPeso(UnidadPeso.LB); ajustes.tema(Tema.AMOLED); ajustes.icono(Logo.CINTA)
        val antes = volcado()
        val bytes = copia.exportar(5)
        db.pesos().vaciar(); db.medidas().vaciar(); db.tipos().vaciar(); db.cambios().vaciar()
        ajustes.unidadPeso(UnidadPeso.KG); ajustes.tema(Tema.CLARO); ajustes.icono(Logo.BASCULA)
        copia.restaurar(copia.leer(bytes))
        assertEquals(antes, volcado())
        val x = ajustes.ajustes.first()
        assertEquals(listOf(UnidadPeso.LB, Tema.AMOLED, Logo.CINTA), listOf(x.unidadPeso, x.tema, x.icono))
    }

    @Test fun restaurarNoTocaElBloqueo() = runBlocking {
        peso(15, 78_100)
        val bytes = copia.exportar(5)
        ajustes.bloqueo(true); ajustes.ocultarEnRecientes(true)
        copia.restaurar(copia.leer(bytes))
        assertTrue(ajustes.ajustes.first().let { it.bloqueo && it.ocultarEnRecientes })
    }

    @Test fun conContrasena() = runBlocking {
        peso(15, 78_100)
        val b = copia.exportar(5, "clave")
        assertThrows(CopiaCifrada::class.java) { copia.leer(b) }
        assertThrows(CopiaInvalida::class.java) { copia.leer(b, "otra") }
        assertEquals(1, copia.leer(b, "clave").pesos.size)
    }

    @Test fun loQueNoEsUnaCopiaSeRechaza() {
        assertEquals("la de control sí vale", 1, copia.leer(json(p("a"))).pesos.size)
        val mal = mapOf(
            "vacía" to ByteArray(0), "texto" to "hola".toByteArray(), "cortada" to json(p("a")).let { it.copyOf(it.size / 2) },
            "de Sycee" to json(p("a"), formato = "sycee"), "de una versión posterior" to json(p("a"), version = 2), "no es JSON" to gz("hola"),
        )
        mal.forEach { (nombre, b) -> assertThrows(nombre, CopiaInvalida::class.java) { copia.leer(b) } }
    }

    @Test fun losDatosIncoherentesSeRechazan() {
        val m = """{"id":"m","tipoId":"nada","fecha":21990,"hora":null,"decimasMm":8400,"notas":"","createdAt":1,"updatedAt":1,"deletedAt":null}"""
        val mal = mapOf(
            "dos pesos el mismo día" to json(p("a") + "," + p("b")), "id repetido" to json(p("a") + "," + p("a", fecha = 21_991)),
            "900 kg" to json(p("a", gramos = 900_000)), "medida de un tipo que no existe" to json(medidas = m),
        )
        mal.forEach { (nombre, b) -> assertThrows(nombre, CopiaInvalida::class.java) { copia.leer(b) } }
    }

    @Test fun siAlgoFallaAlRestaurarNoCambiaNada() = runBlocking {
        peso(15, 78_100)
        val antes = volcado()
        val c = copia.leer(json(p("a")))
        // Dos pesos activos el mismo día: la base de datos lo rechaza a mitad de la restauración.
        assertTrue(runCatching { copia.restaurar(c.copy(pesos = c.pesos + c.pesos.single().copy(id = "b"))) }.isFailure)
        assertEquals(antes, volcado())
    }

    @Test fun avisaCuandoPasaUnMes() {
        assertFalse("sin registros", convieneCopia(null, null, d(15)))
        assertFalse("se empezó hace poco", convieneCopia(null, d(1), d(15)))
        assertTrue("un mes sin ninguna copia", convieneCopia(null, d(15).minusDays(30), d(15)))
        assertFalse(convieneCopia(d(15).minusDays(29), d(15).minusDays(90), d(15)))
        assertTrue(convieneCopia(d(15).minusDays(30), d(15).minusDays(90), d(15)))
    }

    @Test fun laAlturaViajaEnLaCopia() = runBlocking {
        ajustes.altura(17_800)
        val bytes = copia.exportar(1)
        ajustes.altura(null)
        copia.restaurar(copia.leer(bytes))
        assertEquals(17_800, ajustes.ajustes.first().altura)
    }

    @Test fun unaCopiaSinAlturaNoBorraLaQueHay() = runBlocking {
        val bytes = copia.exportar(1)
        ajustes.altura(17_800)
        copia.restaurar(copia.leer(bytes))
        assertEquals(17_800, ajustes.ajustes.first().altura)
    }

    @Test fun unaAlturaImposibleNoSeRestaura() = runBlocking {
        ajustes.altura(17_800)
        val c = copia.leer(copia.exportar(1))
        val mala = java.io.ByteArrayOutputStream().also { s ->
            java.util.zip.GZIPOutputStream(s).use { it.write(kotlinx.serialization.json.Json { encodeDefaults = true }.encodeToString(Copia.serializer(), c.copy(ajustes = c.ajustes.copy(altura = 178))).toByteArray()) }
        }.toByteArray()
        assertThrows(CopiaInvalida::class.java) { copia.leer(mala) }
        Unit
    }
}
