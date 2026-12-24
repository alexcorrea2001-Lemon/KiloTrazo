package io.github.alexcorrea2001lemon.kilotrazo.domain.registro

import io.github.alexcorrea2001lemon.kilotrazo.data.db.MedidaEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.PesoEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.TipoMedidaEntity
import io.github.alexcorrea2001lemon.kilotrazo.domain.texto.claveTexto
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/** El peso se trata como un tipo más al filtrar. */
const val TIPO_PESO = "peso"

/** Una fila del historial. [valor] y [diferencia] van en gramos si es un peso y en décimas de milímetro si no. */
data class FilaHistorial(
    val id: String, val tipoId: String, val nombre: String, val fecha: LocalDate, val hora: LocalTime?,
    val valor: Int, val diferencia: Int?, val notas: String,
) {
    val esPeso get() = tipoId == TIPO_PESO
}

/** Sin [tipos], todos. Las fechas límite entran. */
data class FiltroHistorial(
    val texto: String = "", val desde: LocalDate? = null, val hasta: LocalDate? = null,
    val tipos: Set<String> = emptySet(), val ascendente: Boolean = false,
) {
    val activo get() = texto.isNotBlank() || desde != null || hasta != null || tipos.isNotEmpty()
}

data class GrupoMes(val mes: YearMonth, val filas: List<FilaHistorial>)

/** Todas las filas, cada una con su diferencia respecto a la anterior del mismo tipo. */
fun construirHistorial(pesos: List<PesoEntity>, medidas: List<MedidaEntity>, tipos: List<TipoMedidaEntity>): List<FilaHistorial> {
    val porId = tipos.associateBy { it.id }
    val filasPeso = pesos.sortedBy { it.fecha }.conAnterior { p, antes ->
        FilaHistorial(p.id, TIPO_PESO, "Peso", p.fecha, p.hora, p.gramos, antes?.let { p.gramos - it.gramos }, p.notas)
    }
    val filasMedida = medidas.groupBy { it.tipoId }.toList().sortedBy { porId[it.first]?.orden ?: Int.MAX_VALUE }.flatMap { (tipo, lista) ->
        lista.sortedBy { it.fecha }.conAnterior { m, antes ->
            FilaHistorial(m.id, tipo, porId[tipo]?.nombre ?: "Medida", m.fecha, m.hora, m.decimasMm, antes?.let { m.decimasMm - it.decimasMm }, m.notas)
        }
    }
    return filasPeso + filasMedida
}

private fun <T, R> List<T>.conAnterior(f: (T, T?) -> R): List<R> = mapIndexed { i, x -> f(x, getOrNull(i - 1)) }

/** Filtra y agrupa por meses. En un mismo día va primero el peso y luego las medidas en su orden. */
fun filtrarHistorial(filas: List<FilaHistorial>, f: FiltroHistorial): List<GrupoMes> {
    val buscado = claveTexto(f.texto)
    val elegidas = filas.filter { x ->
        (f.tipos.isEmpty() || x.tipoId in f.tipos) &&
            (f.desde == null || x.fecha >= f.desde) && (f.hasta == null || x.fecha <= f.hasta) &&
            (buscado.isEmpty() || coincide(x, buscado))
    }
    // La ordenación es estable: dentro de un día se conserva el orden de construirHistorial.
    val orden = if (f.ascendente) elegidas.sortedBy { it.fecha } else elegidas.sortedByDescending { it.fecha }
    return orden.groupBy { YearMonth.from(it.fecha) }.map { (mes, l) -> GrupoMes(mes, l) }
}

private val CON_CEROS = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val SIN_CEROS = DateTimeFormatter.ofPattern("d/M/yyyy")

private fun coincide(x: FilaHistorial, buscado: String): Boolean =
    buscado in claveTexto(x.notas) || buscado in claveTexto(x.nombre) || buscado in claveTexto(fechaLarga(x.fecha)) ||
        CON_CEROS.format(x.fecha).startsWith(buscado) || SIN_CEROS.format(x.fecha).startsWith(buscado)
