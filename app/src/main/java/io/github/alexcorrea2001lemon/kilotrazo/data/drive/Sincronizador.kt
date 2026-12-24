package io.github.alexcorrea2001lemon.kilotrazo.data.drive

import io.github.alexcorrea2001lemon.kilotrazo.data.copia.Copia
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaInvalida
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaLocal
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiasPrevias
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.AvisoCambios
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.AvisoFila
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.Conflicto
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.PesoHoja
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.Plan
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.TITULOS
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.cabeceraValida
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.copiasQueSobran
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.esAntesDeVolver
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.fechaDeCopia
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.leerFilas
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.nombreCopia
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.pesoHoja
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.reconciliar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ResultadoSync {
    data object NoConectado : ResultadoSync
    data class Hecho(val conflictos: Int = 0) : ResultadoSync
    /** Faltan tantos pesos en la hoja que no se ha tocado nada: decide la persona. */
    data class Pregunta(val faltan: Int) : ResultadoSync
    data class Fallo(val mensaje: String, val reintentar: Boolean) : ResultadoSync
}

/** Qué hacer con los pesos que faltan en la hoja o que no coinciden. */
enum class Modo { NORMAL, BORRAR_LOS_QUE_FALTAN, REPONER_LOS_QUE_FALTAN, MANDA_EL_MOVIL }

/** Algo que la persona tiene que arreglar en la hoja. */
private class HojaCambiada(mensaje: String) : Exception(mensaje)

/**
 * Mantiene iguales los pesos del móvil y los de la hoja de Google, y guarda las copias en Drive.
 *
 * El orden importa: primero cambia el móvil, luego la hoja (de una vez) y solo entonces se apunta cómo han quedado. Si se corta en
 * cualquier punto, la próxima vez se ve lo que falta y se termina, sin repetir ni perder nada.
 */
