package io.github.alexcorrea2001lemon.kilotrazo.data.drive

import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.CambioHoja
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.Celda
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.TITULOS
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.celdas
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonArrayBuilder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.time.ZoneId

/** Cómo es la hoja de Google y cómo se escribe en ella. */
object HojaPesos {
    const val PESTANA = "Peso"
    const val RESUMEN = "Resumen"
    /** Lo que se añada a la derecha de estas columnas no se lee ni se cambia. Pero al borrar un peso se borra su fila entera. */
    const val RANGO = "Peso!A:E"
    private const val COLUMNA_ID = 4

    /** La consulta crece sola con los meses. Con las columnas enteras, insertar una fila arriba no la descuadra. Va en español: los argumentos se separan con punto y coma. */
    const val FORMULA_RESUMEN = "=IFERROR(QUERY(Peso!A:C;\"select year(A), month(A)+1, avg(C), min(C), max(C), count(C) where A is not null group by year(A), month(A)+1 " +
        "order by year(A) desc, month(A)+1 desc label year(A) 'Año', month(A)+1 'Mes', avg(C) 'Media (kg)', min(C) 'Mínimo (kg)', max(C) 'Máximo (kg)', count(C) 'Registros'\";1);\"\")"

    /** Formato de las tres primeras columnas: fecha, hora y peso. */
    private val FORMATOS = listOf("DATE" to "dd/mm/yyyy", "TIME" to "hh:mm", "NUMBER" to "0.0##")

    /** Prepara la pestaña «Peso» en una hoja recién creada, o la repone si se ha borrado. [conResumen]: también la de resumen. */
    fun preparar(pestanas: Map<String, Int>, recien: Boolean, conResumen: Boolean): JsonArray = buildJsonArray {
        if (recien) peticion("updateSpreadsheetProperties") {
            putJsonObject("properties") { put("locale", "es_ES"); put("timeZone", ZoneId.systemDefault().id) }
            put("fields", "locale,timeZone")
        }
        var libre = (pestanas.values.maxOrNull() ?: 0) + 1
        // Una hoja nueva trae una pestaña vacía: se aprovecha.
        val peso = pestanas[PESTANA] ?: if (recien && pestanas.size == 1) pestanas.values.single() else libre++
        if (PESTANA !in pestanas) {
            val propiedades: JsonObjectBuilder.() -> Unit = { put("sheetId", peso); put("title", PESTANA); putJsonObject("gridProperties") { put("frozenRowCount", 1) } }
            if (peso in pestanas.values) peticion("updateSheetProperties") { putJsonObject("properties", propiedades); put("fields", "title,gridProperties.frozenRowCount") }
            else peticion("addSheet") { putJsonObject("properties", propiedades) }
        }
        titulos(peso, TITULOS)
        negrita(peso)
        FORMATOS.forEachIndexed { i, f -> formato(peso, i, f) }
        peticion("updateDimensionProperties") {
            putJsonObject("range") { put("sheetId", peso); put("dimension", "COLUMNS"); put("startIndex", COLUMNA_ID); put("endIndex", COLUMNA_ID + 1) }
            putJsonObject("properties") { put("hiddenByUser", true) }
            put("fields", "hiddenByUser")
        }
        if (conResumen && RESUMEN !in pestanas) {
            val id = libre
            peticion("addSheet") { putJsonObject("properties") { put("sheetId", id); put("title", RESUMEN); putJsonObject("gridProperties") { put("frozenRowCount", 1) } } }
            negrita(id)
            for (c in 2..4) formato(id, c, "NUMBER" to "0.0")
        }
    }

