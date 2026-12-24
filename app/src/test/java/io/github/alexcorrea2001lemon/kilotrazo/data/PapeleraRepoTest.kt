package io.github.alexcorrea2001lemon.kilotrazo.data

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DatosPeso
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DeshacerRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.MedidasRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PapeleraRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PesosRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoGuardar.DiaOcupado
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoGuardar.Guardado
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class PapeleraRepoTest {
    private lateinit var db: KiloTrazoDb
    private lateinit var reloj: RelojFijo
    private lateinit var pesos: PesosRepo
    private lateinit var medidas: MedidasRepo
    private lateinit var papelera: PapeleraRepo
    private lateinit var deshacer: DeshacerRepo
    private val dia = 86_400_000L

    @Before fun preparar() {
        db = dbPrueba()
        reloj = RelojFijo()
        pesos = PesosRepo(db, reloj) {}
        medidas = MedidasRepo(db, reloj) {}
        papelera = PapeleraRepo(db, reloj) {}
        deshacer = DeshacerRepo(db, reloj) {}
    }
    @After fun cerrar() = db.close()

    private suspend fun peso(n: Int, g: Int) = (pesos.guardar(DatosPeso(d(n), null, g)) as Guardado).ids.single()
    private suspend fun cintura(n: Int, v: Int) = (medidas.guardar(d(n), null, mapOf("cintura" to v), "") as Guardado).ids.single()

    @Test fun recuperaPesosYMedidas() = runBlocking {
        val a = peso(15, 78_400)
        val m = cintura(15, 8_400)
        pesos.borrar(a); medidas.borrar(m)
        assertEquals(setOf(null, "cintura"), papelera.borrados().first().map { it.tipoId }.toSet())
        papelera.recuperar(a); papelera.recuperar(m)
        assertEquals(a, pesos.enFecha(d(15))!!.id)
        assertEquals(listOf(m), medidas.enFecha(d(15)).map { it.id })
        assertEquals(0, papelera.borrados().first().size)
    }

    @Test fun recuperarSobreUnDiaOcupadoPregunta() = runBlocking {
        val a = peso(15, 78_400)
        pesos.borrar(a)
        val b = peso(15, 78_100)
        assertEquals(DiaOcupado(listOf(b)), papelera.recuperar(a))
        assertEquals(b, pesos.enFecha(d(15))!!.id)
        val r = papelera.recuperar(a, sustituir = true) as Guardado
        assertEquals(a, pesos.enFecha(d(15))!!.id)
        assertNotNull(db.pesos().obtener(b)!!.deletedAt)
        assertTrue(deshacer.deshacer(r.deshacer))
        assertEquals(b, pesos.enFecha(d(15))!!.id)
    }

    @Test fun recuperarUnaMedidaSobreOtraPregunta() = runBlocking {
        val a = cintura(15, 8_400)
        medidas.borrar(a)
        val b = cintura(15, 8_300)
        assertEquals(DiaOcupado(listOf(b)), papelera.recuperar(a))
        papelera.recuperar(a, sustituir = true)
        assertEquals(listOf(a), medidas.enFecha(d(15)).map { it.id })
    }

    @Test fun seVaciaALosTreintaDias() = runBlocking {
        val a = peso(15, 78_400)
        val m = cintura(15, 8_400)
        pesos.borrar(a); medidas.borrar(m)
        val borrado = db.pesos().obtener(a)!!.deletedAt!!
        reloj.ms = borrado + 29 * dia
        papelera.purgar()
        reloj.ms = borrado + 29 * dia
        assertEquals(1, papelera.borrados().first().first { it.id == a }.diasRestantes)
        reloj.ms = db.medidas().obtener(m)!!.deletedAt!! + 30 * dia + 1
        papelera.purgar()
        assertNull(db.pesos().obtener(a))
        assertNull(db.medidas().obtener(m))
        assertEquals("también desaparecen sus cambios", 0, db.cambios().volcar().size)
    }

    @Test fun purgarNoTocaLoActivo() = runBlocking {
        val a = peso(15, 78_400)
        reloj.ms = 400 * dia
        papelera.purgar()
        assertNotNull(db.pesos().obtener(a))
    }

    @Test fun eliminarSoloAlcanzaALaPapelera() = runBlocking {
        val a = peso(14, 78_400)
        val b = peso(15, 78_100)
        pesos.borrar(a)
        papelera.eliminar(listOf(a, b))
        assertEquals(listOf(b), db.pesos().volcar().map { it.id })
    }
}
