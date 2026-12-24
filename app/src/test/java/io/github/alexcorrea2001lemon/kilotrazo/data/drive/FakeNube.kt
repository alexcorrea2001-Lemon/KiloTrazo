package io.github.alexcorrea2001lemon.kilotrazo.data.drive

import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.Celda
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException

/** Drive y las hojas de cálculo en memoria. Entiende las mismas peticiones que Google. */
class FakeNube(var cuenta: String = "ana@example.com") : Nube {
    class Pestana(val id: Int, var nombre: String, val filas: MutableList<MutableList<Celda>> = mutableListOf())
    class Archivo(val id: String, var nombre: String, val tipo: TipoArchivo, var padre: String?, var bytes: ByteArray?) {
        var version = 1
        var enPapelera = false
        val pestanas = mutableListOf(Pestana(0, "Hoja 1"))
    }

    val archivos = LinkedHashMap<String, Archivo>()
    private var siguiente = 0
    val llamadas = ArrayList<String>()
    /** Se ejecuta antes de cada llamada: para cortar la conexión o tocar la hoja en mal momento. */
    var antes: (String) -> Unit = {}
    /** Carpetas en las que Google no deja escribir. */
    val prohibidas = HashSet<String>()

    private fun <T> llamada(nombre: String, bloque: () -> T): T { antes(nombre); llamadas += nombre; return bloque() }
    private fun Archivo.visto() = ArchivoDrive(id, nombre, version.toString(), padre)
    private fun de(id: String) = archivos[id] ?: throw ErrorDrive(404, "notFound", "no está")

    val hoja get() = archivos.values.last { it.tipo == TipoArchivo.HOJA && !it.enPapelera }
    val peso get() = hoja.pestanas.first { it.nombre == "Peso" }
    val copias get() = archivos.values.filter { it.tipo == TipoArchivo.COPIA }
    /** Las filas de «Peso», sin los títulos, como las vería la persona. */
    val filas get() = peso.filas.drop(1).map { f -> f.map { it.texto } }

    /** Alguien toca la hoja desde el ordenador. */
    fun aMano(cambio: (MutableList<MutableList<Celda>>) -> Unit) { cambio(peso.filas); hoja.version++ }

    override suspend fun correo() = llamada("correo") { cuenta }
    override suspend fun archivo(id: String) = llamada("archivo") { archivos[id]?.takeIf { !it.enPapelera && archivos[it.padre]?.enPapelera != true }?.visto() }
    override suspend fun propios(tipo: TipoArchivo) = llamada("propios") { archivos.values.filter { it.tipo == tipo && !it.enPapelera && archivos[it.padre]?.enPapelera != true }.reversed().map { it.visto() } }
    override suspend fun crear(nombre: String, tipo: TipoArchivo, padre: String?, bytes: ByteArray?) = llamada("crear $tipo") {
        if (padre in prohibidas) throw ErrorDrive(404, "notFound", "no está")
        "f${++siguiente}".also { archivos[it] = Archivo(it, nombre, tipo, padre, bytes) }
    }
    override suspend fun mover(id: String, desde: String?, a: String) = llamada("mover") { if (a in prohibidas) throw ErrorDrive(403, "forbidden", "no"); de(id).padre = a }
    override suspend fun descargar(id: String) = llamada("descargar") { de(id).bytes!! }
    override suspend fun borrar(id: String) = llamada("borrar") { archivos.remove(id); Unit }
    override suspend fun pestanas(hoja: String) = llamada("pestanas") { de(hoja).pestanas.associate { it.nombre to it.id } }

    override suspend fun leer(hoja: String, rango: String) = llamada("leer") {
        val (nombre, celdas) = rango.replace("'", "").split("!")
        val ancho = celdas.substringAfter(':').first() - 'A' + 1
        // Google no devuelve las celdas vacías del final.
        de(hoja).pestanas.first { it.nombre == nombre }.filas.map { f -> f.take(ancho).dropLastWhile { it.texto.isEmpty() } }.dropLastWhile { it.isEmpty() }
    }

    override suspend fun formula(hoja: String, celda: String, formula: String) = llamada("formula") {
        val p = de(hoja).pestanas.first { it.nombre == celda.substringBefore("!") }
        p.filas.clear(); p.filas += mutableListOf(Celda(formula)); de(hoja).version++; Unit
    }

    override suspend fun cambiar(hoja: String, peticiones: JsonArray) = llamada("cambiar") {
        val a = de(hoja)
        fun p(id: JsonObject) = a.pestanas.first { it.id == id["sheetId"]!!.jsonPrimitive.int }
        fun celdas(fila: JsonObject) = fila["values"]!!.jsonArray.map { c ->
            c.jsonObject["userEnteredValue"]?.jsonObject?.entries?.single()?.let { (k, v) -> Celda(v.jsonPrimitive.content.removeSuffix(".0"), esNumero = k == "numberValue") } ?: Celda("")
        }
        for (x in peticiones) {
            val (que, datos) = x.jsonObject.entries.single().let { it.key to it.value.jsonObject }
            when (que) {
                "updateCells" -> {
                    val inicio = datos["start"]!!.jsonObject; val t = p(inicio).filas
                    datos["rows"]!!.jsonArray.forEachIndexed { i, f ->
                        val fila = inicio["rowIndex"]!!.jsonPrimitive.int + i
                        while (t.size <= fila) t += mutableListOf<Celda>()
                        celdas(f.jsonObject).forEachIndexed { j, c -> val col = inicio["columnIndex"]!!.jsonPrimitive.int + j; while (t[fila].size <= col) t[fila] += Celda(""); t[fila][col] = c }
                    }
                }
                "appendCells" -> { val t = p(datos).filas; while (t.isNotEmpty() && t.last().all { it.texto.isEmpty() }) t.removeAt(t.size - 1); datos["rows"]!!.jsonArray.forEach { t += celdas(it.jsonObject).toMutableList() } }
                "deleteDimension" -> { val r = datos["range"]!!.jsonObject; p(r).filas.removeAt(r["startIndex"]!!.jsonPrimitive.int) }
                "addSheet" -> datos["properties"]!!.jsonObject.let { a.pestanas += Pestana(it["sheetId"]!!.jsonPrimitive.int, it["title"]!!.jsonPrimitive.content) }
                "updateSheetProperties" -> datos["properties"]!!.jsonObject.let { p(it).nombre = it["title"]!!.jsonPrimitive.content }
                "updateDimensionProperties" -> check(datos["properties"]!!.jsonObject["hiddenByUser"]!!.jsonPrimitive.booleanOrNull == true)
                "repeatCell", "appendDimension", "updateSpreadsheetProperties" -> Unit
                else -> throw IOException("petición desconocida: $que")
            }
        }
        a.version++; Unit
    }
}
