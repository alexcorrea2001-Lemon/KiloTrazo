package io.github.alexcorrea2001lemon.kilotrazo.data.drive

import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.Celda
import kotlinx.serialization.json.JsonArray
import java.io.IOException

/** [motivo]: el que da Google, para decidir qué hacer. El mensaje ya está en español. */
class ErrorDrive(val codigo: Int, val motivo: String, mensaje: String) : IOException(mensaje)

/** Se ha retirado el permiso, o Google pide confirmar algo: hay que volver a conectar desde la app. */
class NecesitaReconectar : Exception("Google pide que vuelvas a dar permiso.")

data class ArchivoDrive(val id: String, val nombre: String, val modificado: String? = null, val padre: String? = null)

/** Para qué es cada archivo que crea la app. Se buscan por esto y no por su nombre: se pueden renombrar y mover. */
enum class TipoArchivo { CARPETA, HOJA, COPIAS, COPIA }

/** Lo que la app necesita de Google (lo hace [ApiGoogle]; en las pruebas, una nube de mentira). */
interface Nube {
    suspend fun correo(): String?
    /** null si no existe, está en la papelera o la app no puede verlo. */
    suspend fun archivo(id: String): ArchivoDrive?
    /** Los que creó esta app, del más reciente al más antiguo. */
    suspend fun propios(tipo: TipoArchivo): List<ArchivoDrive>
    /** Sin [padre], en «Mi unidad». Las carpetas y las hojas no llevan [bytes]. */
    suspend fun crear(nombre: String, tipo: TipoArchivo, padre: String?, bytes: ByteArray? = null): String
    suspend fun mover(id: String, desde: String?, a: String)
    suspend fun descargar(id: String): ByteArray
    suspend fun borrar(id: String)

    /** Nombre e identificador de cada pestaña de una hoja. */
    suspend fun pestanas(hoja: String): Map<String, Int>
    suspend fun leer(hoja: String, rango: String): List<List<Celda>>
    /** Google aplica todas las [peticiones] o ninguna. */
    suspend fun cambiar(hoja: String, peticiones: JsonArray)
    suspend fun formula(hoja: String, celda: String, formula: String)
}

/** Una nube para la cuenta con ese correo. */
fun interface AbrirNube { fun de(correo: String?): Nube }
