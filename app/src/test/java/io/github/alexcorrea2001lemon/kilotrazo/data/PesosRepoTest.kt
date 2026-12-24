package io.github.alexcorrea2001lemon.kilotrazo.data

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DatosPeso
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DeshacerRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PesosRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoGuardar.DiaOcupado
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoGuardar.FechaFutura
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoGuardar.Guardado
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class PesosRepoTest {
    private lateinit var db: KiloTrazoDb
    private lateinit var repo: PesosRepo
    private lateinit var deshacer: DeshacerRepo
    private var avisos = 0

    @Before fun preparar() {
        db = dbPrueba()
        val reloj = RelojFijo()
        repo = PesosRepo(db, reloj) { avisos++ }
        deshacer = DeshacerRepo(db, reloj) { avisos++ }
    }
    @After fun cerrar() = db.close()

    private suspend fun guardar(f: LocalDate, g: Int, id: String? = null, sustituir: Boolean = false) =
        repo.guardar(DatosPeso(f, LocalTime.of(8, 0), g, "nota"), id, sustituir) as Guardado
    private suspend fun nuevo(f: LocalDate, g: Int) = guardar(f, g).ids.single()
    private suspend fun todo() = db.pesos().volcar().sortedBy { it.id }

    @Test fun guardaYAvisa() = runBlocking {
        nuevo(d(15), 78_400)
        assertEquals(78_400, repo.enFecha(d(15))!!.gramos)
        assertTrue(avisos > 0)
    }

    @Test fun segundoPesoDelDiaNoSeCrea() = runBlocking {
        val a = nuevo(d(15), 78_400)
        assertEquals(DiaOcupado(listOf(a)), repo.guardar(DatosPeso(d(15), null, 78_100)))
        assertEquals(listOf(78_400), repo.pesos().first().map { it.gramos })
    }

    @Test fun sustituirMandaElAnteriorALaPapelera() = runBlocking {
        val a = nuevo(d(15), 78_400)
        guardar(d(15), 78_100, sustituir = true)
        assertNotNull(db.pesos().obtener(a)!!.deletedAt)
        assertEquals(78_100, repo.enFecha(d(15))!!.gramos)
    }

    @Test fun editarNoCreaOtroYAnotaElCambio() = runBlocking {
        val a = nuevo(d(15), 78_400)
        guardar(d(15), 78_100, id = a)
        assertEquals(1, db.pesos().volcar().size)
        val c = repo.cambios(a).first().filter { it.campo != "creado" }
        assertEquals(listOf(Triple("valor", "78400", "78100")), c.map { Triple(it.campo, it.antes, it.despues) })
    }

    @Test fun editarNoTocaLaFechaDeCreacion() = runBlocking {
        val a = nuevo(d(15), 78_400)
        val creado = db.pesos().obtener(a)!!.createdAt
        guardar(d(15), 78_100, id = a)
        assertEquals(creado, db.pesos().obtener(a)!!.createdAt)
    }

    @Test fun moverAUnDiaOcupadoPregunta() = runBlocking {
        val a = nuevo(d(14), 78_400)
        val b = nuevo(d(15), 78_100)
        assertEquals(DiaOcupado(listOf(b)), repo.guardar(DatosPeso(d(15), null, 78_400), id = a))
        assertEquals(d(14), db.pesos().obtener(a)!!.fecha)
    }

    @Test fun moverSustituyendo() = runBlocking {
        val a = nuevo(d(14), 78_400)
        val b = nuevo(d(15), 78_100)
        guardar(d(15), 78_400, id = a, sustituir = true)
        assertEquals(a, repo.enFecha(d(15))!!.id)
        assertNull(repo.enFecha(d(14)))
        assertNotNull(db.pesos().obtener(b)!!.deletedAt)
    }

    @Test fun fechaFuturaNoSeGuarda() = runBlocking {
        assertEquals(FechaFutura, repo.guardar(DatosPeso(d(16), null, 78_400)))
        assertEquals(0, db.pesos().volcar().size)
    }

    @Test fun masCercano() = runBlocking {
        assertNull(repo.masCercano(d(15), null))
        val a = nuevo(d(10), 78_000)
        val b = nuevo(d(14), 79_000)
        assertEquals(b, repo.masCercano(d(15), null)!!.id)
        assertEquals("a igual distancia, el anterior", a, repo.masCercano(d(12), null)!!.id)
        assertEquals(b, repo.masCercano(d(13), null)!!.id)
        assertEquals("sin contarse a sí mismo", a, repo.masCercano(d(14), b)!!.id)
    }

    @Test fun deshacerCrear() = runBlocking {
        val r = guardar(d(15), 78_400)
        assertTrue(deshacer.deshacer(r.deshacer))
        assertEquals(0, db.pesos().volcar().size)
    }

    @Test fun deshacerEditarMoverBorrarYSustituir() = runBlocking {
        val a = nuevo(d(14), 78_400)
        nuevo(d(15), 78_100)
        val antes = todo()
        assertTrue(deshacer.deshacer(guardar(d(14), 78_900, id = a).deshacer)); assertEquals(antes, todo())
        assertTrue(deshacer.deshacer(guardar(d(13), 78_400, id = a).deshacer)); assertEquals(antes, todo())
        assertTrue(deshacer.deshacer(repo.borrar(a))); assertEquals(antes, todo())
        assertTrue(deshacer.deshacer(guardar(d(15), 77_000, sustituir = true).deshacer)); assertEquals(antes, todo())
        assertTrue(deshacer.deshacer(guardar(d(15), 78_400, id = a, sustituir = true).deshacer)); assertEquals(antes, todo())
    }

    @Test fun deshacerNoPisaUnDiaOcupadoDeNuevo() = runBlocking {
        val a = nuevo(d(15), 78_400)
        val u = repo.borrar(a)
        val b = nuevo(d(15), 78_100)
        val antes = todo()
        assertFalse(deshacer.deshacer(u))
        assertEquals(antes, todo())
        assertEquals(b, repo.enFecha(d(15))!!.id)
    }
}
