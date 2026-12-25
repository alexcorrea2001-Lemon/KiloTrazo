package io.github.alexcorrea2001lemon.kilotrazo.data.drive

/** Lo que llegó de la hoja la última vez que trajo algo. */
data class Recibido(val nuevos: Int, val corregidos: Int, val borrados: Int, val cuando: Long) {
    fun aTexto() = "$nuevos|$corregidos|$borrados|$cuando"

    companion object {
        fun de(texto: String): Recibido? = texto.split("|").mapNotNull { it.toLongOrNull() }.takeIf { it.size == 4 }?.let { (n, c, b, t) -> Recibido(n.toInt(), c.toInt(), b.toInt(), t) }
    }
}

data class EstadoDrive(
    val cuenta: String? = null,
    /** El nombre de la carpeta, si Google lo dice. */
    val carpeta: String? = null,
    val carpetaId: String? = null,
    val hoja: String? = null,
    val ultima: Long? = null,
    val ultimaCopia: Long? = null,
    /** Cuándo se comprobó por última vez que la copia tiene lo mismo que el móvil. */
    val copiaVista: Long? = null,
    val pendiente: Boolean = false,
    val error: String? = null,
    val reconectar: Boolean = false,
    /** Algo que conviene saber y que no es un error. */
    val nota: String? = null,
    /** Filas de la hoja que no se han tenido en cuenta. */
    val avisos: List<String> = emptyList(),
    /** Más de cero: faltan tantos pesos en la hoja que hay que decidir qué hacer. */
    val faltan: Int = 0,
    val recibido: Recibido? = null,
    val soloWifi: Boolean = false,
    val conflictos: Int = 0,
    val ocupado: Boolean = false,
) {
    val conectado get() = cuenta != null
    /** La hoja tiene lo mismo que el móvil. */
    val alDia get() = conectado && ultima != null && !pendiente && error == null && !reconectar && faltan == 0 && conflictos == 0
    /** Hay algo que solo puede decidir la persona. */
    val esperaRespuesta get() = conectado && (reconectar || faltan > 0 || conflictos > 0)
}

internal fun estadoDrive(m: Map<Meta, String>, conflictos: Int, ocupado: Boolean) = EstadoDrive(
    cuenta = m[Meta.CUENTA], carpeta = m[Meta.CARPETA_NOMBRE], carpetaId = m[Meta.CARPETA], hoja = m[Meta.HOJA], ultima = m[Meta.ULTIMA]?.toLongOrNull(), ultimaCopia = m[Meta.ULTIMA_COPIA]?.toLongOrNull(), copiaVista = m[Meta.COPIA_VISTA]?.toLongOrNull(),
    pendiente = Meta.PENDIENTE in m, error = m[Meta.ERROR], reconectar = Meta.RECONECTAR in m, nota = m[Meta.NOTA], avisos = m[Meta.AVISOS]?.lines().orEmpty(),
    faltan = m[Meta.FALTAN]?.toIntOrNull() ?: 0, recibido = m[Meta.RECIBIDO]?.let(Recibido::de), soloWifi = Meta.SOLO_WIFI in m, conflictos = conflictos, ocupado = ocupado,
)

private const val ESPERA_MS = 15 * 60_000L

/** Al abrir la app se sincroniza si hay algo pendiente, si la última vez falló o si ha pasado un cuarto de hora. */
fun convieneAlAbrir(e: EstadoDrive, ahora: Long): Boolean = e.conectado && !e.reconectar && (e.ultima == null || e.pendiente || e.error != null || ahora - e.ultima !in 0 until ESPERA_MS)
