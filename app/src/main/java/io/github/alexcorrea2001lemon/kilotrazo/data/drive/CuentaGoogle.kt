package io.github.alexcorrea2001lemon.kilotrazo.data.drive

import android.accounts.Account
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationRequest.Prompt
import com.google.android.gms.auth.api.identity.AuthorizationRequest.ResourceParameter
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

enum class MotivoError { SIN_CONEXION, CUENTA, OTRO }

sealed interface ResultadoConexion {
    /** [carpeta]: la que se ha elegido, si se pidió elegirla. */
    data class Conectado(val carpeta: String?) : ResultadoConexion
    /** Hay que enseñar una ventana de Google. */
    data class PideConsentimiento(val ventana: PendingIntent) : ResultadoConexion
    data object Cancelado : ResultadoConexion
    /** [motivo]: para decidir si vale la pena volver a intentarlo solo o hay que pedir permiso otra vez. */
    data class Error(val mensaje: String, val motivo: MotivoError = MotivoError.OTRO) : ResultadoConexion
}

/** El permiso de Google. En las pruebas, uno de mentira. */
interface PermisoGoogle {
    suspend fun conectar(correo: String?, elegirCarpeta: Boolean): ResultadoConexion
    /** Lo que ha pasado en la ventana de Google. */
    suspend fun resultado(datos: Intent?): ResultadoConexion
    /** Para trabajar en segundo plano, sin enseñar nada. */
    suspend fun token(correo: String?, renovar: Boolean): String
    fun olvidar()
}

/**
 * Permiso de Google solo para lo que crea la app y la carpeta que se elija (`drive.file`). No hace falta ningún identificador en el
 * código: Google reconoce la app por su paquete y su firma. El permiso vive en memoria: nunca se guarda.
 */
@Singleton
class CuentaGoogle @Inject constructor(@ApplicationContext private val context: Context) : PermisoGoogle {
    private val cliente get() = Identity.getAuthorizationClient(context)
    @Volatile private var ultimo: String? = null

    private fun peticion(correo: String?, elegirCarpeta: Boolean) = AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope("https://www.googleapis.com/auth/drive.file")))
        .apply {
            if (correo != null) setAccount(Account(correo, "com.google"))
            // Sin decir la cuenta, que se pueda elegir: si no, Google usa la de la última vez.
            val ventana = (if (correo == null) Prompt.SELECT_ACCOUNT else Prompt.NOT_SET) or (if (elegirCarpeta) Prompt.CONSENT else Prompt.NOT_SET)
            if (ventana != Prompt.NOT_SET) setPrompt(ventana)
            if (elegirCarpeta) {
                setOptOutIncludingGrantedScopes(true)
                addResourceParameter(ResourceParameter.PICKER_OAUTH_TRIGGER, "true")
                addResourceParameter(ResourceParameter.PICKER_ALLOW_FOLDER_SELECTION, "true")
                addResourceParameter(ResourceParameter.PICKER_MIMETYPES, "application/vnd.google-apps.folder")
            }
        }.build()

    override suspend fun conectar(correo: String?, elegirCarpeta: Boolean): ResultadoConexion = seguro { leer(cliente.authorize(peticion(correo, elegirCarpeta)).await()) }

    override suspend fun resultado(datos: Intent?): ResultadoConexion = seguro { leer(cliente.getAuthorizationResultFromIntent(datos)) }

    private fun leer(r: AuthorizationResult): ResultadoConexion {
        val ventana = r.pendingIntent
        if (r.hasResolution() && ventana != null) return ResultadoConexion.PideConsentimiento(ventana)
        ultimo = r.accessToken ?: return ResultadoConexion.Error("Google no ha dado permiso.")
        return ResultadoConexion.Conectado(r.tokenResponseParams?.getString("picked_file_ids")?.split(',')?.firstOrNull { it.isNotBlank() }?.trim())
    }

    override suspend fun token(correo: String?, renovar: Boolean): String {
        ultimo?.let { t -> if (!renovar) return t else runCatching { cliente.clearToken(ClearTokenRequest.builder().setToken(t).build()).await() } }
        ultimo = null
        return when (val r = conectar(correo, elegirCarpeta = false)) {
            is ResultadoConexion.Conectado -> ultimo ?: throw NecesitaReconectar()
            is ResultadoConexion.PideConsentimiento, ResultadoConexion.Cancelado -> throw NecesitaReconectar()
            is ResultadoConexion.Error -> throw when (r.motivo) {
                MotivoError.CUENTA -> NecesitaReconectar()
                MotivoError.SIN_CONEXION -> ErrorDrive(0, "ocupado", r.mensaje)
                MotivoError.OTRO -> ErrorDrive(0, "cuenta", r.mensaje)
            }
        }
    }

    override fun olvidar() { ultimo = null }

    private suspend fun seguro(bloque: suspend () -> ResultadoConexion): ResultadoConexion = try {
        bloque()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val codigo = (e as? ApiException)?.statusCode
        when {
            codigo == CommonStatusCodes.CANCELED -> ResultadoConexion.Cancelado
            codigo == CommonStatusCodes.DEVELOPER_ERROR || "UNREGISTERED_ON_API_CONSOLE" in e.message.orEmpty() ->
                ResultadoConexion.Error("Google no reconoce esta app. Falta crearla en Google Cloud, o se acaba de crear y hay que esperar unos minutos.")
            codigo == CommonStatusCodes.NETWORK_ERROR || codigo == CommonStatusCodes.TIMEOUT -> ResultadoConexion.Error("No hay conexión.", MotivoError.SIN_CONEXION)
            codigo == CommonStatusCodes.SIGN_IN_REQUIRED || codigo == CommonStatusCodes.INVALID_ACCOUNT || codigo == CommonStatusCodes.RESOLUTION_REQUIRED ->
                ResultadoConexion.Error("Google ya no encuentra esa cuenta en el móvil.", MotivoError.CUENTA)
            else -> ResultadoConexion.Error("No se ha podido conectar con Google${codigo?.let { " (código $it)" }.orEmpty()}.")
        }
    }
}
