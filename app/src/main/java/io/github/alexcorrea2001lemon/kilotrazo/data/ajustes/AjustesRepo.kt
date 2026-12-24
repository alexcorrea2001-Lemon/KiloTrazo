package io.github.alexcorrea2001lemon.kilotrazo.data.ajustes

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.AjustesDto
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.LIMITES_ALTURA
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Acento
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.FormaTarjetas
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Logo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.ModoAcento
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.TamanoTexto
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Tema
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.TipoLetra
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class Ajustes(
    val tema: Tema = Tema.AUTOMATICO,
    val modoAcento: ModoAcento = ModoAcento.PALETA,
    val acento: Acento = Acento.POR_DEFECTO,
    val acentoPersonalizado: Long = Acento.POR_DEFECTO.argb,
    val icono: Logo = Logo.BASCULA,
    val unidadPeso: UnidadPeso = UnidadPeso.KG,
    val unidadLongitud: UnidadLongitud = UnidadLongitud.CM,
    val tamanoTexto: TamanoTexto = TamanoTexto.NORMAL,
    /** Décimas de milímetro; null si no se ha dicho: entonces no hay IMC. */
    val altura: Int? = null,
    val modoDiscreto: Boolean = false,
    val actualizacionesSoloWifi: Boolean = true,
    val buscarActualizaciones: Boolean = true,
    val bienvenidaVista: Boolean = false,
    val versionDisponible: String? = null,
    val bloqueo: Boolean = false,
    val vibracion: Boolean = true,
    val compacto: Boolean = false,
    val formaTarjetas: FormaTarjetas = FormaTarjetas.NORMAL,
    /** Valores mostrados con la huella: se vuelven a ocultar al salir de la app. */
    val discretoTemporal: Boolean = false,
    val letra: TipoLetra = TipoLetra.KILOTRAZO,
    /** Fondo y tarjetas con un toque del color de la app. */
    val tinteFondo: Boolean = false,
    /** Cuánto tiempo fuera de la app antes de pedir otra vez la huella. */
    val bloqueoTras: BloqueoTras = BloqueoTras.UN_MINUTO,
    /** Impide capturas de pantalla y oculta KiloTrazo en la lista de apps recientes. */
    val ocultarEnRecientes: Boolean = false,
)

/** Tiempo fuera de la app tras el que se vuelve a pedir la identidad. */
enum class BloqueoTras(val nombre: String, val ms: Long) {
    AL_INSTANTE("Al instante", 0L),
    UN_MINUTO("1 minuto", 60_000L),
    CINCO_MINUTOS("5 minutos", 300_000L),
    QUINCE_MINUTOS("15 minutos", 900_000L),
}

private val Context.almacen: DataStore<Preferences> by preferencesDataStore(name = "ajustes")

@Singleton
class AjustesRepo internal constructor(private val store: DataStore<Preferences>) {
    @Inject constructor(@ApplicationContext context: Context) : this(context.almacen)

    private object K {
        val tema = stringPreferencesKey("tema")
        val modoAcento = stringPreferencesKey("modo_acento")
        val acento = stringPreferencesKey("acento")
        val acentoPersonalizado = longPreferencesKey("acento_personalizado")
        val icono = stringPreferencesKey("icono")
        val unidadPeso = stringPreferencesKey("unidad_peso")
        val unidadLongitud = stringPreferencesKey("unidad_longitud")
        val tamanoTexto = stringPreferencesKey("tamano_texto")
        val modoDiscreto = booleanPreferencesKey("modo_discreto")
        val altura = intPreferencesKey("altura")
        val soloWifi = booleanPreferencesKey("actualizar_solo_wifi")
        val buscar = booleanPreferencesKey("buscar_actualizaciones")
        val bienvenida = booleanPreferencesKey("bienvenida_vista")
        val versionDisponible = stringPreferencesKey("version_disponible")
        val copiaLocal = longPreferencesKey("ultima_copia_local")
        val bloqueo = booleanPreferencesKey("bloqueo")
        val mantenimiento = longPreferencesKey("ultimo_mantenimiento")
        val vibracion = booleanPreferencesKey("vibracion")
        val compacto = booleanPreferencesKey("compacto")
        val formaTarjetas = stringPreferencesKey("forma_tarjetas")
        val discretoTemporal = booleanPreferencesKey("discreto_temporal")
        val letra = stringPreferencesKey("letra")
        val tinteFondo = booleanPreferencesKey("tinte_fondo")
        val bloqueoTras = stringPreferencesKey("bloqueo_tras")
        val ocultarEnRecientes = booleanPreferencesKey("ocultar_en_recientes")
    }

    val ajustes: Flow<Ajustes> = store.data.map { p ->
        val d = Ajustes()
        Ajustes(
            tema = enumO(p[K.tema], d.tema),
            modoAcento = enumO(p[K.modoAcento], d.modoAcento),
            acento = enumO(p[K.acento], d.acento),
            acentoPersonalizado = p[K.acentoPersonalizado] ?: d.acentoPersonalizado,
            icono = enumO(p[K.icono], d.icono),
            unidadPeso = enumO(p[K.unidadPeso], d.unidadPeso),
            unidadLongitud = enumO(p[K.unidadLongitud], d.unidadLongitud),
            tamanoTexto = enumO(p[K.tamanoTexto], d.tamanoTexto),
            modoDiscreto = p[K.modoDiscreto] ?: d.modoDiscreto,
            altura = p[K.altura]?.takeIf { it in LIMITES_ALTURA },
            actualizacionesSoloWifi = p[K.soloWifi] ?: d.actualizacionesSoloWifi,
            buscarActualizaciones = p[K.buscar] ?: d.buscarActualizaciones,
            bienvenidaVista = p[K.bienvenida] ?: d.bienvenidaVista,
            versionDisponible = p[K.versionDisponible],
            bloqueo = p[K.bloqueo] ?: d.bloqueo,
            vibracion = p[K.vibracion] ?: d.vibracion,
            compacto = p[K.compacto] ?: d.compacto,
            formaTarjetas = enumO(p[K.formaTarjetas], d.formaTarjetas),
            discretoTemporal = p[K.discretoTemporal] ?: d.discretoTemporal,
            letra = enumO(p[K.letra], d.letra),
            tinteFondo = p[K.tinteFondo] ?: d.tinteFondo,
            bloqueoTras = enumO(p[K.bloqueoTras], d.bloqueoTras),
            ocultarEnRecientes = p[K.ocultarEnRecientes] ?: d.ocultarEnRecientes,
        )
    }

