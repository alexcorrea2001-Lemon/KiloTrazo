package io.github.alexcorrea2001lemon.kilotrazo.data.drive

import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.Celda
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class ApiGoogleTest {
    private val s = MockWebServer()
    private val renovaciones = ArrayList<Boolean>()
    private lateinit var api: ApiGoogle

    @Before fun empezar() { s.start(); api = ApiGoogle(OkHttpClient(), "app.prueba", { renovaciones += it; if (it) "t2" else "t1" }, s.url("/"), s.url("/")) }
    @After fun parar() = s.shutdown()

    private fun responder(cuerpo: String, codigo: Int = 200) = s.enqueue(MockResponse().setResponseCode(codigo).setBody(cuerpo))
    private fun error(codigo: Int, motivo: String, mensaje: String = "x") = responder("""{"error":{"code":$codigo,"message":"$mensaje","errors":[{"reason":"$motivo"}]}}""", codigo)
    private suspend fun falla(bloque: suspend () -> Unit): Exception { try { bloque() } catch (e: Exception) { return e }; fail("no ha fallado"); throw Error() }

    @Test fun pideOtroPermisoUnaSolaVez() = runBlocking {
        responder("", 401); responder("""{"user":{"emailAddress":"ana@example.com"}}""")
        assertEquals("ana@example.com", api.correo())
        assertEquals(listOf("Bearer t1", "Bearer t2"), List(2) { s.takeRequest().getHeader("Authorization") })
        responder("", 401); responder("", 401)
        assertTrue(falla { api.correo() } is NecesitaReconectar)
        assertEquals(listOf(false, true, false, true), renovaciones)
    }

    @Test fun losErroresSeEntienden() = runBlocking {
        error(403, "insufficientPermissions"); assertTrue(falla { api.correo() } is NecesitaReconectar)
        error(403, "storageQuotaExceeded"); assertEquals("No queda espacio en tu Google Drive.", falla { api.correo() }.message)
        error(403, "userRateLimitExceeded"); assertEquals("ocupado", (falla { api.correo() } as ErrorDrive).motivo)
        error(503, "backendError"); assertEquals("ocupado", (falla { api.correo() } as ErrorDrive).motivo)
        error(403, "accessNotConfigured", "Google Sheets API has not been used in project 1 before or it is disabled."); assertTrue(falla { api.correo() }.message!!.startsWith("Falta activar la API de Google Sheets"))
        responder("<html>vaya</html>", 418); assertEquals("Google ha respondido con un error (418).", falla { api.correo() }.message)
        responder("""{"error":{"code":400,"status":"INVALID_ARGUMENT","message":"m"}}""", 400); assertEquals("INVALID_ARGUMENT", (falla { api.correo() } as ErrorDrive).motivo)
    }

    @Test fun losArchivosQueNoEstan() = runBlocking {
        error(404, "notFound"); assertNull(api.archivo("a"))
        responder("""{"id":"a","name":"n","trashed":true}"""); assertNull(api.archivo("a"))
        responder("""{"id":"a","name":"n","modifiedTime":"m","parents":["p"],"trashed":false}"""); assertEquals(ArchivoDrive("a", "n", "m", "p"), api.archivo("a"))
        error(500, "x"); assertTrue(falla { api.archivo("a") } is ErrorDrive)
    }

    @Test fun buscaSoloLoSuyoYEnTodasLasPaginas() = runBlocking {
        responder("""{"nextPageToken":"dos","files":[{"id":"a","name":"1"}]}"""); responder("""{"files":[{"id":"b","name":"2"}]}""")
        assertEquals(listOf("a", "b"), api.propios(TipoArchivo.HOJA).map { it.id })
        val u = s.takeRequest().requestUrl!!
        assertEquals("appProperties has { key='app' and value='app.prueba' } and appProperties has { key='tipo' and value='HOJA' } and trashed = false", u.queryParameter("q"))
        assertEquals("dos", s.takeRequest().requestUrl!!.queryParameter("pageToken"))
    }

    @Test fun crearSubirYMover() = runBlocking {
        responder("""{"id":"n"}"""); assertEquals("n", api.crear("KiloTrazo", TipoArchivo.HOJA, "p"))
        assertEquals("""{"name":"KiloTrazo","mimeType":"application/vnd.google-apps.spreadsheet","parents":["p"],"appProperties":{"app":"app.prueba","tipo":"HOJA"}}""", s.takeRequest().body.readUtf8())
        responder("""{"id":"c"}"""); api.crear("copia", TipoArchivo.COPIA, "p", byteArrayOf(65, 66))
        s.takeRequest().let { r -> assertEquals("/upload/drive/v3/files", r.requestUrl!!.encodedPath); assertTrue(r.body.readUtf8().let { "\"tipo\":\"COPIA\"" in it && "\r\n\r\nAB\r\n" in it }) }
        responder("{}"); api.mover("x", "p", "q")
        s.takeRequest().let { r -> assertEquals(listOf("PATCH", "q", "p"), listOf(r.method, r.requestUrl!!.queryParameter("addParents"), r.requestUrl!!.queryParameter("removeParents"))) }
        api.mover("x", "q", "q"); assertEquals("ya estaba ahí", 0, s.requestCount - 3)
    }

    @Test fun laHoja() = runBlocking {
        responder("""{"sheets":[{"properties":{"sheetId":7,"title":"Peso"}},{"properties":{"title":"Otra"}}]}"""); assertEquals(mapOf("Peso" to 7, "Otra" to 0), api.pestanas("h"))
        assertEquals("/v4/spreadsheets/h", s.takeRequest().requestUrl!!.encodedPath)
        responder("""{"values":[["Fecha","Hora"],[47557,0.5,78.4,"2",true],[]]}""")
        assertEquals(listOf(listOf(Celda("Fecha"), Celda("Hora")), listOf(Celda("47557", true), Celda("0.5", true), Celda("78.4", true), Celda("2"), Celda("true")), emptyList()), api.leer("h", "Peso!A:E"))
        s.takeRequest().requestUrl!!.let { assertEquals("/v4/spreadsheets/h/values/Peso!A:E", it.encodedPath); assertEquals("UNFORMATTED_VALUE", it.queryParameter("valueRenderOption")) }
        responder("{}"); assertEquals(emptyList<List<Celda>>(), api.leer("h", "Peso!A:E")); s.takeRequest()
        responder("{}"); api.cambiar("h", JsonArray(emptyList())); assertEquals("/v4/spreadsheets/h:batchUpdate", s.takeRequest().path)
        responder("{}"); api.formula("h", "Resumen!A1", "=A1;\"b\"")
        s.takeRequest().let { assertEquals("PUT", it.method); assertEquals("""{"values":[["=A1;\"b\""]]}""", it.body.readUtf8()) }
    }
}
