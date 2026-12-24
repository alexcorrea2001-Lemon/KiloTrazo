package io.github.alexcorrea2001lemon.kilotrazo.domain.sync

/** Lo que hay que escribir en la hoja, en este orden: primero lo que no mueve filas y al final los borrados, de abajo arriba. */
sealed interface CambioHoja {
    data class Poner(val fila: Int, val id: String, val peso: PesoHoja) : CambioHoja
    /** Solo el identificador oculto. */
    data class Id(val fila: Int, val id: String) : CambioHoja
    data class Anadir(val id: String, val peso: PesoHoja) : CambioHoja
    data class Borrar(val fila: Int) : CambioHoja
}

/** Los dos lados han cambiado de forma distinta. null = borrado en ese lado. */
data class Conflicto(val id: String, val movil: PesoHoja?, val hoja: PesoHoja?)

/** Una fila que no se ha podido tener en cuenta y por qué. */
data class AvisoFila(val fila: Int, val motivo: String)

data class Plan(
    /** Lo que cambia en el móvil; null = a la papelera. */
    val enMovil: Map<String, PesoHoja?> = emptyMap(),
    /** Antes de nada, registros del móvil que toman el identificador que ya tenía su fila (la creó otro móvil). Si lo tenía otro de la papelera, se lo cambian. */
    val renombrar: Map<String, String> = emptyMap(),
    val enHoja: List<CambioHoja> = emptyList(),
    val conflictos: List<Conflicto> = emptyList(),
    val avisos: List<AvisoFila> = emptyList(),
    /** Cómo quedan los dos lados al terminar: con esto se comparará la próxima vez. */
    val base: Map<String, PesoHoja> = emptyMap(),
    /** Más de cero: en la hoja faltan tantos pesos que hay que preguntar antes de borrar nada. No trae ningún cambio. */
    val faltan: Int = 0,
)

private enum class Paso { IGUAL, SUBIR, BAJAR, CONFLICTO, QUIETO }

/** Un registro visto desde los tres sitios. [fila]: la suya en la hoja, aunque tenga las celdas borradas. */
private class Caso(val id: String?, val movil: PesoHoja?, var hoja: PesoHoja?, val base: PesoHoja?, var fila: Int?) {
    /** El que tenía su fila, si no era el suyo. */
    var adoptado: String? = null
    /** Hay que escribir su identificador en la fila. */
    var enlazar = id == null
    var paso = decidir()
    val desconocido get() = movil == null && base == null

    fun decidir() = when {
        movil == hoja -> Paso.IGUAL
        hoja == base -> Paso.SUBIR
        movil == base -> Paso.BAJAR
        else -> Paso.CONFLICTO
    }

    /** Cómo quedará en el móvil. */
    val queda get() = if (paso == Paso.BAJAR) hoja else movil

    /** Esa fila es la suya. Si ya tenía identificador, se respeta: si no, dos móviles se lo quitarían uno a otro sin parar. */
    fun tomarFila(de: Caso) {
        hoja = de.hoja; fila = de.fila; paso = decidir()
        if (de.id != null) adoptado = de.id else enlazar = true
    }
}

private const val POCOS = 10
private const val MINIMO_PARA_PREGUNTAR = 3
private const val DIA_OCUPADO = "ese día ya tiene otro peso"
private const val DOS_NUEVAS = "hay dos filas nuevas para ese día"

/**
 * Compara tres versiones de cada peso (la del móvil, la de la hoja y la [base]: cómo estaban ambas la última vez) y decide qué cambiar
 * en cada lado. No toca nada: devuelve un plan.
 *
 * El móvil solo admite un peso por día. Si lo que llega de la hoja no cabe, esa fila se deja como está y se avisa.
 */