@Singleton
class Sincronizador @Inject constructor(
    db: KiloTrazoDb,
    private val sync: SyncDao,
    private val reloj: Reloj,
    private val copia: CopiaLocal,
    private val copiasPrevias: CopiasPrevias,
    private val nubes: AbrirNube,
    private val aviso: AvisoCambios,
) {
    private val pesos = PesosSync(db, reloj)
    private val turno = Mutex()
    private val ocupado = MutableStateFlow(false)

    val estado: Flow<EstadoDrive> = combine(sync.meta, sync.conflictos(), ocupado) { m, c, o -> estadoDrive(m, c.size, o) }
    val conflictos: Flow<List<Conflicto>> = sync.conflictos()

    suspend fun sincronizar(modo: Modo = Modo.NORMAL, copiaYa: Boolean = false): ResultadoSync = trabajar { n -> alDia(n, modo).also { if (it is ResultadoSync.Hecho) guardarCopia(n, copiaYa) } }

    /**
     * Tras dar permiso. Si esa cuenta ya tenía datos de la app y en este móvil no se ha apuntado nada, se recupera la última copia.
     * [carpeta]: la elegida; null para usar la que hubiera o crear una. Con [soloSiHayDatos], si en esa cuenta no hay nada, no se crea nada.
     */
    suspend fun conectar(carpeta: String?, soloSiHayDatos: Boolean = false): ResultadoSync = trabajar(sinCuenta = true) { n ->
        val correo = n.correo() ?: throw IOException("Google no ha dicho de quién es la cuenta.")
        if (soloSiHayDatos && n.propios(TipoArchivo.HOJA).isEmpty() && n.propios(TipoArchivo.COPIA).isEmpty()) return@trabajar ResultadoSync.Fallo("En la cuenta $correo no hay datos de KiloTrazo. Si los guardaste con otra, vuelve a intentarlo y elígela.", false)
        if (sync.meta(Meta.CUENTA) != correo) sync.olvidar()
        sync.meta(Meta.CUENTA, correo)
        sync.meta(Meta.RECONECTAR, null)
        if (carpeta != null) elegirCarpeta(n, carpeta)
        alDia(n, Modo.NORMAL).also { if (it is ResultadoSync.Hecho) guardarCopia(n, ya = false) }
    }

    /** Los datos del móvil y los de Drive se quedan como están. */
    suspend fun desconectar() = turno.withLock { sync.olvidar() }

    /** Se guarda una versión de un peso en el que no coincidían. Devuelve por qué no se puede, o null si está hecho. */
    suspend fun resolver(id: String, conMovil: Boolean): String? = turno.withLock {
        val c = sync.conflicto(id) ?: return null
        val movil = pesos.actuales()
        if (movil[id] != c.movil) return "Ese peso ha cambiado mientras tanto. Vuelve a guardar en Drive para verlo como está ahora."
        if (!conMovil) {
            val h = c.hoja
            if (h != null && movil.any { (otro, p) -> otro != id && p.fecha == h.fecha }) return "En el móvil ese día ya tiene otro peso. Quédate con el del móvil o borra antes el otro."
            if (!pesos.aplicar(mapOf(id to h), movil)) return "Ese peso ha cambiado mientras tanto. Inténtalo otra vez."
        }
        sync.resuelto(c)
        aviso.cambio() // para que llegue a la hoja aunque se cierre la app
        null
    }

    suspend fun notaLeida() = sync.meta(Meta.NOTA, null)
    suspend fun soloWifi(v: Boolean) = sync.meta(Meta.SOLO_WIFI, if (v) "1" else null)

    // ---- Copias

    /** Las guardadas en Drive, de la más reciente a la más antigua. */
    suspend fun copias(): List<Pair<ArchivoDrive, LocalDateTime>> = withContext(Dispatchers.Default) {
        val cuenta = sync.meta(Meta.CUENTA) ?: return@withContext emptyList()
        nubes.de(cuenta).propios(TipoArchivo.COPIA).mapNotNull { a -> fechaDeCopia(a.nombre)?.let { a to it } }.sortedByDescending { it.second }
    }

    /** El móvil y la hoja quedan como en esa copia. Antes se guarda lo que hay, aquí y en Drive. */
    suspend fun volverA(archivo: String): ResultadoSync = trabajar { n ->
        val elegida = copia.leer(n.descargar(archivo))
        // Lo que se haya corregido en la hoja y aún no esté en el móvil también tiene que quedar en la copia de ahora.
        val antes = alDia(n, Modo.NORMAL)
        if (antes !is ResultadoSync.Hecho) return@trabajar antes
        guardarCopia(n, ya = true, antesDeVolver = true)
        guardarPrevia("restaurar")
        copia.restaurar(elegida)
        alDia(n, Modo.MANDA_EL_MOVIL).also { if (it is ResultadoSync.Hecho) guardarCopia(n, ya = true) }
    }

    private fun guardarPrevia(motivo: String, bytes: ByteArray, ahora: Long) = copiasPrevias.guardar(motivo, ahora, bytes)
    private suspend fun guardarPrevia(motivo: String) { val ahora = reloj.ahoraMs(); guardarPrevia(motivo, copia.exportar(ahora), ahora) }

    /** Una al día y solo si ha cambiado algo; con [ya], también si hoy ya hay otra. */
    private suspend fun guardarCopia(n: Nube, ya: Boolean, antesDeVolver: Boolean = false) {
        if (pesos.nuncaUsado()) return
        val ahora = reloj.ahoraMs()
        if (!ya && sync.meta(Meta.COPIA_VISTA)?.toLongOrNull()?.let { momento(it).toLocalDate() } == momento(ahora).toLocalDate()) return
        val bytes = copia.exportar(ahora)
        val huella = huella(copia.leer(bytes).copy(creada = 0).toString())
        // La de otro día sigue valiendo si no ha cambiado nada y sigue ahí.
        if (!antesDeVolver && huella == sync.meta(Meta.HUELLA_COPIA) && sync.meta(Meta.COPIA)?.let { n.archivo(it) } != null) { sync.meta(Meta.COPIA_VISTA, ahora.toString()); return }
        val id = n.crear(nombreCopia(momento(ahora), antesDeVolver), TipoArchivo.COPIA, carpetaCopias(n), bytes)
        // Una copia que no se puede leer no sirve, y no debe hacer que se borren las buenas.
        if (!n.descargar(id).contentEquals(bytes)) { runCatching { n.borrar(id) }; throw IOException("La copia no ha llegado bien a Drive.") }
        if (!antesDeVolver) mapOf(Meta.ULTIMA_COPIA to ahora.toString(), Meta.COPIA_VISTA to ahora.toString(), Meta.COPIA to id, Meta.HUELLA_COPIA to huella).forEach { (c, v) -> sync.meta(c, v) }
        try {
            copiasQueSobran(n.propios(TipoArchivo.COPIA)) { it.nombre }.forEach { n.borrar(it.id) }
        } catch (e: IOException) {
            // Ya se borrarán otro día.
        }
    }

    private fun huella(texto: String) = MessageDigest.getInstance("SHA-256").digest(texto.toByteArray()).joinToString("") { "%02x".format(it) }
    private fun momento(ms: Long): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault())

    /** En un móvil recién estrenado, la última copia; si estuviera dañada, vale la anterior. */
    private suspend fun ultimaQueSeAbre(n: Nube): Copia? {
        // Las de antes de volver a otra, solo si no hay más: lo último que se quiso es la otra.
        for (a in n.propios(TipoArchivo.COPIA).sortedBy { esAntesDeVolver(it.nombre) }) try { return copia.leer(n.descargar(a.id)) } catch (e: CopiaInvalida) { continue }
        return null
    }

    private fun Copia.activos() = pesos.filter { it.deletedAt == null }.associate { p -> p.id to pesoHoja(LocalDate.ofEpochDay(p.fecha), p.hora?.let { LocalTime.of(it / 60, it % 60) }, p.gramos, p.notas) }

    // ---- Carpetas y hoja

    private suspend fun elegirCarpeta(n: Nube, carpeta: String) {
        val nombre = n.archivo(carpeta)?.nombre
        val propios = n.propios(TipoArchivo.HOJA).take(1) + n.propios(TipoArchivo.COPIAS)
        try {
            propios.forEach { n.mover(it.id, it.padre, carpeta) }
        } catch (e: ErrorDrive) {
            if (!noDeja(e)) throw e
            sync.meta(Meta.NOTA, "Google no ha dejado guardar en la carpeta elegida, así que todo sigue donde estaba. Desde Drive puedes mover la hoja y las copias a donde quieras: la app las seguirá encontrando.")
            return
        }
        sync.meta(Meta.CARPETA, carpeta)
        sync.meta(Meta.CARPETA_NOMBRE, nombre)
        sync.meta(Meta.NOTA, null)
    }

    private fun noDeja(e: ErrorDrive) = (e.codigo == 403 || e.codigo == 404) && e.motivo !in setOf("storageQuotaExceeded", "api_sin_activar", "ocupado")

    /** Crea algo en la carpeta de la app. Si la elegida ya no existe o Google no deja usarla, se crea otra y se dice. */
    private suspend fun crearDentro(n: Nube, nombre: String, tipo: TipoArchivo): String {
        val elegida = sync.meta(Meta.CARPETA)
        if (elegida != null) try {
            // En una carpeta que está en la papelera se puede crear, pero lo creado nace borrado.
            n.crear(nombre, tipo, elegida).let { if (n.archivo(it) != null) return it }
            sync.meta(Meta.NOTA, OTRA_CARPETA)
        } catch (e: ErrorDrive) {
            if (!noDeja(e)) throw e
            sync.meta(Meta.NOTA, OTRA_CARPETA)
        }
        val propia = n.propios(TipoArchivo.CARPETA).firstOrNull { it.id != elegida } ?: ArchivoDrive(n.crear(CARPETA, TipoArchivo.CARPETA, null), CARPETA)
        sync.meta(Meta.CARPETA, propia.id)
        sync.meta(Meta.CARPETA_NOMBRE, propia.nombre)
        return n.crear(nombre, tipo, propia.id)
    }

    private suspend fun carpetaCopias(n: Nube): String {
        val id = sync.meta(Meta.COPIAS)?.takeIf { n.archivo(it) != null } ?: n.propios(TipoArchivo.COPIAS).firstOrNull()?.id ?: crearDentro(n, CARPETA_COPIAS, TipoArchivo.COPIAS)
        sync.meta(Meta.COPIAS, id)
        return id
    }

    /** La hoja de la app: la de siempre, la que ya hubiera en esa cuenta o una nueva. */
    private suspend fun hoja(n: Nube): ArchivoDrive {
        val conocida = sync.meta(Meta.HOJA)
        val a = conocida?.let { n.archivo(it) } ?: estrenarHoja(n, movilNuevo = conocida == null && pesos.nuncaUsado())
        if (a.padre != null && a.padre != sync.meta(Meta.CARPETA)) {
            // Se ha movido desde Drive, o es la que ya había.
            sync.meta(Meta.CARPETA_NOMBRE, n.archivo(a.padre)?.nombre)
            sync.meta(Meta.CARPETA, a.padre)
        }
        return a
    }

    private suspend fun estrenarHoja(n: Nube, movilNuevo: Boolean): ArchivoDrive {
        val hallada = n.propios(TipoArchivo.HOJA).firstOrNull()
        val recuperada = if (movilNuevo) ultimaQueSeAbre(n) else null
        // Desde aquí hasta apuntarlo no hay nada que se pueda cortar: a medias, lo corregido en la hoja parecería un conflicto.
        if (recuperada != null) copia.restaurar(recuperada)
        // Lo que haya cambiado en la hoja desde esa copia se aplicará como cualquier corrección. Sin copia, o con otra hoja, no hay con qué comparar.
        if (hallada != null) sync.estrenar(hallada.id, recuperada?.activos().orEmpty())
        val a = hallada ?: crearDentro(n, CARPETA, TipoArchivo.HOJA).let { id -> sync.estrenar(id, emptyMap()); n.archivo(id) }
        return a ?: throw IOException("Google aún no encuentra la hoja.")
    }

    /** Devuelve el identificador de la pestaña «Peso», que se crea si falta. */
    private suspend fun pestana(n: Nube, hoja: String): Int {
        var hay = n.pestanas(hoja)
        val conocida = sync.meta(Meta.PESTANA)?.toIntOrNull()
        // Google no distingue mayúsculas en los nombres de las pestañas: con una «peso», no deja crear otra «Peso».
        val suya = hay.entries.firstOrNull { it.value == conocida } ?: hay.entries.firstOrNull { it.key.equals(HojaPesos.PESTANA, ignoreCase = true) }
        if (suya != null && suya.key != HojaPesos.PESTANA) throw HojaCambiada("La pestaña de la hoja con tus pesos tiene que llamarse «${HojaPesos.PESTANA}» y ahora se llama «${suya.key}». Cámbiale el nombre para seguir guardando.")
        if (suya == null) { reponerPestana(n, hoja, hay); hay = n.pestanas(hoja) }
        if (sync.meta(Meta.RESUMEN) == null) {
            if (HojaPesos.RESUMEN in hay) n.formula(hoja, "${HojaPesos.RESUMEN}!A1", HojaPesos.FORMULA_RESUMEN)
            sync.meta(Meta.RESUMEN, "1") // si luego se borra esa pestaña, no se vuelve a crear
        }
        val id = hay[HojaPesos.PESTANA] ?: throw IOException("Google aún no ha preparado la hoja.")
        if (id != conocida) sync.meta(Meta.PESTANA, id.toString())
        return id
    }

    /** Que falte la pestaña entera no es haber borrado los pesos: se rellena con los del móvil. */
    private suspend fun reponerPestana(n: Nube, hoja: String, hay: Map<String, Int>) {
        sync.ponerSoloBase(emptyMap())
        val vacia = hay.keys.singleOrNull()?.let { t -> n.leer(hoja, "'${t.replace("'", "''")}'!A1:Z50").all { f -> f.all { it.texto.isBlank() } } } ?: false
        n.cambiar(hoja, HojaPesos.preparar(hay, recien = vacia, conResumen = sync.meta(Meta.RESUMEN) == null))
        if (HojaPesos.RESUMEN in hay) sync.meta(Meta.RESUMEN, null) // su fórmula se ha quedado sin la pestaña de la que leía
    }

    // ---- La sincronización

    private suspend fun alDia(n: Nube, modo: Modo): ResultadoSync {
        sync.meta(Meta.PENDIENTE, null)
        repeat(INTENTOS) { intento(n, modo)?.let { return it } }
        throw IOException("La hoja está cambiando en este momento. Se intentará más tarde.")
    }

    /** null si algo ha cambiado a mitad y hay que volver a mirar. */
    private suspend fun intento(n: Nube, modo: Modo): ResultadoSync? {
        val hoja = hoja(n)
        val movil = pesos.actuales()
        var base = sync.base()
        if (modo == Modo.NORMAL && movil == base && hoja.modificado != null && hoja.modificado == sync.meta(Meta.HOJA_VISTA)) return hecho(0)

        val pestana = pestana(n, hoja.id)
        base = sync.base()
        var celdas = n.leer(hoja.id, HojaPesos.RANGO)
        if (celdas.all { f -> f.all { it.texto.isBlank() } }) {
            // Se ha vaciado la pestaña, títulos incluidos: se rellena con lo del móvil.
            n.cambiar(hoja.id, HojaPesos.preparar(n.pestanas(hoja.id), recien = false, conResumen = false))
            sync.ponerSoloBase(emptyMap()); base = emptyMap()
            celdas = n.leer(hoja.id, HojaPesos.RANGO)
        }
        if (!cabeceraValida(celdas.firstOrNull().orEmpty())) throw HojaCambiada(
            "Los títulos de la pestaña «${HojaPesos.PESTANA}» han cambiado. En la primera fila tienen que estar, en este orden: ${TITULOS.joinToString(", ")}. En la hoja, «Archivo → Historial de versiones» permite volver atrás.",
        )
        val filas = leerFilas(celdas, reloj.hoy())
        when (modo) {
            Modo.REPONER_LOS_QUE_FALTAN -> { val estan = filas.filter { !it.vacia }.mapNotNull { it.id }.toSet(); base = base.filterKeys { it in estan } }
            Modo.MANDA_EL_MOVIL -> base = filas.filter { it.id != null && it.peso != null }.associate { it.id!! to it.peso!! }
            else -> Unit
        }
        val plan = reconciliar(movil, filas, base, permitirBorrado = modo == Modo.BORRAR_LOS_QUE_FALTAN) { UUID.randomUUID().toString() }
        if (plan.faltan > 0) { sync.meta(Meta.FALTAN, plan.faltan.toString()); return ResultadoSync.Pregunta(plan.faltan) }

        if (plan.enMovil.isNotEmpty() || plan.renombrar.isNotEmpty()) {
            if (plan.enMovil.keys.any { it in movil }) guardarPrevia("sincronizar")
            if (!pesos.aplicar(plan.enMovil, movil, plan.renombrar)) return null
            sync.avanzar(plan.enMovil, plan.renombrar.keys)
        }
        if (plan.enHoja.isNotEmpty()) {
            // Alguien puede haber ordenado o insertado filas desde que se leyó: no se escribe en la fila equivocada. Entre esta lectura y la
            // escritura queda menos de un segundo que Google no permite cerrar; si algo se cuela, lo que falte acaba en la papelera, no se pierde.
            if (n.leer(hoja.id, HojaPesos.RANGO) != celdas) return null
            n.cambiar(hoja.id, HojaPesos.cambios(pestana, plan.enHoja))
        }
        sync.terminar(plan.base, plan.conflictos)
        apuntar(plan, movil)
        // Si se ha escrito en la hoja, su fecha cambia; la próxima vez se leerá entera por si alguien más la tocó a la vez.
        sync.meta(Meta.HOJA_VISTA, hoja.modificado.takeIf { plan.enHoja.isEmpty() })
        return hecho(plan.conflictos.size)
    }

    private suspend fun apuntar(plan: Plan, movil: Map<String, PesoHoja>) {
        sync.meta(Meta.AVISOS, plan.avisos.takeIf { it.isNotEmpty() }?.joinToString("\n") { it.enTexto() })
        if (plan.enMovil.isEmpty()) return
        val (cambiados, borrados) = plan.enMovil.entries.partition { it.value != null }
        val corregidos = cambiados.count { it.key in movil || it.key in plan.renombrar.values }
        sync.meta(Meta.RECIBIDO, Recibido(cambiados.size - corregidos, corregidos, borrados.size, reloj.ahoraMs()).aTexto())
    }

    private fun AvisoFila.enTexto() = "Fila $fila: $motivo"

    private suspend fun hecho(conflictos: Int): ResultadoSync {
        listOf(Meta.ERROR, Meta.RECONECTAR, Meta.FALTAN).forEach { sync.meta(it, null) }
        sync.meta(Meta.ULTIMA, reloj.ahoraMs().toString())
        return ResultadoSync.Hecho(conflictos)
    }

    /**
     * De una en una, fuera del hilo principal y sin dejar escapar ningún error. Una vez empezada, termina aunque se cierre la pantalla o
     * llegue otro cambio: cada llamada a Google tiene su límite de tiempo.
     */
    private suspend fun trabajar(sinCuenta: Boolean = false, bloque: suspend (Nube) -> ResultadoSync): ResultadoSync = withContext(Dispatchers.Default + NonCancellable) {
        turno.withLock {
            val cuenta = sync.meta(Meta.CUENTA)
            if (cuenta == null && !sinCuenta) return@withLock ResultadoSync.NoConectado
            ocupado.value = true
            try {
                bloque(nubes.de(if (sinCuenta) null else cuenta))
            } catch (e: NecesitaReconectar) {
                sync.meta(Meta.RECONECTAR, "1")
                fallo(e.message!!, false)
            } catch (e: ErrorDrive) {
                fallo(e.message!!, e.motivo == "ocupado")
            } catch (e: HojaCambiada) {
                fallo(e.message!!, false)
            } catch (e: CopiaInvalida) {
                fallo(e.message!!, false)
            } catch (e: IOException) {
                fallo("No se ha podido hablar con Google. Se intentará más tarde.", true)
            } catch (e: Exception) {
                fallo("Google ha respondido algo inesperado. Se intentará más tarde.", true)
            } finally {
                ocupado.value = false
            }
        }
    }

    private suspend fun fallo(mensaje: String, reintentar: Boolean): ResultadoSync {
        // Sin cuenta aún no hay nada conectado: el error se enseña, pero no se guarda.
        if (sync.meta(Meta.CUENTA) != null) { sync.meta(Meta.ERROR, mensaje); sync.meta(Meta.PENDIENTE, "1") }
        return ResultadoSync.Fallo(mensaje, reintentar)
    }

    companion object {
        const val CARPETA = "KiloTrazo"
        const val CARPETA_COPIAS = "Copias de seguridad"
        private const val INTENTOS = 3
        private const val OTRA_CARPETA = "No se ha podido guardar en la carpeta que habías elegido. Ahora todo está en «$CARPETA», en Mi unidad; desde Drive puedes moverla a donde quieras."
    }
}
