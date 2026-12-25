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
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Punto
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.diferencia
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.imcMilesimas
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.resumir
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.seisMeses
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.ventanaInicio
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.TIPO_PESO
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaBreve
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoFecha
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoVariacion
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** Lo que ha cambiado el peso en los últimos seis meses, o desde el primero que haya. */
data class CambioInicio(val titulo: String, val valor: String)

data class InicioUi(
    val cargando: Boolean = true,
    val ultimoId: String? = null,
    val ultimo: String? = null,
    val fecha: String = "",
    val variacion: String? = null,
    /** Con la altura de ahora y el último peso; null si no se ha dicho la altura o no hay pesos. */
    val imc: String? = null,
    val altura: String? = null,
    val cambio: CambioInicio? = null,
    /** Los últimos seis meses, desde el primer registro que haya en ellos; null con menos de dos registros. */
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
        val dentro = datosGrafica(puntos, ventanaInicio(ps.map { it.fecha }, hoy), Agrupacion.DIA, TIPO_PESO, f, hoy)
        InicioUi(
            cargando = false,
            ultimoId = ultimo?.id,
            ultimo = ultimo?.let { f.peso(it.gramos) },
            fecha = ultimo?.let { textoFecha(it.fecha, it.hora, hoy) }.orEmpty(),
            variacion = if (ultimo != null && anterior != null) textoVariacion(f.diferencia(TIPO_PESO, ultimo.gramos - anterior.gramos), anterior.fecha, hoy) else null,
            imc = a.altura?.let { h -> ultimo?.let { f.imc(imcMilesimas(it.gramos, h)) } },
            altura = a.altura?.let(f::altura),
            cambio = resumir(puntos, seisMeses(hoy))?.cambio?.let { CambioInicio(tituloCambio(ps.last().fecha, hoy), f.diferencia(TIPO_PESO, it)) },
            grafica = dentro.takeIf { it.tramos.size > 1 },
            hoy = hoy,
            primerRegistro = ps.lastOrNull()?.fecha,
        )
    }.combine(combine(ajustes.ultimaCopia, drive.estado, ::Pair)) { u, (archivo, e) ->
        val enDrive = e.copiaVista?.let(::dia)
        u.copy(
            avisoCopia = convieneCopia(listOfNotNull(archivo?.let(LocalDate::ofEpochDay), enDrive).maxOrNull(), u.primerRegistro, reloj.hoy()),
            avisoDrive = avisoDrive(e, e.ultima?.let { ChronoUnit.DAYS.between(dia(it), reloj.hoy()) }),
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InicioUi())

    private fun dia(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()

    private fun tituloCambio(primero: LocalDate, hoy: LocalDate) = if (primero <= seisMeses(hoy).start) "En 6 meses" else "Desde el ${fechaBreve(primero, hoy)}"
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
