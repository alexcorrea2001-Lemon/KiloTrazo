package io.github.alexcorrea2001lemon.kilotrazo.data.drive

import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.Celda
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Llamadas a Drive v3 y Sheets v4 sin las bibliotecas de Google, para que el APK no crezca. [token] da el permiso; si Google lo
 * rechaza se pide otro una sola vez. [app] distingue los archivos de esta app de los de la app de prueba.
 */
class ApiGoogle(
    private val cliente: OkHttpClient,
    private val app: String,
    private val token: suspend (renovar: Boolean) -> String,
    private val drive: HttpUrl = "https://www.googleapis.com/".toHttpUrl(),
    private val sheets: HttpUrl = "https://sheets.googleapis.com/".toHttpUrl(),
) : Nube {
    private val json = Json { ignoreUnknownKeys = true }
    private val tipoJson = "application/json; charset=utf-8".toMediaType()
    private fun cuerpo(o: JsonElement) = o.toString().toRequestBody(tipoJson)

    private suspend fun llamar(url: HttpUrl, preparar: Request.Builder.() -> Unit = {}): ByteArray = withContext(Dispatchers.IO) {
        for (intento in 0..1) {
            val peticion = Request.Builder().url(url).apply(preparar).header("Authorization", "Bearer ${token(intento > 0)}").build()
            cliente.newCall(peticion).execute().use { r ->
                val bytes = r.body?.bytes() ?: ByteArray(0)
                if (r.isSuccessful) return@withContext bytes
                if (r.code != 401) throw error(r.code, String(bytes))
            }
        }
        throw NecesitaReconectar()
    }

    private suspend fun objeto(url: HttpUrl, preparar: Request.Builder.() -> Unit = {}): JsonObject = json.parseToJsonElement(String(llamar(url, preparar))).jsonObject

    private fun error(codigo: Int, texto: String): Exception {
        val e = runCatching { json.parseToJsonElement(texto).jsonObject["error"]!!.jsonObject }.getOrNull()
        val motivo = runCatching { e!!["errors"]!!.jsonArray.first().jsonObject["reason"]!!.jsonPrimitive.content }.getOrNull() ?: e?.get("status")?.let { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()
        val detalle = e?.get("message")?.let { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()
        return when {
            motivo == "insufficientPermissions" || motivo == "authError" -> NecesitaReconectar()
            "has not been used in project" in detalle || "is disabled" in detalle ->
                ErrorDrive(codigo, "api_sin_activar", "Falta activar la API de ${if ("sheets" in detalle.lowercase()) "Google Sheets" else "Google Drive"} en Google Cloud. Si acabas de hacerlo, espera unos minutos.")
            motivo == "storageQuotaExceeded" -> ErrorDrive(codigo, motivo, "No queda espacio en tu Google Drive.")
            codigo == 429 || codigo >= 500 || motivo in DEMASIADO -> ErrorDrive(codigo, "ocupado", "Google no responde ahora. Se intentará más tarde.")
            else -> ErrorDrive(codigo, motivo, "Google ha respondido con un error ($codigo${if (motivo.isEmpty()) "" else ", $motivo"}).")
        }
    }

    // ---- Drive

    private fun archivos(id: String? = null) = drive.newBuilder().addPathSegments("drive/v3/files").apply { if (id != null) addPathSegment(id) }

    private fun leerArchivo(o: JsonObject) = ArchivoDrive(o.texto("id")!!, o.texto("name").orEmpty(), o.texto("modifiedTime"), (o["parents"] as? JsonArray)?.firstOrNull()?.jsonPrimitive?.content)
    private fun JsonObject.texto(clave: String) = (get(clave) as? JsonPrimitive)?.contentOrNull

    override suspend fun correo(): String? =
        objeto(drive.newBuilder().addPathSegments("drive/v3/about").addQueryParameter("fields", "user(emailAddress)").build())["user"]?.jsonObject?.texto("emailAddress")

    override suspend fun archivo(id: String): ArchivoDrive? = try {
        objeto(archivos(id).addQueryParameter("fields", "$CAMPOS,trashed").build()).takeIf { it["trashed"]?.jsonPrimitive?.booleanOrNull != true }?.let(::leerArchivo)
    } catch (e: ErrorDrive) {
        if (e.codigo == 404) null else throw e
    }

    override suspend fun propios(tipo: TipoArchivo): List<ArchivoDrive> {
        val salida = ArrayList<ArchivoDrive>()
        var pagina: String? = null
        do {
            val o = objeto(
                archivos().addQueryParameter("q", "${tiene("app", app)} and ${tiene("tipo", tipo.name)} and trashed = false")
                    .addQueryParameter("orderBy", "createdTime desc").addQueryParameter("fields", "nextPageToken,files($CAMPOS)").addQueryParameter("pageSize", "200")
                    .apply { pagina?.let { addQueryParameter("pageToken", it) } }.build(),
            )
            o["files"]?.jsonArray?.mapTo(salida) { leerArchivo(it.jsonObject) }
            pagina = o.texto("nextPageToken")
        } while (pagina != null)
        return salida
    }

    private fun tiene(clave: String, valor: String) = "appProperties has { key='$clave' and value='$valor' }"

    override suspend fun crear(nombre: String, tipo: TipoArchivo, padre: String?, bytes: ByteArray?): String {
        val datos = buildJsonObject {
            put("name", nombre)
            when (tipo) { TipoArchivo.HOJA -> put("mimeType", MIME_HOJA); TipoArchivo.CARPETA, TipoArchivo.COPIAS -> put("mimeType", MIME_CARPETA); TipoArchivo.COPIA -> Unit }
            if (padre != null) putJsonArray("parents") { add(padre) }
            putJsonObject("appProperties") { put("app", app); put("tipo", tipo.name) }
        }
        if (bytes == null) return objeto(archivos().addQueryParameter("fields", "id").build()) { post(cuerpo(datos)) }.texto("id")!!
        val partes = MultipartBody.Builder().setType("multipart/related".toMediaType())
            .addPart(cuerpo(datos)).addPart(bytes.toRequestBody("application/octet-stream".toMediaType())).build()
        val url = drive.newBuilder().addPathSegments("upload/drive/v3/files").addQueryParameter("uploadType", "multipart").addQueryParameter("fields", "id").build()
        return objeto(url) { post(partes) }.texto("id")!!
    }

    override suspend fun mover(id: String, desde: String?, a: String) {
        if (desde == a) return
        llamar(archivos(id).addQueryParameter("addParents", a).apply { if (desde != null) addQueryParameter("removeParents", desde) }.addQueryParameter("fields", "id").build()) { patch(cuerpo(JsonObject(emptyMap()))) }
    }

    override suspend fun descargar(id: String): ByteArray = llamar(archivos(id).addQueryParameter("alt", "media").build())
    override suspend fun borrar(id: String) { llamar(archivos(id).build()) { delete() } }

    // ---- Sheets

    /** Los dos puntos de «:batchUpdate» no deben ir codificados. */
    private fun hoja(id: String, resto: String = "") = sheets.newBuilder().addPathSegments("v4/spreadsheets/").addEncodedPathSegments(id + resto)

    override suspend fun pestanas(hoja: String): Map<String, Int> =
        objeto(hoja(hoja).addQueryParameter("fields", "sheets.properties(sheetId,title)").build())["sheets"]!!.jsonArray
            .associate { s -> s.jsonObject["properties"]!!.jsonObject.let { it.texto("title")!! to (it["sheetId"]?.jsonPrimitive?.int ?: 0) } }

    override suspend fun leer(hoja: String, rango: String): List<List<Celda>> {
        val url = hoja(hoja, "/values/").addPathSegment(rango).addQueryParameter("valueRenderOption", "UNFORMATTED_VALUE").addQueryParameter("dateTimeRenderOption", "SERIAL_NUMBER").build()
        return objeto(url)["values"]?.jsonArray?.map { f -> f.jsonArray.map { celda(it.jsonPrimitive) } }.orEmpty()
    }

    private fun celda(p: JsonPrimitive) = when {
        p is JsonNull -> Celda("")
        p.isString || p.booleanOrNull != null -> Celda(p.content)
        else -> Celda(p.content, esNumero = true)
    }

    override suspend fun cambiar(hoja: String, peticiones: JsonArray) { llamar(hoja(hoja, ":batchUpdate").build()) { post(cuerpo(buildJsonObject { put("requests", peticiones) })) } }

    override suspend fun formula(hoja: String, celda: String, formula: String) {
        val valor = buildJsonObject { putJsonArray("values") { add(JsonArray(listOf(JsonPrimitive(formula)))) } }
        llamar(hoja(hoja, "/values/").addPathSegment(celda).addQueryParameter("valueInputOption", "USER_ENTERED").build()) { put(cuerpo(valor)) }
    }

    private companion object {
        const val CAMPOS = "id,name,modifiedTime,parents"
        const val MIME_CARPETA = "application/vnd.google-apps.folder"
        const val MIME_HOJA = "application/vnd.google-apps.spreadsheet"
        val DEMASIADO = setOf("rateLimitExceeded", "userRateLimitExceeded", "sharingRateLimitExceeded")
    }
}
