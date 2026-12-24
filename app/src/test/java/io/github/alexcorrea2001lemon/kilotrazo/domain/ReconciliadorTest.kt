package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.AvisoFila
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.CambioHoja
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.Conflicto
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.FilaHoja
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.PesoHoja
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.Plan
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.reconciliar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class ReconciliadorTest {
    private fun p(dia: Int, kg: Int, notas: String = "") = PesoHoja(LocalDate.of(2030, 1, 1).plusDays(dia.toLong() - 1), null, kg * 1_000, notas)
    private fun f(fila: Int, id: String?, peso: PesoHoja?) = FilaHoja(fila, id, peso, error = if (peso == null) "no se entiende" else null)
    private fun plan(movil: Map<String, PesoHoja>, base: Map<String, PesoHoja>, vararg hoja: FilaHoja, permitir: Boolean = false): Plan {
        var n = 0
        return reconciliar(movil, hoja.toList(), base, permitirBorrado = permitir) { "nuevo${++n}" }
    }
    private val a = p(1, 80); private val b = p(2, 79)

    @Test fun sinCambiosNoHaceNada() {
        val m = mapOf("a" to a, "b" to b)
        assertEquals(Plan(base = m), plan(m, m, f(2, "a", a), f(3, "b", b)))
    }

    @Test fun cambiaSoloUnLado() {
        val base = mapOf("a" to a)
        val a2 = p(1, 81)
        assertEquals(Plan(enHoja = listOf(CambioHoja.Poner(2, "a", a2)), base = mapOf("a" to a2)), plan(mapOf("a" to a2), base, f(2, "a", a)))
        assertEquals(Plan(enMovil = mapOf("a" to a2), base = mapOf("a" to a2)), plan(base, base, f(2, "a", a2)))
        assertEquals(Plan(enHoja = listOf(CambioHoja.Anadir("b", b)), base = mapOf("a" to a, "b" to b)), plan(mapOf("a" to a, "b" to b), base, f(2, "a", a)))
        assertEquals(Plan(enHoja = listOf(CambioHoja.Borrar(2))), plan(emptyMap(), base, f(2, "a", a)))
        assertEquals("borrar en la hoja lo lleva a la papelera", Plan(enMovil = mapOf("a" to null)), plan(base, base))
    }

    @Test fun cambianLosDos() {
        val base = mapOf("a" to a)
        assertEquals("iguales: se enlazan", Plan(base = mapOf("a" to p(1, 81))), plan(mapOf("a" to p(1, 81)), base, f(2, "a", p(1, 81))))
        assertEquals(Plan(conflictos = listOf(Conflicto("a", p(1, 81), p(1, 82))), base = base), plan(mapOf("a" to p(1, 81)), base, f(2, "a", p(1, 82))))
        assertEquals("uno borra y otro edita", Plan(conflictos = listOf(Conflicto("a", null, p(1, 82))), base = base), plan(emptyMap(), base, f(2, "a", p(1, 82))))
        assertEquals("y al revés", Plan(conflictos = listOf(Conflicto("a", p(1, 81), null)), base = base), plan(mapOf("a" to p(1, 81)), base))
        assertEquals("los dos lo borran", Plan(), plan(emptyMap(), base))
    }

    @Test fun filaNueva() {
        assertEquals(Plan(enMovil = mapOf("nuevo1" to a), enHoja = listOf(CambioHoja.Id(2, "nuevo1")), base = mapOf("nuevo1" to a)), plan(emptyMap(), emptyMap(), f(2, null, a)))
        assertEquals("con identificador de otro móvil", Plan(enMovil = mapOf("x" to a), base = mapOf("x" to a)), plan(emptyMap(), emptyMap(), f(2, "x", a)))
        val m = mapOf("a" to a)
        assertEquals("el mismo peso que solo estaba en el móvil", Plan(enHoja = listOf(CambioHoja.Id(2, "a")), base = m), plan(m, emptyMap(), f(2, null, a)))
        assertEquals("si la fila ya es de otro móvil, este adopta su identificador", Plan(renombrar = mapOf("a" to "x"), base = mapOf("x" to a)), plan(m, emptyMap(), f(2, "x", a)))
        assertEquals("también si no coinciden", Plan(renombrar = mapOf("a" to "x"), conflictos = listOf(Conflicto("x", a, p(1, 90)))), plan(m, emptyMap(), f(2, "x", p(1, 90))))
        assertEquals("distinto", Plan(enHoja = listOf(CambioHoja.Id(2, "a")), conflictos = listOf(Conflicto("a", a, p(1, 90)))), plan(m, emptyMap(), f(2, null, p(1, 90))))
    }

    @Test fun borrarUnaFilaYEscribirLaOtraVezEsCorregirla() {
        val m = mapOf("a" to a)
        assertEquals(Plan(enMovil = mapOf("a" to p(1, 90)), enHoja = listOf(CambioHoja.Id(2, "a")), base = mapOf("a" to p(1, 90))), plan(m, m, f(2, null, p(1, 90))))
        assertEquals(Plan(enHoja = listOf(CambioHoja.Id(2, "a")), base = m), plan(m, m, f(2, null, a)))
    }

    @Test fun dosFilasParaElMismoDia() {
        val m = mapOf("a" to a)
        assertEquals("se queda la enlazada", Plan(base = m, avisos = listOf(AvisoFila(3, "ese día ya tiene otro peso"))), plan(m, m, f(2, "a", a), f(3, null, p(1, 90))))
        assertEquals("aunque también haya cambiado", mapOf<String, PesoHoja?>("a" to p(1, 81)), plan(m, m, f(3, "a", p(1, 81)), f(2, null, p(1, 90))).enMovil)
        val dosNuevas = plan(emptyMap(), emptyMap(), f(2, null, a), f(3, null, p(1, 90)))
        assertEquals("ninguna", Plan(avisos = listOf(AvisoFila(2, "hay dos filas nuevas para ese día"), AvisoFila(3, "hay dos filas nuevas para ese día"))), dosNuevas)
        assertEquals("copiar y pegar una fila copia también su identificador", listOf(AvisoFila(3, "ese día ya tiene otro peso")), plan(m, m, f(2, "a", a), f(3, "a", p(1, 90))).avisos)
        val copiada = plan(m, m, f(2, "a", p(5, 70)), f(3, "a", a))
        assertEquals("la original es la que no ha cambiado", mapOf<String, PesoHoja?>("nuevo1" to p(5, 70)), copiada.enMovil)
        assertEquals(listOf(CambioHoja.Id(2, "nuevo1")), copiada.enHoja)
    }

    @Test fun moverUnaFilaAUnDiaOcupadoNoSeAplica() {
        val m = mapOf("a" to a, "b" to b)
        val r = plan(m, m, f(2, "a", p(2, 80)), f(3, "b", b))
        assertEquals(Plan(base = m, avisos = listOf(AvisoFila(2, "ese día ya tiene otro peso"))), r)
        // Quien se mudaba al día que iba a quedar libre tampoco puede.
        val c = p(3, 70)
        val r2 = plan(m + ("c" to c), m + ("c" to c), f(2, "a", p(2, 80)), f(3, "b", b), f(4, "c", p(1, 70)))
        assertEquals(emptyMap<String, PesoHoja?>(), r2.enMovil)
        assertEquals(listOf(2, 4), r2.avisos.map { it.fila })
    }

    @Test fun intercambiarFechas() {
        val m = mapOf("a" to a, "b" to b)
        val cambiados = mapOf("a" to p(2, 80), "b" to p(1, 79))
        assertEquals(Plan(enMovil = cambiados, base = cambiados), plan(m, m, f(2, "a", p(2, 80)), f(3, "b", p(1, 79))))
        val r = plan(cambiados, m, f(2, "a", a), f(3, "b", b))
        assertEquals(cambiados, r.base); assertEquals(emptyMap<String, PesoHoja?>(), r.enMovil)
    }

    @Test fun filasNoValidas() {
        val m = mapOf("a" to a)
        assertEquals("no borra nada", Plan(base = m, avisos = listOf(AvisoFila(2, "no se entiende"), AvisoFila(5, "no se entiende"))), plan(m, m, f(2, "a", null), f(5, null, null)))
    }

    @Test fun borrarLasCeldasEsBorrarElPeso() {
        val m = mapOf("a" to a, "b" to b)
        val vacia = FilaHoja(2, "a", vacia = true)
        assertEquals(Plan(enMovil = mapOf("a" to null), enHoja = listOf(CambioHoja.Borrar(2)), base = mapOf("b" to b)), plan(m, m, vacia, f(3, "b", b)))
        val conLosDos = plan(m + ("a" to p(1, 90)), m, vacia, f(3, "b", b))
        assertEquals(listOf(Conflicto("a", p(1, 90), null)), conLosDos.conflictos)
        assertEquals("si gana el móvil, se rellena la misma fila", listOf(CambioHoja.Poner(2, "a", a)), plan(m, mapOf("b" to b), vacia, f(3, "b", b)).enHoja)
    }

    @Test fun siFaltaMediaHojaSePregunta() {
        val m = (1..12).associate { "$it" to p(it, 80) }
        fun hoja(ids: IntRange) = ids.map { f(it + 1, "$it", p(it, 80)) }.toTypedArray()
        assertEquals(Plan(base = m, faltan = 7), plan(m, m, *hoja(8..12)))
        assertEquals(12, plan(m, m).faltan)
        assertEquals("la mitad justa, no", 6, plan(m, m, *hoja(7..12)).enMovil.size)
        assertEquals("con permiso", 7, plan(m, m, *hoja(8..12), permitir = true).enMovil.size)
        val tres = m.filterKeys { it.toInt() <= 3 }
        assertEquals("todos, aunque sean pocos", 3, plan(tres, tres).faltan)
        assertEquals("dos sí se borran", 0, plan(tres, tres, f(2, "1", p(1, 80))).faltan)
    }

    @Test fun lasAltasVanPorFechaYLosBorradosDeAbajoArriba() {
        val m = mapOf("z" to p(9, 80), "y" to p(3, 80))
        val base = mapOf("a" to a, "b" to b)
        assertEquals(
            listOf(CambioHoja.Anadir("y", p(3, 80)), CambioHoja.Anadir("z", p(9, 80)), CambioHoja.Borrar(3), CambioHoja.Borrar(2)),
            plan(m, base, f(2, "a", a), f(3, "b", b)).enHoja,
        )
    }

    // ---- Al azar

    /** Un móvil y la hoja, que puede compartir con otro. En la hoja, null es una fila que no se entiende. */
    private class Mundo(val r: Random, val hoja: ArrayList<Pair<String?, PesoHoja?>> = ArrayList(), val nombre: String = "i") {
        val movil = HashMap<String, PesoHoja>()
        val papelera = HashSet<String>()
        val base = HashMap<String, PesoHoja>()
        var n = 0
        fun id() = "$nombre${++n}"
        fun peso() = PesoHoja(LocalDate.of(2030, 1, 1).plusDays(r.nextLong(8)), null, r.nextInt(70, 75) * 1_000)

        fun tocarMovil() {
            val libre = peso().takeIf { x -> movil.values.none { it.fecha == x.fecha } }
            when (r.nextInt(5)) {
                0, 1 -> if (libre != null) movil[id()] = libre
                2 -> movil.keys.randomOrNull(r)?.let { k -> movil[k] = libre ?: movil.getValue(k).copy(gramos = 71_000) }
                3 -> movil.keys.randomOrNull(r)?.let { movil.remove(it); papelera += it }
                else -> if (movil.size > 1) { val (x, y) = movil.keys.shuffled(r); val fx = movil.getValue(x).fecha; movil[x] = movil.getValue(x).copy(fecha = movil.getValue(y).fecha); movil[y] = movil.getValue(y).copy(fecha = fx) }
            }
        }

        fun tocarHoja() {
            val i = if (hoja.isEmpty()) -1 else r.nextInt(hoja.size)
            when (r.nextInt(9)) {
                0, 1 -> hoja.add(r.nextInt(hoja.size + 1), null to peso())
                2, 3 -> if (i >= 0) hoja[i] = hoja[i].first to peso()
                4 -> if (i >= 0) hoja.removeAt(i)
                5 -> hoja.shuffle(r)
                6 -> if (i >= 0) hoja += hoja[i]
                7 -> if (i >= 0) hoja[i] = hoja[i].first to null
                else -> if (hoja.size > 1) { val j = r.nextInt(hoja.size); val a = hoja[i]; hoja[i] = a.first to hoja[j].second; hoja[j] = hoja[j].first to a.second }
            }
        }

        /** [hasta]: 0 se corta tras cambiar el móvil; 1, tras escribir en la hoja; 2 termina. */
        fun sincronizar(hasta: Int = 2): Plan {
            val antes = movil.toMap()
            val plan = reconciliar(movil, hoja.mapIndexed { i, (id, p) -> FilaHoja(i + 2, id, p, error = if (p == null) "mal" else null) }, base, permitirBorrado = true) { id() }
            for ((de, a) in plan.renombrar) { assertTrue(a !in movil); if (papelera.remove(a)) papelera += de; movil[a] = movil.remove(de)!!; base.remove(de) }
            // Lo que ya se ha aplicado en el móvil queda apuntado aunque se corte después.
            for ((id, p) in plan.enMovil) if (p == null) { movil.remove(id); papelera += id; base.remove(id) } else { movil[id] = p; base[id] = p }
            assertEquals("un peso por día", movil.size, movil.values.map { it.fecha }.toSet().size)
            for (id in antes.keys - movil.keys - plan.renombrar.keys) assertTrue("nada desaparece del móvil si su fila sigue ahí", hoja.none { it.first == id && it.second != null })
            if (hasta == 0) return plan
            for (c in plan.enHoja) when (c) {
                is CambioHoja.Poner -> hoja[c.fila - 2] = c.id to c.peso
                is CambioHoja.Id -> hoja[c.fila - 2] = c.id to hoja[c.fila - 2].second
                is CambioHoja.Anadir -> hoja += c.id to c.peso
                is CambioHoja.Borrar -> hoja.removeAt(c.fila - 2)
            }
            if (hasta == 1) return plan
            base.clear(); base.putAll(plan.base)
            return plan
        }

        fun resolver(c: Conflicto) {
            val cabe = c.hoja == null || movil.none { (k, v) -> k != c.id && v.fecha == c.hoja.fecha }
            if (r.nextBoolean() && cabe) { if (c.hoja == null) { movil.remove(c.id); papelera += c.id } else movil[c.id] = c.hoja }
            if (c.hoja == null) base.remove(c.id) else base[c.id] = c.hoja
        }
    }

    @Test fun tresMilHistoriasAlAzarTerminanIgualesEnLosDosLados() {
        for (semilla in 1..3_000) {
            val m = Mundo(Random(semilla))
            try {
                repeat(6) {
                    repeat(m.r.nextInt(4)) { m.tocarMovil() }
                    repeat(m.r.nextInt(4)) { m.tocarHoja() }
                    m.sincronizar(m.r.nextInt(3))
                }
                var vueltas = 0
                while (true) {
                    assertTrue("no termina", ++vueltas < 40)
                    val plan = m.sincronizar()
                    val movil = m.movil.toMap(); val hoja = m.hoja.toList(); val base = m.base.toMap()
                    val otra = m.sincronizar()
                    assertEquals("repetir no cambia nada", Triple(movil, hoja, base), Triple(m.movil.toMap(), m.hoja.toList(), m.base.toMap()))
                    // Entre dos filas idénticas da igual de cuál se avise.
                    assertEquals(plan.conflictos.toSet() to plan.avisos.size, otra.conflictos.toSet() to otra.avisos.size)
                    if (otra.conflictos.isEmpty() && otra.avisos.isEmpty()) break
                    // La persona elige en los conflictos y corrige las filas señaladas.
                    otra.conflictos.forEach(m::resolver)
                    otra.avisos.map { it.fila - 2 }.sortedDescending().forEach { m.hoja.removeAt(it) }
                }
                assertEquals(m.movil.toMap(), m.hoja.associate { it.first to it.second })
                assertEquals(m.movil.size, m.hoja.size)
                assertEquals(m.movil.toMap(), m.base.toMap())
            } catch (e: AssertionError) { throw AssertionError("historia $semilla: ${e.message}") }
        }
    }

    /** Nadie toca lo que ha llegado de la hoja, pero la conexión se cortó antes de terminar y la hoja siguió cambiando. */
    @Test fun trasUnCorteLaHojaPuedeSeguirCambiando() {
        val m = Mundo(Random(1))
        m.hoja += null to a; m.sincronizar()
        val id = m.movil.keys.single()
        m.hoja[0] = id to p(1, 81); m.sincronizar(hasta = 0)
        m.hoja[0] = id to p(1, 82)
        assertEquals(emptyList<Conflicto>(), m.sincronizar().conflictos); assertEquals(listOf(p(1, 82)), m.movil.values.toList())
        m.hoja += null to p(5, 70); m.sincronizar(hasta = 0)
        m.hoja[1] = null to p(6, 70); m.sincronizar()
        assertEquals("corregir la fecha no deja los dos días", listOf(p(1, 82), p(6, 70)), m.movil.values.sortedBy { it.fecha })
        assertEquals(2, m.hoja.size)
    }

    @Test fun dosMovilesConLaMismaHojaAcabanIguales() {
        for (semilla in 1..3_000) {
            val r = Random(semilla)
            val hoja = ArrayList<Pair<String?, PesoHoja?>>()
            val ms = listOf(Mundo(r, hoja, "a"), Mundo(r, hoja, "b"))
            try {
                repeat(6) {
                    for (m in ms) { repeat(r.nextInt(3)) { m.tocarMovil() }; if (r.nextInt(3) == 0) m.tocarHoja(); if (r.nextBoolean()) m.sincronizar(r.nextInt(3)) }
                }
                var vueltas = 0
                while (true) {
                    assertTrue("no termina", ++vueltas < 60)
                    ms.forEach { it.sincronizar() }; ms.forEach { it.sincronizar() }
                    val antes = hoja.toList() to ms.map { it.movil.toMap() }
                    val planes = ms.map { it.sincronizar() }
                    assertEquals("no se pelean por la misma fila", antes, hoja.toList() to ms.map { it.movil.toMap() })
                    if (planes.all { it.conflictos.isEmpty() && it.avisos.isEmpty() }) break
                    val m = planes.indexOfFirst { it.conflictos.isNotEmpty() }
                    if (m >= 0) ms[m].resolver(planes[m].conflictos.first()) else hoja.removeAt(planes.first { it.avisos.isNotEmpty() }.avisos.last().fila - 2)
                }
                for (m in ms) assertEquals(m.movil.toMap(), hoja.associate { it.first to it.second })
            } catch (e: AssertionError) { throw AssertionError("historia $semilla: ${e.message}") }
        }
    }
}