    /** Aunque se cierre la pantalla justo después de tocar un ajuste, se guarda. */
    private suspend fun editar(cambio: suspend (MutablePreferences) -> Unit) = withContext(NonCancellable) { store.edit(cambio) }

    suspend fun tema(t: Tema) = editar { it[K.tema] = t.name }
    suspend fun acento(a: Acento) = editar { it[K.acento] = a.name; it[K.modoAcento] = ModoAcento.PALETA.name }
    suspend fun acentoPersonalizado(argb: Long) = editar { it[K.acentoPersonalizado] = argb; it[K.modoAcento] = ModoAcento.PERSONALIZADO.name }
    suspend fun acentoFondoPantalla() = editar { it[K.modoAcento] = ModoAcento.FONDO_PANTALLA.name }
    suspend fun icono(l: Logo) = editar { it[K.icono] = l.name }
    suspend fun unidadPeso(u: UnidadPeso) = editar { it[K.unidadPeso] = u.name }
    suspend fun unidadLongitud(u: UnidadLongitud) = editar { it[K.unidadLongitud] = u.name }
    suspend fun tamanoTexto(t: TamanoTexto) = editar { it[K.tamanoTexto] = t.name }
    /** null la quita. */
    suspend fun altura(v: Int?) = editar { if (v == null) it.remove(K.altura) else it[K.altura] = v }
    suspend fun modoDiscreto(v: Boolean) = editar { it[K.modoDiscreto] = v; it[K.discretoTemporal] = false }
    suspend fun actualizacionesSoloWifi(v: Boolean) = editar { it[K.soloWifi] = v }
    suspend fun buscarActualizaciones(v: Boolean) = editar { it[K.buscar] = v }
    suspend fun bloqueo(v: Boolean) = editar { it[K.bloqueo] = v }

    suspend fun letra(l: TipoLetra) = editar { it[K.letra] = l.name }
    suspend fun tinteFondo(v: Boolean) = editar { it[K.tinteFondo] = v }
    suspend fun bloqueoTras(b: BloqueoTras) = editar { it[K.bloqueoTras] = b.name }
    suspend fun ocultarEnRecientes(v: Boolean) = editar { it[K.ocultarEnRecientes] = v }

    /** Lo que viaja en las copias: aspecto, unidades y altura. El bloqueo y la privacidad son de cada móvil y no se tocan. */
    suspend fun restaurar(d: AjustesDto) = editar { p ->
        fun poner(k: Preferences.Key<String>, v: String?) { if (v != null) p[k] = v }
        poner(K.tema, d.tema); poner(K.modoAcento, d.modoAcento); poner(K.acento, d.acento); poner(K.icono, d.icono)
        poner(K.letra, d.letra); poner(K.tamanoTexto, d.tamanoTexto); poner(K.formaTarjetas, d.formaTarjetas)
        poner(K.unidadPeso, d.unidadPeso); poner(K.unidadLongitud, d.unidadLongitud)
        d.altura?.let { p[K.altura] = it }
        d.acentoPersonalizado?.let { p[K.acentoPersonalizado] = it }
        d.tinteFondo?.let { p[K.tinteFondo] = it }; d.compacto?.let { p[K.compacto] = it }; d.vibracion?.let { p[K.vibracion] = it }
    }

    suspend fun vibracion(v: Boolean) = editar { it[K.vibracion] = v }
    suspend fun compacto(v: Boolean) = editar { it[K.compacto] = v }
    suspend fun formaTarjetas(f: FormaTarjetas) = editar { it[K.formaTarjetas] = f.name }

    /** Muestra los valores hasta salir de la app (tras pedir la huella). */
    suspend fun mostrarValoresTemporal() = editar { it[K.modoDiscreto] = false; it[K.discretoTemporal] = true }

    /** Al salir de la app: si se mostraron con la huella, se vuelven a ocultar. */
    suspend fun volverADiscretoSiTemporal() = editar {
        if (it[K.discretoTemporal] == true) { it[K.modoDiscreto] = true; it[K.discretoTemporal] = false }
    }

    /** Día (epoch) de la última copia guardada en archivo. */
    val ultimaCopia: Flow<Long?> = store.data.map { it[K.copiaLocal] }
    suspend fun ultimaCopiaLocal(dia: Long) = editar { it[K.copiaLocal] = dia }

    suspend fun ultimoMantenimiento(): Long? = store.data.first()[K.mantenimiento]
    suspend fun ultimoMantenimiento(dia: Long) = editar { it[K.mantenimiento] = dia }



    suspend fun bienvenidaVista() = editar { it[K.bienvenida] = true }
    suspend fun versionDisponible(v: String?) = editar { if (v == null) it.remove(K.versionDisponible) else it[K.versionDisponible] = v }

    private inline fun <reified E : Enum<E>> enumO(v: String?, d: E): E =
        v?.let { s -> enumValues<E>().firstOrNull { it.name == s } } ?: d
}
