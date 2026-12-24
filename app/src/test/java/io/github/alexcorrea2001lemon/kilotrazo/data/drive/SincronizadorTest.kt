package io.github.alexcorrea2001lemon.kilotrazo.data.drive

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.RelojFijo
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaLocal
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiasPrevias
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
import io.github.alexcorrea2001lemon.kilotrazo.data.db.Origen
import io.github.alexcorrea2001lemon.kilotrazo.data.dbPrueba
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DatosPeso
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PesosRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoGuardar
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.Celda
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.Conflicto
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.PesoHoja
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class SincronizadorTest {
    @get:Rule val tmp = TemporaryFolder()
    private val ctx: Application get() = ApplicationProvider.getApplicationContext()
    private val nube = FakeNube()

    /** Un móvil con la app recién instalada. */
    private inner class Movil(n: Int) {
        val reloj = RelojFijo(ms = 1_900_000_000_000L)
        val db: KiloTrazoDb = dbPrueba()
        val dbSync: SyncDb = Room.inMemoryDatabaseBuilder(ctx, SyncDb::class.java).allowMainThreadQueries().build()
        val ajustes = AjustesRepo(PreferenceDataStoreFactory.create { File(tmp.root, "ajustes$n.preferences_pb") })
        val pesos = PesosRepo(db, reloj) {}
        val copia = CopiaLocal(db, ajustes) {}
        val previas = CopiasPrevias(ctx) { ByteArray(32) }
        val drive = Sincronizador(db, dbSync.sync(), reloj, copia, previas, { nube }, {})

        suspend fun poner(dia: Int, gramos: Int, notas: String = "") = (pesos.guardar(DatosPeso(d(dia), null, gramos, notas), sustituir = true) as ResultadoGuardar.Guardado).ids.single()
        suspend fun corregir(id: String, dia: Int, gramos: Int) = assertTrue(pesos.guardar(DatosPeso(d(dia), null, gramos), id) is ResultadoGuardar.Guardado)
        suspend fun lista() = db.pesos().activos().first().sortedBy { it.fecha }.map { "${it.fecha.dayOfMonth}: ${it.gramos}" }
        suspend fun estado() = drive.estado.first()
        suspend fun bien(modo: Modo = Modo.NORMAL) = assertEquals(ResultadoSync.Hecho(0), drive.sincronizar(modo))
        fun pasaUnDia(dias: Int = 1) { reloj.ms += dias * 86_400_000L }
        fun cerrar() { db.close(); dbSync.close() }
    }

    private lateinit var m: Movil
    private val abiertos = ArrayList<Movil>()
    private fun otroMovil() = Movil(abiertos.size).also { abiertos += it }

    @Before fun empezar() { m = otroMovil() }
    @After fun cerrar() { abiertos.forEach { it.cerrar() } }

    private fun fila(dia: Int, kg: String, id: String = "", notas: String = "") = mutableListOf(Celda("$dia/3/2030"), Celda(""), Celda(kg), Celda(notas), Celda(id))
    private fun dias() = nube.filas.map { it[0] to it[2] }

    /** 47542 + el día: así cuentan las hojas los días de marzo de 2030. */
    private fun num(dia: Int) = "${47_542 + dia}"

    @Test fun alConectarSeCreaTodoEnUnaCarpetaNueva() = runBlocking {
        val id = m.poner(14, 79_000); m.poner(3, 80_125, "=1+1")
        assertEquals(ResultadoSync.Hecho(0), m.drive.conectar(null))
        assertEquals(listOf(listOf(num(3), "", "80.125", "=1+1"), listOf(num(14), "", "79", "", id)), nube.filas.map { if (it.last() == id) it else it.dropLast(1) })
        assertEquals(listOf("KiloTrazo", "KiloTrazo", "Copias de seguridad"), nube.archivos.values.filter { it.tipo != TipoArchivo.COPIA }.map { it.nombre })
        assertEquals(listOf("Peso", "Resumen"), nube.hoja.pestanas.map { it.nombre })
        assertTrue(nube.hoja.pestanas[1].filas.single().single().texto.startsWith("=IFERROR(QUERY(Peso!A:C"))
        val e = m.estado()
        assertEquals(listOf("ana@example.com", "KiloTrazo", nube.hoja.id, null, false), listOf(e.cuenta, e.carpeta, e.hoja, e.error, e.pendiente))
        assertEquals("y una copia que se puede abrir", 2, m.copia.leer(nube.copias.single().bytes!!).pesos.size)
    }

    @Test fun enLaCarpetaElegida() = runBlocking {
        m.poner(14, 79_000)
        val salud = nube.crear("Salud", TipoArchivo.CARPETA, null)
        m.drive.conectar(salud)
        assertEquals(salud, nube.hoja.padre); assertEquals("Salud", m.estado().carpeta)
        assertEquals("todo dentro", 1, nube.archivos.values.count { it.padre == null })
        val otra = nube.crear("Otra", TipoArchivo.CARPETA, null)
        val cuantos = nube.archivos.size
        m.drive.conectar(otra)
        assertEquals("cambiar de carpeta mueve lo que hay", otra to cuantos, nube.hoja.padre to nube.archivos.size)
        assertEquals(2, nube.archivos.values.count { it.padre == otra })
    }

    @Test fun siGoogleNoDejaUsarLaCarpetaSeCreaOtraYSeDice() = runBlocking {
        m.poner(14, 79_000)
        nube.prohibidas += "ajena"
        assertEquals(ResultadoSync.Hecho(0), m.drive.conectar("ajena"))
        assertEquals("KiloTrazo", nube.archivos[nube.hoja.padre]!!.nombre)
        assertTrue(m.estado().nota!!.contains("No se ha podido guardar en la carpeta"))
        val antes = nube.hoja.padre
        m.drive.conectar("ajena")
        assertEquals("y al cambiarla, todo sigue donde estaba", antes, nube.hoja.padre)
        assertTrue(m.estado().nota!!.contains("todo sigue donde estaba"))
    }

    @Test fun losCambiosVanEnLosDosSentidos() = runBlocking {
        val a = m.poner(1, 80_000); m.poner(2, 79_000); m.drive.conectar(null)
        m.corregir(a, 1, 81_000); m.poner(4, 78_000)
        nube.aMano { f -> f[2][2] = Celda("79,5"); f += fila(5, "77.4", notas = "desde el ordenador") }
        m.bien()
        assertEquals(listOf("1: 81000", "2: 79500", "4: 78000", "5: 77400"), m.lista())
        assertEquals(setOf("81", "79,5", "77.4", "78"), nube.filas.map { it[2] }.toSet())
        assertTrue("todas con identificador", nube.filas.all { it.size == 5 && it[4].isNotEmpty() })
        assertEquals(Recibido(1, 1, 0, m.estado().recibido!!.cuando), m.estado().recibido)
        val id = m.pesos.enFecha(d(2))!!.id
        assertEquals("queda en su historial", Triple("valor", "79500", Origen.ORDENADOR), m.pesos.cambios(id).first().first().let { Triple(it.campo, it.despues, it.origen) })
        assertEquals("y antes se guardó una copia en el móvil", "sincronizar", m.previas.listar().first().motivo)
    }

    @Test fun sinCambiosNoLeeNiEscribe() = runBlocking {
        m.poner(1, 80_000); m.drive.conectar(null); m.bien(); m.bien()
        nube.llamadas.clear()
        m.bien()
        assertEquals(listOf("archivo"), nube.llamadas)
    }

    @Test fun borrarEnCadaLado() = runBlocking {
        val a = m.poner(1, 80_000); m.poner(2, 79_000); m.poner(3, 78_000); m.drive.conectar(null)
        m.pesos.borrar(a)
        nube.aMano { it.removeAt(2) } // la del día 2
        m.bien()
        assertEquals(listOf("3: 78000"), m.lista()); assertEquals(listOf(num(3) to "78"), dias())
        assertEquals("lo borrado en la hoja está en la papelera", 2, m.db.pesos().borrados().first().size)
    }

    @Test fun elConflictoNoCambiaNadaHastaElegir() = runBlocking {
        val a = m.poner(1, 80_000); m.drive.conectar(null)
        m.corregir(a, 1, 81_000); nube.aMano { it[1][2] = Celda("82") }
        repeat(2) { assertEquals(ResultadoSync.Hecho(1), m.drive.sincronizar()) }
        assertEquals(listOf("1: 81000") to "82", m.lista() to nube.filas.single()[2])
        assertEquals(Conflicto(a, PesoHoja(d(1), null, 81_000), PesoHoja(d(1), null, 82_000)), m.drive.conflictos.first().single())
        assertNull(m.drive.resolver(a, conMovil = true)); m.bien()
        assertEquals(listOf("1: 81000") to "81", m.lista() to nube.filas.single()[2])

        m.corregir(a, 1, 83_000); nube.aMano { it[1][2] = Celda("84") }
        m.drive.sincronizar()
        assertNull(m.drive.resolver(a, conMovil = false)); m.bien()
        assertEquals(listOf("1: 84000") to "84", m.lista() to nube.filas.single()[2])
        assertEquals(0, m.estado().conflictos)
    }

    @Test fun resolverCuandoUnLadoLoBorro() = runBlocking {
        val a = m.poner(1, 80_000); val b = m.poner(2, 79_000); m.poner(3, 78_000); m.drive.conectar(null)
        m.pesos.borrar(a); m.corregir(b, 2, 70_000)
        nube.aMano { it[1][2] = Celda("90"); it.removeAt(2) }
        assertEquals(ResultadoSync.Hecho(2), m.drive.sincronizar())
        assertNull(m.drive.resolver(a, conMovil = false)); assertNull(m.drive.resolver(b, conMovil = false)); m.bien()
        assertEquals("recuperado de la papelera y borrado", listOf("1: 90000", "3: 78000"), m.lista())
        assertEquals(setOf(num(1), num(3)), nube.filas.map { if (it[0] == "1/3/2030") num(1) else it[0] }.toSet())
    }

    @Test fun noSeEligeLaHojaSiEseDiaYaEstaOcupado() = runBlocking {
        val a = m.poner(1, 80_000); m.drive.conectar(null)
        m.corregir(a, 1, 81_000); nube.aMano { it[1][0] = Celda("5/3/2030") }
        m.drive.sincronizar()
        m.poner(5, 70_000)
        assertTrue(m.drive.resolver(a, conMovil = false)!!.contains("ya tiene otro peso"))
        assertEquals(listOf("1: 81000", "5: 70000"), m.lista())
    }

    @Test fun lasFilasQueNoValenSeDicenConSuNumero() = runBlocking {
        m.poner(1, 80_000); m.drive.conectar(null)
        nube.aMano { f -> f += fila(2, "mucho"); f += fila(1, "70") }
        m.bien()
        assertEquals(listOf("Fila 3: el peso «mucho» no se entiende", "Fila 4: ese día ya tiene otro peso"), m.estado().avisos)
        assertEquals(listOf("1: 80000"), m.lista())
        nube.aMano { f -> f.removeAt(3); f[2][2] = Celda("79") }
        m.bien()
        assertEquals(emptyList<String>() to listOf("1: 80000", "2: 79000"), m.estado().avisos to m.lista())
    }

    @Test fun vaciarLaHojaNoVaciaElMovil() = runBlocking {
        for (n in 1..12) m.poner(n, 80_000 - n * 100)
        m.drive.conectar(null)
        val todos = m.lista()
        nube.aMano { f -> repeat(8) { f.removeAt(1) } }
        repeat(2) { assertEquals(ResultadoSync.Pregunta(8), m.drive.sincronizar()) }
        assertEquals(todos to 8, m.lista() to m.estado().faltan)
        m.bien(Modo.REPONER_LOS_QUE_FALTAN)
        assertEquals(todos.size to 0, nube.filas.size to m.estado().faltan)
        nube.aMano { f -> repeat(8) { f.removeAt(1) } }
        m.bien(Modo.BORRAR_LOS_QUE_FALTAN)
        assertEquals("en la papelera", 8, m.db.pesos().borrados().first().size)
        // Con los títulos incluidos, o la pestaña entera, no es una corrección: se vuelve a llenar.
        nube.aMano { it.clear() }; m.bien()
        assertEquals(4 to 4, nube.filas.size to m.lista().size)
        nube.hoja.pestanas.removeAll { it.nombre == "Peso" }; nube.hoja.version++; m.bien()
        assertEquals(4 to 4, nube.filas.size to m.lista().size)
    }

    @Test fun hojaBorradaEnDrive() = runBlocking {
        m.poner(1, 80_000); m.drive.conectar(null); val primera = nube.hoja.id
        nube.hoja.enPapelera = true
        m.bien()
        assertFalse(primera == nube.hoja.id); assertEquals(listOf(num(1) to "80"), dias())
        assertEquals(listOf("1: 80000"), m.lista())
        nube.archivos[nube.hoja.padre]!!.enPapelera = true
        m.poner(2, 79_000); m.bien()
        assertEquals("también con su carpeta", 2, nube.filas.size)
    }

    @Test fun columnasCambiadasNoSeToca() = runBlocking {
        m.poner(1, 80_000); m.drive.conectar(null)
        nube.aMano { f -> f.forEach { it.add(1, Celda("x")) } }
        val antes = nube.filas
        m.poner(2, 79_000)
        val r = m.drive.sincronizar() as ResultadoSync.Fallo
        assertTrue(r.mensaje.contains("Fecha, Hora, Peso (kg), Notas, id")); assertFalse(r.reintentar)
        assertEquals(antes to r.mensaje, nube.filas to m.estado().error)
    }

    @Test fun laHojaSeOrdenaMientrasSeEscribe() = runBlocking {
        val a = m.poner(1, 80_000); val b = m.poner(2, 79_000); m.drive.conectar(null)
        m.corregir(a, 1, 81_000)
        var lecturas = 0
        nube.antes = { if (it == "leer" && ++lecturas == 2) nube.aMano { f -> f.add(f.removeAt(1)) } }
        m.bien()
        assertEquals(mapOf(b to "79", a to "81"), nube.filas.associate { it[4] to it[2] })
        nube.antes = { if (it == "leer") nube.aMano { f -> f.add(f.removeAt(1)) } }
        m.corregir(a, 1, 82_000)
        assertTrue("si no para de moverse, otro día", (m.drive.sincronizar() as ResultadoSync.Fallo).reintentar)
        nube.antes = {}
        m.bien()
        assertEquals(mapOf(b to "79", a to "82"), nube.filas.associate { it[4] to it[2] })
    }

    /** Se corta la conexión en cada una de las llamadas de una sincronización con cambios en los dos lados. */
    @Test fun unCorteEnCualquierPuntoSeRecupera() = runBlocking {
        var corte = 1
        while (true) {
            nube.archivos.clear(); nube.antes = {}
            val x = otroMovil()
            val a = x.poner(1, 80_000); val b = x.poner(2, 79_000); x.poner(3, 78_000); x.drive.conectar(null)
            x.corregir(a, 1, 81_000); x.pesos.borrar(b); x.poner(6, 75_000)
            nube.aMano { f -> f[3][2] = Celda("77"); f += fila(4, "76") }
            x.pasaUnDia()
            var n = 0
            nube.antes = { if (++n == corte) throw IOException("sin red") }
            val r = x.drive.sincronizar()
            if (n < corte) { assertEquals(ResultadoSync.Hecho(0), r); break }
            // Si lo que falla es borrar las copias que sobran, ya se borrarán otro día.
            if (r is ResultadoSync.Hecho) assertEquals("corte $corte", 2, nube.copias.size) else assertTrue("corte $corte: $r", (r as ResultadoSync.Fallo).reintentar && x.estado().pendiente)
            nube.antes = {}
            x.bien()
            assertEquals("corte $corte", listOf("1: 81000", "3: 77000", "4: 76000", "6: 75000"), x.lista())
            assertEquals("corte $corte", 4 to 4, nube.filas.size to nube.filas.map { it[4] }.toSet().size)
            assertEquals(null to false, x.estado().let { it.error to it.pendiente })
            corte++
        }
        assertTrue("$corte", corte > 8)
    }

    /** Estrenar un móvil con la conexión cortándose en cada llamada, y la hoja corregida después de la última copia. */
    @Test fun unCorteAlEstrenarMovilNoCreaConflictosNiDevuelveLoBorrado() = runBlocking {
        var corte = 1
        while (true) {
            nube.archivos.clear(); nube.antes = {}
            val viejo = otroMovil()
            for (n in 1..4) viejo.poner(n, 80_000)
            viejo.drive.conectar(null)
            nube.aMano { f -> f[2][2] = Celda("75"); f.removeAt(1) }
            val nuevo = otroMovil(); var n = 0
            nube.antes = { if (++n == corte) throw IOException("sin red") }
            nuevo.drive.conectar(null)
            nube.antes = {}
            assertEquals("corte $corte", ResultadoSync.Hecho(0), nuevo.drive.conectar(null))
            assertEquals("corte $corte", listOf("2: 75000", "3: 80000", "4: 80000") to 3, nuevo.lista() to nube.filas.size)
            if (n < corte) break
            corte++
        }
        assertTrue("$corte", corte > 6)
    }

    /** Lo que llegó de la hoja y no se pudo terminar no cuenta como un cambio de la persona. */
    @Test fun trasUnCorteLaHojaPuedeSeguirCambiando() = runBlocking {
        val a = m.poner(1, 80_000); m.drive.conectar(null)
        nube.aMano { f -> f[1][2] = Celda("81"); f += fila(5, "70") }
        nube.antes = { if (it == "cambiar") throw IOException("sin red") }
        m.drive.sincronizar(); assertEquals(listOf("1: 81000", "5: 70000"), m.lista())
        nube.antes = {}
        nube.aMano { f -> f[1][2] = Celda("82"); f[2][0] = Celda("6/3/2030") }
        m.bien()
        assertEquals(listOf("1: 82000", "6: 70000") to 2, m.lista() to nube.filas.size); assertEquals(a, nube.filas.first()[4])
    }

    @Test fun dosMovilesConLaMismaHoja() = runBlocking {
        val a = m.poner(1, 80_000); m.drive.conectar(null)
        val b = otroMovil(); val suyo = b.poner(1, 80_000); b.drive.conectar(null)
        assertEquals("comparten el identificador, con su historial", a to "creado", b.pesos.enFecha(d(1))!!.id to b.pesos.cambios(a).first().single().campo)
        assertNull(b.pesos.obtener(suyo))
        m.bien(); b.bien(); assertEquals(a, nube.filas.single()[4])
        m.pesos.borrar(a); m.bien(); b.bien()
        assertEquals("lo que borra uno, se borra en el otro", emptyList<String>() to emptyList<String>(), m.lista() to b.lista())
    }

    @Test fun cambiarElNombreDeLaPestanaNoCreaOtra() = runBlocking {
        m.poner(1, 80_000); m.drive.conectar(null)
        nube.peso.nombre = "Mis pesos"; nube.hoja.version++
        assertTrue((m.drive.sincronizar() as ResultadoSync.Fallo).mensaje.contains("«Mis pesos»")); assertEquals(2, nube.hoja.pestanas.size)
        nube.hoja.pestanas.first().nombre = "peso"; nube.hoja.version++
        assertTrue(m.drive.sincronizar() is ResultadoSync.Fallo)
        nube.hoja.pestanas.first().nombre = "Peso"; nube.hoja.version++
        m.bien(); assertNull(m.estado().error)
    }

    @Test fun recuperarSoloSiHayDatos() = runBlocking {
        val r = m.drive.conectar(null, soloSiHayDatos = true) as ResultadoSync.Fallo
        assertTrue(r.mensaje.contains("ana@example.com")); assertTrue(nube.archivos.isEmpty()); assertFalse(m.estado().conectado)
        m.poner(1, 80_000); m.drive.conectar(null)
        val nuevo = otroMovil()
        assertEquals(ResultadoSync.Hecho(0) to listOf("1: 80000"), nuevo.drive.conectar(null, soloSiHayDatos = true) to nuevo.lista())
    }

    @Test fun moverLaHojaDesdeDriveSeVeEnLaApp() = runBlocking {
        m.poner(1, 80_000); m.drive.conectar(null)
        nube.hoja.padre = nube.crear("Salud", TipoArchivo.CARPETA, null); nube.hoja.version++
        m.bien(); assertEquals("Salud", m.estado().carpeta)
    }

    @Test fun conectarSinRedSePuedeRepetir() = runBlocking {
        m.poner(1, 80_000); m.drive.conectar(null)
        val nuevo = otroMovil()
        var n = 0
        while (true) {
            n++; var k = 0
            nube.antes = { if (++k == n) throw IOException("sin red") }
            if (nuevo.drive.conectar(null) is ResultadoSync.Hecho) break
        }
        assertTrue("$n", n > 5)
        assertEquals(listOf("1: 80000"), nuevo.lista()); assertEquals(1, nube.filas.size)
        assertEquals(1, nube.archivos.values.count { it.tipo == TipoArchivo.HOJA })
    }

    @Test fun permisoRetirado() = runBlocking {
        m.poner(1, 80_000); m.drive.conectar(null)
        nube.antes = { throw NecesitaReconectar() }
        m.poner(2, 79_000)
        assertFalse((m.drive.sincronizar() as ResultadoSync.Fallo).reintentar)
        assertTrue(m.estado().reconectar && m.estado().esperaRespuesta); assertEquals(2, m.lista().size)
        assertFalse("no se insiste sola", convieneAlAbrir(m.estado(), Long.MAX_VALUE))
        nube.antes = {}
        m.drive.conectar(null)
        assertEquals(false to 2, m.estado().reconectar to nube.filas.size)
    }

    @Test fun movilNuevo() = runBlocking {
        m.poner(1, 80_000); val b = m.poner(2, 79_000); m.pesos.borrar(m.poner(9, 60_000)); m.ajustes.altura(17_800)
        m.drive.conectar(null)
        // Después de la última copia, la hoja siguió cambiando.
        nube.aMano { f -> f[2][2] = Celda("79.5"); f += fila(3, "78") }
        val nuevo = otroMovil()
        assertEquals(ResultadoSync.Hecho(0), nuevo.drive.conectar(null))
        assertEquals(listOf("1: 80000", "2: 79500", "3: 78000"), nuevo.lista())
        assertEquals("con su altura, su historial y su papelera", Triple(17_800, true, 1), Triple(nuevo.ajustes.ajustes.first().altura, nuevo.pesos.cambios(b).first().any { it.campo == "creado" }, nuevo.db.pesos().borrados().first().size))
        assertEquals(1, nube.archivos.values.count { it.tipo == TipoArchivo.HOJA })
    }

    @Test fun movilNuevoConLaUltimaCopiaDanadaOSinCopias() = runBlocking {
        m.poner(1, 80_000); m.ajustes.altura(17_800); m.drive.conectar(null)
        m.pasaUnDia(); m.poner(2, 79_000); m.bien()
        assertEquals(2, nube.copias.size)
        nube.copias.last().bytes = byteArrayOf(1, 2, 3)
        val nuevo = otroMovil(); nuevo.drive.conectar(null)
        assertEquals(listOf("1: 80000", "2: 79000") to 17_800, nuevo.lista() to nuevo.ajustes.ajustes.first().altura)
        nube.copias.toList().forEach { nube.archivos.remove(it.id) }
        val otro = otroMovil(); otro.drive.conectar(null)
        assertEquals("solo con la hoja", listOf("1: 80000", "2: 79000"), otro.lista())
    }

    @Test fun movilNuevoSinHojaPeroConCopia() = runBlocking {
        m.poner(1, 80_000); m.poner(2, 79_000); m.drive.conectar(null)
        nube.hoja.enPapelera = true
        val nuevo = otroMovil()
        assertEquals(ResultadoSync.Hecho(0), nuevo.drive.conectar(null))
        assertEquals(2 to 2, nuevo.lista().size to nube.filas.size)
    }

    @Test fun conPesosApuntadosAntesDeConectar() = runBlocking {
        m.poner(1, 80_000); m.poner(2, 79_000); m.drive.conectar(null)
        val nuevo = otroMovil()
        nuevo.poner(1, 80_000); nuevo.poner(2, 70_000); nuevo.poner(3, 78_000)
        assertEquals("solo se pregunta por el que no coincide", ResultadoSync.Hecho(1), nuevo.drive.conectar(null))
        assertEquals(nuevo.pesos.enFecha(d(2))!!.id, nuevo.drive.conflictos.first().single().id)
        assertEquals(listOf("1: 80000", "2: 70000", "3: 78000") to 3, nuevo.lista() to nube.filas.size)
    }

    @Test fun otraCuentaEmpiezaDeCero() = runBlocking {
        m.poner(1, 80_000); m.drive.conectar(null)
        nube.archivos.clear(); nube.cuenta = "otra@example.com"
        assertEquals(ResultadoSync.Hecho(0), m.drive.conectar(null))
        assertEquals(1 to "otra@example.com", nube.filas.size to m.estado().cuenta)
        assertEquals(listOf("1: 80000"), m.lista())
        m.drive.desconectar()
        assertEquals(EstadoDrive() to ResultadoSync.NoConectado, m.estado() to m.drive.sincronizar())
        assertEquals("todo sigue en los dos sitios", 1 to 1, m.lista().size to nube.filas.size)
    }

    @Test fun unaCopiaAlDiaSiHayCambios() = runBlocking {
        m.poner(1, 80_000); m.drive.conectar(null)
        m.poner(2, 79_000); m.bien()
        assertEquals("una al día", 1, nube.copias.size)
        m.pasaUnDia(); m.bien(); assertEquals(2, nube.copias.size)
        m.pasaUnDia(); m.bien(); assertEquals("sin cambios, ninguna", 2, nube.copias.size)
        assertTrue("pero se sabe que sigue valiendo", m.estado().copiaVista!! > m.estado().ultimaCopia!!)
        nube.copias.last().enPapelera = true; m.pasaUnDia(); m.bien(); assertEquals("si se ha borrado, se hace otra", 2, nube.copias.count { !it.enPapelera }); nube.archivos.values.removeAll { it.enPapelera }
        m.pasaUnDia(); m.ajustes.altura(17_800); m.bien(); assertEquals("la altura también cuenta", 3, nube.copias.size)
        m.poner(3, 78_000); assertEquals(ResultadoSync.Hecho(0), m.drive.sincronizar(copiaYa = true)); assertEquals("a mano, siempre; sustituye a la de hoy", 3 to 3, nube.copias.size to m.copia.leer(nube.copias.last().bytes!!).pesos.size)
        repeat(60) { m.pasaUnDia(); m.poner(1, 80_000 + it); m.bien() }
        assertTrue("${nube.copias.size}", nube.copias.size in 9..14)
    }

    @Test fun volverAUnaCopiaDejaLosDosLadosIguales() = runBlocking {
        val a = m.poner(1, 80_000); m.poner(2, 79_000); m.drive.conectar(null)
        val elegida = nube.copias.single().id
        m.pasaUnDia(); m.corregir(a, 1, 70_000); m.poner(5, 60_000)
        nube.aMano { f -> f[2][2] = Celda("65"); f += fila(7, "66") }
        assertEquals(ResultadoSync.Hecho(0), m.drive.volverA(elegida))
        assertEquals(listOf("1: 80000", "2: 79000"), m.lista())
        assertEquals(setOf("80", "79"), nube.filas.map { it[2] }.toSet()); assertEquals(2, nube.filas.size)
        fun cuantos(a: FakeNube.Archivo) = m.copia.leer(a.bytes!!).pesos.count { it.deletedAt == null }
        val otro = otroMovil(); otro.drive.conectar(null); assertEquals("un móvil nuevo recupera cómo ha quedado", listOf("1: 80000", "2: 79000"), otro.lista())
        m.poner(9, 60_000); m.drive.sincronizar(copiaYa = true)
        assertEquals("lo de antes, con las correcciones de la hoja, sigue guardado", 4, cuantos(nube.copias.single { it.nombre.startsWith("KiloTrazo_antes_de_volver") }))
        assertTrue(m.previas.listar().any { it.motivo == "restaurar" })
    }

    @Test fun cuandoSincronizarAlAbrir() {
        val e = EstadoDrive(cuenta = "a", ultima = 1_000_000L)
        assertFalse(convieneAlAbrir(EstadoDrive(), 5)); assertFalse(convieneAlAbrir(e, 1_000_000L + 14 * 60_000L)); assertTrue(convieneAlAbrir(e, 1_000_000L + 15 * 60_000L))
        assertTrue("reloj atrasado", convieneAlAbrir(e, 5)); assertTrue(convieneAlAbrir(e.copy(pendiente = true), 1_000_001L)); assertTrue(convieneAlAbrir(e.copy(ultima = null), 5)); assertNotNull(e)
    }
}
