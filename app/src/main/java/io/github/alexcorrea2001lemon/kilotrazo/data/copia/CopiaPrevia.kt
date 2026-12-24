package io.github.alexcorrea2001lemon.kilotrazo.data.copia

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/** La clave de este móvil, protegida por Android Keystore. */
fun interface ClaveLocal { fun obtener(): ByteArray }

/** Una copia automática guardada en el móvil. [motivo]: «restaurar», «actualizar» o «sincronizar». */
data class CopiaPrevia(val archivo: File, val motivo: String, val fecha: Long)

/**
 * Copias de lo que hay antes de restaurar, de actualizar o de recibir correcciones de la hoja de Google, en la carpeta privada de la app. Se conservan las tres últimas de
 * cada motivo, salvo de antes de actualizar: solo la última.
 * Van cifradas (AES-256-GCM) con una clave que solo sirve en este móvil: por eso no piden contraseña.
 *
 * Formato: «KILOTRAZO-LOCAL-1\n» + iv (12) + datos cifrados con su etiqueta.
 */
@Singleton
class CopiasPrevias @Inject constructor(@ApplicationContext private val ctx: Context, private val claveLocal: ClaveLocal) {
    private val carpeta get() = File(ctx.filesDir, "copias")

    fun guardar(motivo: String, ahora: Long, datos: ByteArray) {
        carpeta.mkdirs()
        val nueva = File(carpeta, "antes_de_${motivo}_$ahora.kilotrazo")
        escribir(nueva, cifrar(datos))
        // Cada motivo tiene las suyas: volver a intentar una actualización no se lleva la copia de antes de restaurar.
        listar().filter { it.motivo == motivo }.drop(if (motivo == "actualizar") 1 else CUANTAS).forEach { it.archivo.delete() }
    }

    /** De la más reciente a la más antigua. */
    fun listar(): List<CopiaPrevia> = carpeta.listFiles().orEmpty()
        .mapNotNull { f -> NOMBRE.matchEntire(f.name)?.let { CopiaPrevia(f, it.groupValues[1], it.groupValues[2].toLong()) } }.sortedByDescending { it.fecha }

    fun leer(p: CopiaPrevia): ByteArray {
        val bytes = p.archivo.readBytes()
        if (!estaCifrada(bytes)) return bytes // de la versión 0.1
        return try {
            Cipher.getInstance(MODO).run {
                init(Cipher.DECRYPT_MODE, clave(), GCMParameterSpec(BITS, bytes, MAGIA.size, IV))
                updateAAD(MAGIA)
                doFinal(bytes, MAGIA.size + IV, bytes.size - MAGIA.size - IV)
            }
        } catch (e: Exception) {
            throw CopiaInvalida("Esta copia no se puede abrir en este móvil o está dañada.")
        }
    }

    /** Las que guardó la versión 0.1 no iban cifradas. */
    fun cifrarAntiguas() = listar().forEach { p ->
        val bytes = p.archivo.readBytes()
        if (estaCifrada(bytes)) return@forEach
        val antes = p.archivo.lastModified()
        escribir(p.archivo, cifrar(bytes))
        p.archivo.setLastModified(antes)
    }

    /** Primero a un archivo aparte: si se corta a medias, la copia anterior sigue entera. */
    private fun escribir(f: File, bytes: ByteArray) {
        val tmp = File(carpeta, "${f.name}.tmp")
        tmp.writeBytes(bytes)
        check(tmp.renameTo(f)) { "No se pudo guardar la copia" }
    }

    private fun estaCifrada(b: ByteArray) = b.size > MAGIA.size + IV && b.copyOfRange(0, MAGIA.size).contentEquals(MAGIA)

    private fun cifrar(datos: ByteArray): ByteArray {
        val iv = ByteArray(IV).also(SecureRandom()::nextBytes)
        val c = Cipher.getInstance(MODO).apply { init(Cipher.ENCRYPT_MODE, clave(), GCMParameterSpec(BITS, iv)); updateAAD(MAGIA) }
        return MAGIA + iv + c.doFinal(datos)
    }

    /** Derivada, para no usar la misma clave en la base de datos y en los archivos. */
    private fun clave() = SecretKeySpec(Mac.getInstance("HmacSHA256").run { init(SecretKeySpec(claveLocal.obtener(), "HmacSHA256")); doFinal("copias previas".toByteArray()) }, "AES")

    private companion object {
        const val CUANTAS = 3
        const val MODO = "AES/GCM/NoPadding"
        const val BITS = 128
        const val IV = 12
        val MAGIA = "KILOTRAZO-LOCAL-1\n".toByteArray(Charsets.US_ASCII)
        val NOMBRE = Regex("""antes_de_(restaurar|actualizar|sincronizar)_(\d+)\.kilotrazo""")
    }
}
