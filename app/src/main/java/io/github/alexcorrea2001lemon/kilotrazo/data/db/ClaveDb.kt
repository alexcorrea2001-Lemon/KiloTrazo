package io.github.alexcorrea2001lemon.kilotrazo.data.db

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** La clave que guarda Android y que protege la de la base de datos. */
interface ClaveMaestra {
    /** null si no está; Android también puede decirlo por un fallo pasajero. */
    fun existente(): SecretKey?
    /** Sustituye a la que hubiera: solo cuando no hay nada cifrado con ella. */
    fun crear(): SecretKey
    fun borrar()
}

/** En el chip de seguridad del móvil, de donde nunca sale. */
private object EnKeystore : ClaveMaestra {
    private const val ALMACEN = "AndroidKeyStore"
    private const val ALIAS = "kilotrazo_db"
    private fun almacen() = KeyStore.getInstance(ALMACEN).apply { load(null) }

    override fun existente(): SecretKey? = (almacen().getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
    override fun crear(): SecretKey = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ALMACEN).run {
        init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        generateKey()
    }
    override fun borrar() = almacen().deleteEntry(ALIAS)
}

/**
 * Clave de la base de datos: 32 bytes aleatorios, cifrados con una clave de Android Keystore
 * y guardados en una carpeta sin copia de seguridad.
 */
object ClaveDb {
    const val BASE = "kilotrazo.db"
    /** El estado de Drive, con la misma clave. */
    const val BASE_DRIVE = "drive.db"
    private const val ARCHIVO = "db.key"
    private const val MODO = "AES/GCM/NoPadding"
    private const val GCM_BITS = 128
    private const val IV = 12

    /** Falla antes que crear una clave nueva si hay datos cifrados con otra: quedarían ilegibles para siempre. */
    @Synchronized
    fun obtener(context: Context, maestra: ClaveMaestra = EnKeystore): ByteArray {
        val archivo = File(context.noBackupFilesDir, ARCHIVO)
        if (archivo.exists()) {
            val datos = archivo.readBytes()
            val m = checkNotNull(maestra.existente()) { "Android no devuelve la clave" }
            return Cipher.getInstance(MODO).run { init(Cipher.DECRYPT_MODE, m, GCMParameterSpec(GCM_BITS, datos, 0, IV)); doFinal(datos, IV, datos.size - IV) }
        }
        check(!context.getDatabasePath(BASE).exists()) { "Hay datos, pero falta su clave" }
        val clave = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val c = Cipher.getInstance(MODO).apply { init(Cipher.ENCRYPT_MODE, maestra.existente() ?: maestra.crear()) }
        val tmp = File(context.noBackupFilesDir, "$ARCHIVO.tmp")
        tmp.writeBytes(c.iv + c.doFinal(clave))
        check(tmp.renameTo(archivo)) { "No se pudo guardar la clave" }
        return clave
    }

    /** Se pregunta antes de tocar la base de datos. */
    fun sePuedeAbrir(context: Context, maestra: ClaveMaestra = EnKeystore): Boolean = runCatching { obtener(context, maestra) }.isSuccess

    /**
     * Aparta los datos que no se pueden abrir, junto con su clave y sin borrar nada, y prepara unos nuevos.
     * La clave de Android solo se cambia si ni siquiera sirve para empezar. false si tampoco así se puede.
     */
    @Synchronized
    fun empezarDeCero(context: Context, ahora: Long, maestra: ClaveMaestra = EnKeystore): Boolean = runCatching {
        apartar(context, ahora)
        if (!sePuedeAbrir(context, maestra)) {
            maestra.borrar()
            obtener(context, maestra)
        }
    }.isSuccess

    private fun apartar(context: Context, ahora: Long) {
        // La clave, la última: si se corta a medias, no se crea otra encima de los datos.
        val archivos = (listOf(BASE_DRIVE, BASE).flatMap { b -> listOf("", "-wal", "-shm", "-journal").map { File(context.getDatabasePath(b).path + it) } } + File(context.noBackupFilesDir, ARCHIVO)).filter { it.exists() }
        if (archivos.isEmpty()) return
        val destino = File(context.noBackupFilesDir, "apartados_$ahora").apply { mkdirs() }
        archivos.forEach { check(it.renameTo(File(destino, it.name))) { "No se pudo apartar ${it.name}" } }
    }
}
