package io.github.alexcorrea2001lemon.kilotrazo.ui.estadisticas

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PesosRepo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.ClasePeriodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Punto
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.ResumenPeriodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.TIPO_IMC
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Tira
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.aTexto
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.agrupacionPara
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.agrupacionesPara
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.anterior
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.clase
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.convertir
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.desdeInicio
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.diferencia
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.imcMilesimas
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.media
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.periodoDe
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.rango
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.resumir
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.siguiente
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.tiras
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.TIPO_PESO
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaBreve
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaCorta
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoPeriodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Formato
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.formato
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.DatosGrafica
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.datosGrafica
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class ResumenUi(
    val media: String, val minimo: String, val minimoFecha: String, val maximo: String, val maximoFecha: String,
    /** null con un solo registro. */
    val cambio: String?, val registros: Int,
    /** El [cambio] en tanto por ciento. */
    val porcentaje: String? = null,
    /** Dónde cae la media entre el mínimo (0) y el máximo (1); null si son iguales. */
    val sitioMedia: Float? = null,
)

/** [otro], [diferenciaMedia] y [tiras] (la época que se mira y la otra) son null si alguna de las dos no tiene registros. */
data class ComparacionUi(val periodo: Periodo, val titulo: String, val otro: ResumenUi?, val diferenciaMedia: String?, val tiras: Pair<Tira, Tira>?)
data class GlobalUi(val desdeInicio: String, val porcentaje: String, val primeraFecha: String, val ultimaFecha: String)

data class EstadisticasUi(
    val cargando: Boolean = true,
    /** Peso y, con altura, IMC: id y nombre. Vacía si aún no hay registros. */
    val tipos: List<Pair<String, String>> = emptyList(),
    val tipo: String = TIPO_PESO,
    val periodo: Periodo = Periodo.Todo,
    val titulo: String = "",
    val agrupacion: Agrupacion = Agrupacion.DIA,
    val agrupaciones: List<Agrupacion> = emptyList(),
    val grafica: DatosGrafica? = null,
    val resumen: ResumenUi? = null,
    /** null mientras no se pida. */
    val comparado: ComparacionUi? = null,
    /** Con qué se compara si no se elige otra cosa; null en «Todo». */
    val sugerido: Periodo? = null,
    /** null en «Todo»: sería repetir el resumen. */
    val global: GlobalUi? = null,
    val hayAnterior: Boolean = false,
    val haySiguiente: Boolean = false,
    /** Fecha del primer registro de este tipo. */
    val primero: LocalDate = LocalDate.ofEpochDay(0),
    val hoy: LocalDate = LocalDate.ofEpochDay(0),
)

/** Lo que ha elegido la persona. Todo null: el mes de hoy, sin comparar. */
private data class Eleccion(val tipo: String?, val periodo: Periodo?, val agrupacion: Agrupacion?, val comparar: Periodo?)

