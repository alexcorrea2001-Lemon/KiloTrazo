package io.github.alexcorrea2001lemon.kilotrazo.data

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DeshacerRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.MedidasRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoGuardar.DiaOcupado
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoGuardar.FechaFutura
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoGuardar.Guardado
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoTipo.Hecho
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoTipo.NombreRepetido
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoTipo.NombreVacio
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class MedidasRepoTest {
    private lateinit var db: KiloTrazoDb
    private lateinit var repo: MedidasRepo
    private lateinit var deshacer: DeshacerRepo

    @Before fun preparar() {
        db = dbPrueba()
        val reloj = RelojFijo()
        repo = MedidasRepo(db, reloj) {}
        deshacer = DeshacerRepo(db, reloj) {}
        runBlocking { repo.prepararTipos() }
    }
    @After fun cerrar() = db.close()

    private suspend fun una(tipo: String, n: Int, v: Int) = (repo.guardar(d(n), null, mapOf(tipo to v), "") as Guardado).ids.single()
    private suspend fun nombres() = repo.tipos().first().map { it.nombre }

    @Test fun tiposInicialesUnaSolaVez() = runBlocking {
        repo.prepararTipos()
        assertEquals(listOf("Cintura", "Pecho", "Cadera", "Brazo", "Muslo"), nombres())
    }

    @Test fun nombresRepetidosOVacios() = runBlocking {
        assertTrue(repo.crearTipo("Gemelo") is Hecho)
        assertEquals(NombreRepetido, repo.crearTipo("  GEMÉLO "))
        assertEquals(NombreRepetido, repo.crearTipo("cintura"))
        assertEquals(NombreVacio, repo.crearTipo("  "))
        assertEquals(6, nombres().size)
    }

    @Test fun renombrar() = runBlocking {
        assertEquals(NombreRepetido, repo.renombrarTipo("brazo", "Muslo"))
        assertEquals("cambiar solo mayúsculas sí vale", Hecho("brazo"), repo.renombrarTipo("brazo", "BRAZO"))
        assertEquals(Hecho("brazo"), repo.renombrarTipo("brazo", " Brazo derecho "))
        assertTrue("Brazo derecho" in nombres())
    }

    @Test fun ordenar() = runBlocking {
        repo.ordenarTipos(listOf("muslo", "cintura", "pecho", "cadera", "brazo"))
        assertEquals(listOf("Muslo", "Cintura", "Pecho", "Cadera", "Brazo"), nombres())
        repo.crearTipo("Gemelo")
        assertEquals("los nuevos van al final", "Gemelo", nombres().last())
    }

    @Test fun guardaVariasDeUnaVezYSeDeshacenJuntas() = runBlocking {
        val r = repo.guardar(d(15), null, mapOf("cintura" to 8_400, "pecho" to 10_150), "por la mañana") as Guardado
        assertEquals(2, r.ids.size)
        assertEquals(setOf("por la mañana"), repo.medidas().first().map { it.notas }.toSet())
        assertTrue(deshacer.deshacer(r.deshacer))
        assertEquals(0, db.medidas().volcar().size)
    }

    @Test fun siUnaEstaOcupadaNoSeGuardaNinguna() = runBlocking {
        val a = una("cintura", 15, 8_400)
        assertEquals(DiaOcupado(listOf(a)), repo.guardar(d(15), null, mapOf("cintura" to 8_300, "pecho" to 10_150), ""))
        assertEquals(1, db.medidas().volcar().size)
    }

    @Test fun lasQueYaSeMostrabanSeEditan() = runBlocking {
        val a = una("cintura", 15, 8_400)
        repo.guardar(d(15), null, mapOf("cintura" to 8_300, "pecho" to 10_150), "", editando = setOf(a))
        assertEquals(8_300, db.medidas().obtener(a)!!.decimasMm)
        assertEquals(2, db.medidas().volcar().size)
    }

    @Test fun editarUnaYMoverlaAUnDiaOcupado() = runBlocking {
        val a = una("cintura", 14, 8_400)
        val b = una("cintura", 15, 8_300)
        assertEquals(DiaOcupado(listOf(b)), repo.editar(a, d(15), null, 8_400, ""))
        assertEquals(FechaFutura, repo.editar(a, d(16), null, 8_400, ""))
        val r = repo.editar(a, d(15), null, 8_400, "", sustituir = true) as Guardado
        assertEquals(listOf(a), repo.enFecha(d(15)).map { it.id })
        assertTrue(deshacer.deshacer(r.deshacer))
        assertEquals(listOf(b), repo.enFecha(d(15)).map { it.id })
    }

    @Test fun unTipoConRegistrosNoSeBorra() = runBlocking {
        val t = (repo.crearTipo("Gemelo") as Hecho).id
        val libre = (repo.crearTipo("Cuello") as Hecho).id
        repo.borrar(una(t, 15, 3_700))
        assertFalse("aunque estén en la papelera", repo.borrarTipo(t))
        assertFalse("los de serie tampoco", repo.borrarTipo("cintura"))
        assertTrue(repo.borrarTipo(libre))
        assertFalse("Cuello" in nombres())
    }

    @Test fun ocultarUnTipoNoQuitaSusRegistros() = runBlocking {
        una("cintura", 15, 8_400)
        repo.mostrarTipo("cintura", false)
        assertFalse(repo.tipos().first().first { it.id == "cintura" }.visible)
        assertEquals(1, repo.medidas().first().size)
    }

    @Test fun corregirUnaQueYaNoExisteSeDice() = runBlocking {
        assertEquals(io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoGuardar.NoExiste, repo.editar("no-existe", d(15), null, 8_400, ""))
    }
}