fun reconciliar(movil: Map<String, PesoHoja>, hoja: List<FilaHoja>, base: Map<String, PesoHoja>, permitirBorrado: Boolean = false, nuevoId: () -> String): Plan {
    val avisos = ArrayList<AvisoFila>()
    val borrarFilas = ArrayList<Int>()
    val casos = LinkedHashMap<String, Caso>()
    val sueltas = ArrayList<Caso>()

    val porId = hoja.groupBy { it.id }
    porId[null].orEmpty().forEach { if (it.peso == null) avisos += AvisoFila(it.fila, it.error.orEmpty()) else sueltas += Caso(null, null, it.peso, null, it.fila) }
    val filas = HashMap<String, FilaHoja>()
    for ((id, iguales) in porId) {
        if (id == null) continue
        // Copiar y pegar una fila repite su identificador oculto: la original es la que sigue como estaba.
        val original = iguales.firstOrNull { it.peso != null && it.peso == base[id] } ?: iguales.firstOrNull { it.peso != null } ?: iguales.firstOrNull { it.error != null } ?: iguales.first()
        filas[id] = original
        for (f in iguales) if (f !== original) when {
            f.peso != null -> sueltas += Caso(null, null, f.peso, null, f.fila)
            f.vacia -> borrarFilas += f.fila
            else -> avisos += AvisoFila(f.fila, f.error.orEmpty())
        }
    }
    for (id in LinkedHashSet(movil.keys) + filas.keys + base.keys) {
        val f = filas[id]
        val c = Caso(id, movil[id], f?.peso, base[id], f?.fila)
        if (f?.error != null) { c.paso = Paso.QUIETO; avisos += AvisoFila(f.fila, f.error) }
        casos[id] = c
    }

    // Una fila borrada y vuelta a escribir para el mismo día es el mismo peso, corregido.
    val nuevas = (sueltas + casos.values.filter { it.desconocido && it.paso == Paso.BAJAR }).groupBy { it.hoja!!.fecha }
    for ((fecha, candidatas) in nuevas) {
        val viejo = casos.values.firstOrNull { it.fila == null && it.paso == Paso.BAJAR && it.hoja == null && it.movil?.fecha == fecha } ?: continue
        if (candidatas.size == 1) { viejo.tomarFila(candidatas.single()); quitar(candidatas.single(), casos, sueltas) }
    }

    // Quien no cabe se queda quieto; eso puede volver a ocupar el día del que se iba, así que se repite hasta que todos caben.
    while (true) {
        val choque = (casos.values + sueltas).filter { it.queda != null }.groupBy { it.queda!!.fecha }.values.firstOrNull { it.size > 1 } ?: break
        val bajan = choque.filter { it.paso == Paso.BAJAR }
        val dueno = choque.firstOrNull { it.paso != Paso.BAJAR }
        val unica = bajan.singleOrNull()
        if (dueno != null && dueno.fila == null && unica != null && unica.desconocido) {
            // El móvil y la hoja han apuntado por su cuenta el mismo día.
            dueno.tomarFila(unica)
            quitar(unica, casos, sueltas)
            continue
        }
        val gana = if (dueno != null) null else bajan.singleOrNull { it.base?.fecha == it.hoja!!.fecha } ?: bajan.singleOrNull { !it.desconocido }
        for (c in bajan) if (c !== gana) {
            avisos += AvisoFila(c.fila!!, if (dueno == null && gana == null) DOS_NUEVAS else DIA_OCUPADO)
            if (c.desconocido) quitar(c, casos, sueltas) else c.paso = Paso.QUIETO
        }
    }

    val faltan = casos.values.count { it.paso == Paso.BAJAR && it.hoja == null }
    if (!permitirBorrado && faltan >= MINIMO_PARA_PREGUNTAR && (faltan == base.size || (base.size > POCOS && faltan * 2 > base.size))) return Plan(base = base, faltan = faltan)

    val enMovil = LinkedHashMap<String, PesoHoja?>()
    val renombrar = LinkedHashMap<String, String>()
    val cambios = ArrayList<CambioHoja>()
    val altas = ArrayList<CambioHoja.Anadir>()
    val conflictos = ArrayList<Conflicto>()
    val nuevaBase = LinkedHashMap<String, PesoHoja>()
    for (c in casos.values + sueltas) {
        val id = c.adoptado ?: c.id ?: nuevoId()
        if (c.adoptado != null) renombrar[c.id!!] = id
        val fila = c.fila
        if (c.enlazar && fila != null && c.paso != Paso.SUBIR) cambios += CambioHoja.Id(fila, id)
        when (c.paso) {
            Paso.IGUAL -> if (c.movil != null) nuevaBase[id] = c.movil else fila?.let(borrarFilas::add)
            Paso.SUBIR -> when {
                c.movil == null -> fila?.let(borrarFilas::add)
                else -> { if (fila == null) altas += CambioHoja.Anadir(id, c.movil) else cambios += CambioHoja.Poner(fila, id, c.movil); nuevaBase[id] = c.movil }
            }
            Paso.BAJAR -> { enMovil[id] = c.hoja; c.hoja?.let { nuevaBase[id] = it } ?: fila?.let(borrarFilas::add) }
            Paso.CONFLICTO -> { conflictos += Conflicto(id, c.movil, c.hoja); c.base?.let { nuevaBase[id] = it } }
            Paso.QUIETO -> c.base?.let { nuevaBase[id] = it }
        }
    }
    // Los números de fila que verá la persona, cuando ya no estén las que se borran.
    val alFinal = avisos.map { a -> a.copy(fila = a.fila - borrarFilas.count { it < a.fila }) }.sortedBy { it.fila }
    return Plan(enMovil, renombrar, cambios + altas.sortedBy { it.peso.fecha } + borrarFilas.sortedDescending().map { CambioHoja.Borrar(it) }, conflictos, alFinal, nuevaBase)
}

private fun quitar(c: Caso, casos: MutableMap<String, Caso>, sueltas: MutableList<Caso>) { if (c.id == null) sueltas.remove(c) else casos.remove(c.id) }
