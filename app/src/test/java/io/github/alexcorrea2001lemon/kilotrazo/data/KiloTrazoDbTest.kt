package io.github.alexcorrea2001lemon.kilotrazo.data

import android.app.Application
import android.database.sqlite.SQLiteConstraintException
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
import io.github.alexcorrea2001lemon.kilotrazo.data.db.MedidaEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.PesoEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.borrado
import io.github.alexcorrea2001lemon.kilotrazo.data.db.recuperado
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class KiloTrazoDbTest {
    private lateinit var db: KiloTrazoDb

    @Before fun preparar() { db = dbPrueba() }
    @After fun cerrar() = db.close()

    private fun peso(id: String, f: LocalDate) = PesoEntity(id, f, LocalTime.of(8, 12), 78_400, "", 1, 1)
    private fun medida(id: String, tipo: String, f: LocalDate) = MedidaEntity(id, tipo, f, null, 8_400, "", 1, 1)
    private fun noCabe(accion: suspend () -> Unit) { assertThrows(SQLiteConstraintException::class.java) { runBlocking { accion() } } }

    @Test fun dosPesosActivosElMismoDiaNoCaben() = runBlocking {
        db.pesos().guardarNuevo(peso("a", d(15)))
        noCabe { db.pesos().guardarNuevo(peso("b", d(15))) }
        assertEquals(listOf("a"), db.pesos().volcar().map { it.id })
    }

    @Test fun unBorradoDejaElDiaLibre() = runBlocking {
        db.pesos().guardarNuevo(peso("a", d(15)).borrado(9))
        db.pesos().guardarNuevo(peso("c", d(15)).borrado(9))
        db.pesos().guardarNuevo(peso("b", d(15)))
        assertEquals("b", db.pesos().activoEn(d(15))!!.id)
    }

    @Test fun mismaMedidaElMismoDiaNoCabePeroOtraSi() = runBlocking {
        db.medidas().guardarNueva(medida("a", "cintura", d(15)))
        db.medidas().guardarNueva(medida("b", "pecho", d(15)))
        db.medidas().guardarNueva(medida("e", "cintura", d(14)))
        noCabe { db.medidas().guardarNueva(medida("c", "cintura", d(15))) }
        assertEquals(3, db.medidas().volcar().size)
    }

    @Test fun borrarYRecuperarDejaElRegistroActivo() {
        val p = peso("a", d(15))
        assertEquals(p.copy(updatedAt = 10), p.borrado(9).recuperado(10))
        val m = medida("a", "cintura", d(15))
        assertEquals(m.copy(updatedAt = 10), m.borrado(9).recuperado(10))
    }

    @Test fun fechaYHoraVuelvenIguales() = runBlocking {
        val sinHora = peso("a", d(15)).copy(hora = null)
        val conHora = peso("b", d(14)).copy(hora = LocalTime.of(23, 59))
        db.pesos().guardarNuevo(sinHora)
        db.pesos().guardarNuevo(conHora)
        assertEquals(listOf(sinHora, conHora), db.pesos().activos().first())
    }
}