    /** Todos los cambios en una sola petición: Google los aplica enteros o no aplica ninguno. */
    fun cambios(peso: Int, cambios: List<CambioHoja>): JsonArray = buildJsonArray {
        fun escribir(fila: Int, columna: Int, valores: List<Celda>) = peticion("updateCells") {
            putJsonObject("start") { put("sheetId", peso); put("rowIndex", fila - 1); put("columnIndex", columna) }
            putJsonArray("rows") { fila(valores, conFormato = false) }
            put("fields", "userEnteredValue")
        }
        for (c in cambios) when (c) {
            is CambioHoja.Poner -> escribir(c.fila, 0, c.peso.celdas(c.id))
            is CambioHoja.Id -> escribir(c.fila, COLUMNA_ID, listOf(Celda(c.id)))
            else -> Unit
        }
        val altas = cambios.filterIsInstance<CambioHoja.Anadir>()
        if (altas.isNotEmpty()) peticion("appendCells") {
            put("sheetId", peso)
            putJsonArray("rows") { altas.forEach { fila(it.peso.celdas(it.id), conFormato = true) } }
            put("fields", "userEnteredValue,userEnteredFormat.numberFormat")
        }
        val borradas = cambios.filterIsInstance<CambioHoja.Borrar>()
        // Google no deja una hoja sin filas: se reponen en blanco al final las que se van a quitar.
        if (borradas.isNotEmpty()) peticion("appendDimension") { put("sheetId", peso); put("dimension", "ROWS"); put("length", borradas.size) }
        for (b in borradas.sortedByDescending { it.fila }) peticion("deleteDimension") {
            putJsonObject("range") { put("sheetId", peso); put("dimension", "ROWS"); put("startIndex", b.fila - 1); put("endIndex", b.fila) }
        }
    }

    private fun JsonArrayBuilder.peticion(nombre: String, datos: JsonObjectBuilder.() -> Unit) { addJsonObject { putJsonObject(nombre, datos) } }

    private fun JsonArrayBuilder.fila(valores: List<Celda>, conFormato: Boolean) {
        addJsonObject {
            putJsonArray("values") {
                valores.forEachIndexed { i, c ->
                    addJsonObject {
                        // Como valor y nunca como fórmula: una nota que empiece por «=» sigue siendo texto.
                        if (c.texto.isNotEmpty()) putJsonObject("userEnteredValue") { if (c.esNumero) put("numberValue", JsonPrimitive(c.texto.toBigDecimal())) else put("stringValue", c.texto) }
                        FORMATOS.getOrNull(i)?.takeIf { conFormato }?.let { f -> putJsonObject("userEnteredFormat") { put("numberFormat", numero(f)) } }
                    }
                }
            }
        }
    }

    private fun numero(f: Pair<String, String>): JsonObject = buildJsonObject { put("type", f.first); put("pattern", f.second) }

    private fun JsonArrayBuilder.titulos(hoja: Int, textos: List<String>) = peticion("updateCells") {
        putJsonObject("start") { put("sheetId", hoja); put("rowIndex", 0); put("columnIndex", 0) }
        putJsonArray("rows") { fila(textos.map { Celda(it) }, conFormato = false) }
        put("fields", "userEnteredValue")
    }

    private fun JsonArrayBuilder.negrita(hoja: Int) = peticion("repeatCell") {
        putJsonObject("range") { put("sheetId", hoja); put("startRowIndex", 0); put("endRowIndex", 1) }
        putJsonObject("cell") { putJsonObject("userEnteredFormat") { putJsonObject("textFormat") { put("bold", JsonPrimitive(true)) } } }
        put("fields", "userEnteredFormat.textFormat.bold")
    }

    private fun JsonArrayBuilder.formato(hoja: Int, columna: Int, f: Pair<String, String>) = peticion("repeatCell") {
        putJsonObject("range") { put("sheetId", hoja); put("startRowIndex", 1); put("startColumnIndex", columna); put("endColumnIndex", columna + 1) }
        putJsonObject("cell") { putJsonObject("userEnteredFormat") { put("numberFormat", numero(f)) } }
        put("fields", "userEnteredFormat.numberFormat")
    }
}
