package io.github.alexcorrea2001lemon.kilotrazo.data.copia

import androidx.room.withTransaction
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.db.CambioEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
import io.github.alexcorrea2001lemon.kilotrazo.data.db.MedidaEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.Origen
import io.github.alexcorrea2001lemon.kilotrazo.data.db.PesoEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.TipoMedidaEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.claveMedida
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.AvisoCambios
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.LIMITES_ALTURA
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.LIMITES_LONGITUD
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.LIMITES_PESO
import io.github.alexcorrea2001lemon.kilotrazo.domain.texto.claveTexto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.inject.Inject
import javax.inject.Singleton

class CopiaInvalida(motivo: String) : Exception(motivo)

/** Muchísimo más de lo que ocupan décadas de registros, y cabe en la memoria de cualquier móvil. */
private const val MAX_COPIA = 25 shl 20

/** Un archivo elegido por error (un vídeo, por ejemplo) no debe llenar la memoria y cerrar la app: se deja de leer al pasarse. */
fun InputStream.leerConLimite(max: Int = MAX_COPIA): ByteArray {
    val salida = ByteArrayOutputStream()
    val trozo = ByteArray(1 shl 16)
    while (true) {
        val n = read(trozo)
        if (n < 0) return salida.toByteArray()
        if (salida.size() + n > max) throw CopiaInvalida("El archivo es demasiado grande para ser una copia de KiloTrazo.")
        salida.write(trozo, 0, n)
    }
}

@Serializable
data class PesoDto(
    val id: String, val fecha: Long, val hora: Int?, val gramos: Int, val notas: String,
    val createdAt: Long, val updatedAt: Long, val deletedAt: Long?,
)

@Serializable
data class MedidaDto(
    val id: String, val tipoId: String, val fecha: Long, val hora: Int?, val decimasMm: Int, val notas: String,
    val createdAt: Long, val updatedAt: Long, val deletedAt: Long?,
)

@Serializable
data class TipoDto(
    val id: String, val nombre: String, val orden: Int, val visible: Boolean, val predefinido: Boolean, val createdAt: Long, val updatedAt: Long,
)

@Serializable
data class CambioDto(val entidadId: String, val campo: String, val antes: String?, val despues: String?, val origen: String, val momento: Long)

/** Aspecto, unidades y altura. Nada de seguridad: el bloqueo es de cada móvil. */
@Serializable
data class AjustesDto(
    val tema: String? = null, val modoAcento: String? = null, val acento: String? = null, val acentoPersonalizado: Long? = null, val icono: String? = null,
    val letra: String? = null, val tamanoTexto: String? = null, val formaTarjetas: String? = null, val tinteFondo: Boolean? = null,
    val compacto: Boolean? = null, val vibracion: Boolean? = null, val unidadPeso: String? = null, val unidadLongitud: String? = null,
    val altura: Int? = null,
)

@Serializable
data class Copia(
    val formato: String = FORMATO,
    val version: Int = VERSION,
    val creada: Long,
    val pesos: List<PesoDto>,
    val medidas: List<MedidaDto>,
    val tipos: List<TipoDto>,
    val cambios: List<CambioDto>,
    val ajustes: AjustesDto,
) {
    companion object {
        const val FORMATO = "kilotrazo"
        const val VERSION = 1
    }
}