@HiltViewModel
class EstadisticasViewModel @Inject constructor(
    private val guardado: SavedStateHandle,
    pesos: PesosRepo,
    ajustes: AjustesRepo,
    private val reloj: Reloj,
) : ViewModel() {
    private data class Serie(val id: String, val nombre: String, val puntos: List<Punto>)

    private val hoy = MutableStateFlow(reloj.hoy())
    fun alVolver() { hoy.value = reloj.hoy() }

    private val eleccion = MutableStateFlow(
        Eleccion(guardado[TIPO], periodoDe(guardado[PERIODO]), guardado.get<String>(AGRUPACION)?.let { a -> Agrupacion.entries.firstOrNull { it.name == a } }, periodoDe(guardado[COMPARAR])),
    )

    /** El peso y, si se sabe la altura, el IMC de cada peso con esa altura. */
    private val series = combine(pesos.pesos(), ajustes.ajustes) { ps, a ->
        val peso = ps.map { Punto(it.fecha, it.gramos) }
        if (ps.isEmpty()) emptyList() else listOfNotNull(Serie(TIPO_PESO, "Peso", peso), a.altura?.let { h -> Serie(TIPO_IMC, "IMC", peso.map { it.copy(valor = imcMilesimas(it.valor, h)) }) })
    }

    val ui: StateFlow<EstadisticasUi> = combine(series, eleccion, ajustes.ajustes, hoy) { series, e, a, hoy -> calcular(series, e, a.formato(), hoy) }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadisticasUi())

    private fun calcular(series: List<Serie>, e: Eleccion, f: Formato, hoy: LocalDate): EstadisticasUi {
        val serie = series.firstOrNull { it.id == e.tipo } ?: series.firstOrNull() ?: return EstadisticasUi(cargando = false, hoy = hoy)
        val puntos = serie.puntos
        val primero = puntos.minOf { it.fecha }
        val periodo = e.periodo ?: mesDeHoy(hoy)
        val rango = periodo.rango(primero, hoy)
        val visible = rango.start..maxOf(rango.start, minOf(rango.endInclusive, hoy))
        val agrupaciones = agrupacionesPara(visible)
        val agrupacion = e.agrupacion?.takeIf { it in agrupaciones } ?: agrupacionPara(visible)
        val resumen = resumir(puntos, rango)
        // Si al moverse se llega al mismo con el que se comparaba, se pasa al de antes.
        val otro = e.comparar?.let { c -> c.takeIf { it != periodo } ?: periodo.anterior() }
        return EstadisticasUi(
            cargando = false,
            tipos = series.map { it.id to it.nombre },
            tipo = serie.id,
            periodo = periodo,
            titulo = textoPeriodo(periodo, hoy),
            agrupacion = agrupacion,
            agrupaciones = agrupaciones,
            grafica = datosGrafica(puntos, rango, agrupacion, serie.id, f, hoy),
            resumen = resumen?.aUi(serie.id, f, hoy, desdeInicio(puntos.filter { it.fecha in rango })?.porMil),
            comparado = otro?.let {
                val r = resumir(puntos, it.rango(primero, hoy))
                ComparacionUi(
                    it, textoPeriodo(it, hoy), r?.aUi(serie.id, f, hoy),
                    if (r != null && resumen != null) f.diferenciaMedia(serie.id, diferencia(resumen.media, r.media)) else null,
                    if (r != null && resumen != null) tiras(resumen, r) else null,
                )
            },
            sugerido = periodo.anterior(),
            global = desdeInicio(puntos)?.takeIf { periodo != Periodo.Todo }?.let { g ->
                GlobalUi(f.diferencia(serie.id, g.diferencia), f.porcentaje(g.porMil), fechaCorta(g.primero.fecha), fechaCorta(g.ultimo.fecha))
            },
            hayAnterior = periodo.anterior()?.let { it.rango(primero, hoy).endInclusive >= primero } ?: false,
            haySiguiente = periodo.siguiente(hoy) != null,
            primero = primero,
            hoy = hoy,
        )
    }

    private fun ResumenPeriodo.aUi(tipo: String, f: Formato, hoy: LocalDate, porMil: Int? = null) = ResumenUi(
        f.media(tipo, media.valor), f.valor(tipo, minimo.valor), fechaBreve(minimo.fecha, hoy), f.valor(tipo, maximo.valor), fechaBreve(maximo.fecha, hoy),
        cambio?.let { f.diferencia(tipo, it) }, n, porMil?.let(f::porcentaje), sitioMedia,
    )

    private fun mesDeHoy(hoy: LocalDate) = Periodo.Mes(YearMonth.from(hoy))
    private val periodoActual get() = eleccion.value.periodo ?: mesDeHoy(hoy.value)

    fun tipo(id: String) = elegir(eleccion.value.copy(tipo = id))
    /** «Por semanas» en un año no es lo mismo que en un mes: al cambiar de clase se empieza de nuevo. */
    fun periodo(p: Periodo) = elegir(if (p.clase == periodoActual.clase) eleccion.value.copy(periodo = p) else eleccion.value.copy(periodo = p, agrupacion = null, comparar = null))
    fun clase(c: ClasePeriodo) { if (c != periodoActual.clase) periodo(periodoActual.convertir(c, ui.value.primero, hoy.value)) }
    fun agrupar(a: Agrupacion?) = elegir(eleccion.value.copy(agrupacion = a))
    /** null: dejar de comparar. */
    fun compararCon(p: Periodo?) = elegir(eleccion.value.copy(comparar = p))

    /** Al anterior (−1) o al siguiente (1), sin salirse de los registros ni de hoy. */
    fun mover(pasos: Int) {
        val destino = if (pasos > 0) periodoActual.siguiente(hoy.value) else periodoActual.anterior()?.takeIf { it.rango(hoy.value, hoy.value).endInclusive >= ui.value.primero }
        if (destino != null) periodo(destino)
    }

    private fun elegir(e: Eleccion) {
        eleccion.value = e
        guardado[TIPO] = e.tipo
        guardado[PERIODO] = e.periodo?.aTexto()
        guardado[AGRUPACION] = e.agrupacion?.name
        guardado[COMPARAR] = e.comparar?.aTexto()
    }

    private companion object {
        const val TIPO = "tipo"
        const val PERIODO = "periodo" // también es el argumento de la ruta
        const val AGRUPACION = "agrupacion"
        const val COMPARAR = "comparar"
    }
}
