package io.github.alexcorrea2001lemon.kilotrazo.ui.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.convieneCopia
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.EstadoDrive
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.Sincronizador
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PesosRepo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Punto
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.anterior
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.diferencia
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.imcMilesimas
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.lunesDe
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.rango
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.resumir
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.TIPO_PESO
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoFecha
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoVariacion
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
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject

internal const val SIN_REGISTROS = "Sin registros"

/** [diferencia]: respecto a la media de la semana o del mes anterior; null si alguna de las dos no tiene registros. */
data class ResumenCorto(val titulo: String, val media: String, val diferencia: String?)

data class InicioUi(
    val cargando: Boolean = true,
    val ultimoId: String? = null,
    val ultimo: String? = null,
    val gramos: Int = 0,
    val fecha: String = "",
    val variacion: String? = null,
    val textoBoton: String = "",
    /** Con la altura de ahora y el último peso; null si no se ha dicho la altura o no hay pesos. */
    val imc: String? = null,
    val altura: String? = null,
    val formato: Formato = Formato(),
    val semana: ResumenCorto? = null,
    val mes: ResumenCorto? = null,
    /** Los últimos treinta días, o desde el primer registro si es más reciente; null con menos de dos registros. */
    val grafica: DatosGrafica? = null,
    val hoy: LocalDate = LocalDate.ofEpochDay(0),
    val primerRegistro: LocalDate? = null,
    /** Hace un mes o más que no se guarda una copia (o nunca se ha hecho). */
    val avisoCopia: Boolean = false,
    /** Algo de Drive que no puede esperar a que se entre en Ajustes. */
    val avisoDrive: String? = null,
)

@HiltViewModel
class InicioViewModel @Inject constructor(
    pesos: PesosRepo,
    ajustes: AjustesRepo,
    drive: Sincronizador,
    private val reloj: Reloj,
) : ViewModel() {
    /** Cambia si la app sigue abierta al pasar la medianoche. */
    private val hoy = MutableStateFlow(reloj.hoy())
    fun alVolver() { hoy.value = reloj.hoy() }

    val ui: StateFlow<InicioUi> = combine(pesos.pesos(), ajustes.ajustes, hoy) { ps, a, hoy ->
        val f = a.formato()
        val ultimo = ps.firstOrNull()
        val anterior = ps.getOrNull(1)
        val puntos = ps.map { Punto(it.fecha, it.gramos) }
        val dentro = datosGrafica(puntos, diasGrafica(ps.lastOrNull()?.fecha, hoy), Agrupacion.DIA, TIPO_PESO, f, hoy)
        InicioUi(
            cargando = false,
            ultimoId = ultimo?.id,
            ultimo = ultimo?.let { f.peso(it.gramos) },
            gramos = ultimo?.gramos ?: 0,
            fecha = ultimo?.let { textoFecha(it.fecha, it.hora, hoy) }.orEmpty(),
            variacion = if (ultimo != null && anterior != null) textoVariacion(f.diferencia(TIPO_PESO, ultimo.gramos - anterior.gramos), anterior.fecha, hoy) else null,
            textoBoton = if (ultimo?.fecha == hoy) "Editar el peso de hoy" else "Apuntar el peso de hoy",
            imc = a.altura?.let { h -> ultimo?.let { f.imc(imcMilesimas(it.gramos, h)) } },
            altura = a.altura?.let(f::altura),
            formato = f,
            semana = resumenCorto("Media de esta semana", puntos, Periodo.Semana(lunesDe(hoy)), hoy, f),
            mes = resumenCorto("Media de este mes", puntos, Periodo.Mes(YearMonth.from(hoy)), hoy, f),
            grafica = dentro.takeIf { it.tramos.size > 1 },
            hoy = hoy,
            primerRegistro = ps.lastOrNull()?.fecha,
        )
    }.combine(combine(ajustes.ultimaCopia, drive.estado, ::Pair)) { u, (archivo, e) ->
        val enDrive = e.ultimaCopia?.let(::dia)
        u.copy(
            avisoCopia = convieneCopia(listOfNotNull(archivo?.let(LocalDate::ofEpochDay), enDrive).maxOrNull(), u.primerRegistro, reloj.hoy()),
            avisoDrive = avisoDrive(e, e.ultima?.let { ChronoUnit.DAYS.between(dia(it), reloj.hoy()) }),
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InicioUi())

    private fun dia(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()

    private fun resumenCorto(titulo: String, puntos: List<Punto>, p: Periodo, hoy: LocalDate, f: Formato): ResumenCorto? {
        if (puntos.isEmpty()) return null
        val ahora = resumir(puntos, p.rango(hoy, hoy)) ?: return ResumenCorto(titulo, SIN_REGISTROS, null)
        val antes = p.anterior()?.let { resumir(puntos, it.rango(hoy, hoy)) }
        return ResumenCorto(titulo, f.media(TIPO_PESO, ahora.media.valor), antes?.let { f.diferenciaMedia(TIPO_PESO, diferencia(ahora.media, it.media)) })
    }

    companion object {
        private const val DIAS_GRAFICA = 30L
        private const val DIAS_MINIMOS = 7L

        /** Con pocos registros, desde el primero (y al menos una semana): si no, quedarían amontonados a un lado. */
        private fun diasGrafica(primero: LocalDate?, hoy: LocalDate): ClosedRange<LocalDate> =
            maxOf(ultimosDias(hoy).start, minOf(primero ?: hoy, hoy.minusDays(DIAS_MINIMOS - 1)))..hoy

        fun ultimosDias(hoy: LocalDate): ClosedRange<LocalDate> = hoy.minusDays(DIAS_GRAFICA - 1)..hoy
    }
}

private const val DIAS_SIN_GUARDAR = 3L

/** Un fallo suelto no se cuenta: se arregla solo. [dias]: desde la última vez que se guardó bien. */
internal fun avisoDrive(e: EstadoDrive, dias: Long?): String? = when {
    !e.conectado -> null
    e.reconectar -> "Google pide que vuelvas a dar permiso para guardar en tu Drive."
    e.faltan > 0 -> "En tu hoja de Drive faltan ${e.faltan} pesos. Elige qué hacer con ellos."
    e.conflictos > 0 -> if (e.conflictos == 1) "Un peso no coincide con el de tu hoja de Drive." else "${e.conflictos} pesos no coinciden con los de tu hoja de Drive."
    e.error != null && dias != null && dias >= DIAS_SIN_GUARDAR -> "Hace $dias días que no se guarda nada en tu Drive."
    else -> null
}