/** Copia completa en un archivo «.kilotrazo» (JSON comprimido con gzip, cifrado si se pone contraseña). */
@Singleton
class CopiaLocal @Inject constructor(
    private val db: KiloTrazoDb,
    private val ajustes: AjustesRepo,
    private val aviso: AvisoCambios,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    /** Vuelve a leer lo que ha escrito: una copia que no se puede recuperar no llega a salir de aquí. */
    suspend fun exportar(ahora: Long, contrasena: String? = null): ByteArray = withContext(Dispatchers.Default) {
        val a = ajustes.ajustes.first()
        val c = db.withTransaction {
            Copia(
                creada = ahora,
                pesos = db.pesos().volcar().map { PesoDto(it.id, it.fecha.toEpochDay(), it.hora?.minutos(), it.gramos, it.notas, it.createdAt, it.updatedAt, it.deletedAt) },
                medidas = db.medidas().volcar().map { MedidaDto(it.id, it.tipoId, it.fecha.toEpochDay(), it.hora?.minutos(), it.decimasMm, it.notas, it.createdAt, it.updatedAt, it.deletedAt) },
                tipos = db.tipos().volcar().map { TipoDto(it.id, it.nombre, it.orden, it.visible, it.predefinido, it.createdAt, it.updatedAt) },
                cambios = db.cambios().volcar().map { CambioDto(it.entidadId, it.campo, it.antes, it.despues, it.origen.name, it.momento) },
                ajustes = AjustesDto(
                    a.tema.name, a.modoAcento.name, a.acento.name, a.acentoPersonalizado, a.icono.name, a.letra.name, a.tamanoTexto.name,
                    a.formaTarjetas.name, a.tinteFondo, a.compacto, a.vibracion, a.unidadPeso.name, a.unidadLongitud.name, a.altura,
                ),
            )
        }
        val salida = ByteArrayOutputStream()
        GZIPOutputStream(salida).use { it.write(json.encodeToString(Copia.serializer(), c).toByteArray(Charsets.UTF_8)) }
        val plano = salida.toByteArray()
        val bytes = if (contrasena.isNullOrEmpty()) plano else CifradoCopia.cifrar(plano, contrasena)
        if (leer(bytes, contrasena) != c) throw CopiaInvalida("La copia no se ha creado bien. Inténtalo de nuevo.")
        bytes
    }

    /** Lanza [CopiaCifrada] si hace falta contraseña y no se ha dado, y [CopiaInvalida] si es incorrecta o el archivo no vale. */
    fun leer(bytes: ByteArray, contrasena: String? = null): Copia {
        val gz = if (CifradoCopia.estaCifrada(bytes)) {
            if (contrasena.isNullOrEmpty()) throw CopiaCifrada()
            CifradoCopia.descifrar(bytes, contrasena)
        } else bytes
        val texto = try {
            GZIPInputStream(ByteArrayInputStream(gz)).use { it.leerConLimite().toString(Charsets.UTF_8) }
        } catch (e: CopiaInvalida) {
            throw e
        } catch (e: Exception) {
            throw CopiaInvalida("El archivo no es una copia de KiloTrazo o está dañado.")
        }
        val c = try { json.decodeFromString(Copia.serializer(), texto) } catch (e: Exception) { throw CopiaInvalida("El archivo no es una copia de KiloTrazo o está dañado.") }
        if (c.formato != Copia.FORMATO) throw CopiaInvalida("El archivo no es una copia de KiloTrazo.")
        if (c.version > Copia.VERSION) throw CopiaInvalida("La copia es de una versión más nueva de KiloTrazo. Actualiza la app.")
        if (!coherente(c)) throw CopiaInvalida("La copia está dañada: tiene datos que no encajan.")
        return c
    }

    private fun coherente(c: Copia): Boolean {
        val tipos = c.tipos.map { it.id }.toSet()
        fun <T> List<T>.sinRepetir() = size == toSet().size
        return c.pesos.map { it.id }.sinRepetir() && c.medidas.map { it.id }.sinRepetir() &&
            tipos.size == c.tipos.size && c.tipos.map { claveTexto(it.nombre) }.sinRepetir() &&
            c.pesos.filter { it.deletedAt == null }.map { it.fecha }.sinRepetir() &&
            c.medidas.filter { it.deletedAt == null }.map { it.tipoId to it.fecha }.sinRepetir() &&
            c.pesos.all { it.gramos in LIMITES_PESO && horaValida(it.hora) } &&
            c.medidas.all { it.decimasMm in LIMITES_LONGITUD && it.tipoId in tipos && horaValida(it.hora) } &&
            c.ajustes.altura.let { it == null || it in LIMITES_ALTURA } &&
            c.cambios.all { x -> Origen.entries.any { it.name == x.origen } }
    }

    /** Sustituye TODOS los datos por los de la copia. Todo o nada. */
    suspend fun restaurar(c: Copia) {
        db.withTransaction {
            db.cambios().vaciar(); db.medidas().vaciar(); db.pesos().vaciar(); db.tipos().vaciar()
            c.tipos.forEach { db.tipos().guardarNuevo(TipoMedidaEntity(it.id, it.nombre, claveTexto(it.nombre), it.orden, it.visible, it.predefinido, it.createdAt, it.updatedAt)) }
            c.pesos.forEach {
                val f = LocalDate.ofEpochDay(it.fecha)
                db.pesos().guardarNuevo(PesoEntity(it.id, f, it.hora?.hora(), it.gramos, it.notas, it.createdAt, it.updatedAt, it.deletedAt, if (it.deletedAt == null) f else null))
            }
            c.medidas.forEach {
                val f = LocalDate.ofEpochDay(it.fecha)
                db.medidas().guardarNueva(
                    MedidaEntity(it.id, it.tipoId, f, it.hora?.hora(), it.decimasMm, it.notas, it.createdAt, it.updatedAt, it.deletedAt, if (it.deletedAt == null) claveMedida(it.tipoId, f) else null),
                )
            }
            db.cambios().insertar(c.cambios.map { CambioEntity(0, it.entidadId, it.campo, it.antes, it.despues, Origen.valueOf(it.origen), it.momento) })
        }
        ajustes.restaurar(c.ajustes)
        aviso.cambio()
    }

    private fun LocalTime.minutos() = hour * 60 + minute
    private fun Int.hora(): LocalTime = LocalTime.of(this / 60, this % 60)
    private fun horaValida(h: Int?) = h == null || h in 0 until 24 * 60
}

private const val DIAS_SIN_COPIA = 30L

/** Un mes o más desde la última copia o, si no hay ninguna, desde el primer registro. */
fun convieneCopia(ultimaCopia: LocalDate?, primerRegistro: LocalDate?, hoy: LocalDate): Boolean =
    primerRegistro != null && ChronoUnit.DAYS.between(ultimaCopia ?: primerRegistro, hoy) >= DIAS_SIN_COPIA
