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

/**
 * Clave de la base de datos: 32 bytes aleatorios, cifrados con una clave de Android Keystore
 * (que nunca sale del chip de seguridad) y guardados en una carpeta sin copia de seguridad.
 */
object ClaveDb {
    private const val ALIAS = "kilotrazo_db"
    private const val ARCHIVO = "db.key"
    private const val GCM_BITS = 128
    const val BASE = "kilotrazo.db"

    /**
     * false si hay datos pero no su clave. Entonces no se debe tocar la base de datos: se crearía otra clave y los datos quedarían ilegibles.
     */
    fun sePuedeAbrir(context: Context, leer: () -> ByteArray = { obtener(context) }): Boolean {
        if (context.getDatabasePath(BASE).exists() && !File(context.noBackupFilesDir, ARCHIVO).exists()) return false
        return runCatching { leer() }.isSuccess
    }

    /** Aparta los datos que no se pueden abrir, con su clave, para empezar de cero. No borra nada. Devuelve la carpeta. */
    fun apartar(context: Context, ahora: Long): File {
        val destino = File(context.noBackupFilesDir, "apartados_$ahora").apply { mkdirs() }
        val base = context.getDatabasePath(BASE)
        // La clave, la última: si se corta a medias, se vuelve a pedir y no se crea otra encima de los datos.
        val archivos = listOf("", "-wal", "-shm", "-journal").map { File(base.path + it) } + File(context.noBackupFilesDir, ARCHIVO)
        archivos.filter { it.exists() }.forEach { check(it.renameTo(File(destino, it.name))) { "No se pudo apartar ${it.name}" } }
        return destino
    }

    fun obtener(context: Context): ByteArray {
        val archivo = File(context.noBackupFilesDir, ARCHIVO)
        val maestra = claveMaestra()
        if (archivo.exists()) {
            val datos = archivo.readBytes()
            val iv = datos.copyOfRange(0, 12)
            val cifrado = datos.copyOfRange(12, datos.size)
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, maestra, GCMParameterSpec(GCM_BITS, iv))
            return c.doFinal(cifrado)
        }
        val clave = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, maestra)
        val salida = c.iv + c.doFinal(clave)
        val tmp = File(context.noBackupFilesDir, "$ARCHIVO.tmp")
        tmp.writeBytes(salida)
        tmp.renameTo(archivo)
        return clave
    }

    private fun claveMaestra(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }
}
