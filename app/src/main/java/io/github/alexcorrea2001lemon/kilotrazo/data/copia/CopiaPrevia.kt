package io.github.alexcorrea2001lemon.kilotrazo.data.copia

import java.io.File

private const val CUANTAS = 3

/**
 * Guarda en el móvil una copia de lo que hay antes de restaurar o importar. Se conservan las [CUANTAS] últimas:
 * antes se acumulaban sin fin.
 */
fun guardarCopiaPrevia(carpetaApp: File, nombre: String, bytes: ByteArray): File {
    val dir = File(carpetaApp, "copias").apply { mkdirs() }
    val nueva = File(dir, nombre).apply { writeBytes(bytes) }
    dir.listFiles().orEmpty().filter { it != nueva }.sortedByDescending { it.lastModified() }.drop(CUANTAS - 1).forEach { it.delete() }
    return nueva
}
