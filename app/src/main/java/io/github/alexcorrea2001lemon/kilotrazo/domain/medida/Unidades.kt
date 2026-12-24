package io.github.alexcorrea2001lemon.kilotrazo.domain.medida

import java.math.BigDecimal

/** Unidad en la que se muestra y se escribe el peso. Siempre se guarda en gramos. */
enum class UnidadPeso(val simbolo: String, val nombre: String, internal val gramos: BigDecimal) {
    KG("kg", "kilos", BigDecimal("1000")),
    LB("lb", "libras", BigDecimal("453.59237")),
}

/** Unidad en la que se muestra y se escribe la altura. Siempre se guarda en décimas de milímetro. */
enum class UnidadLongitud(val simbolo: String, val nombre: String, internal val decimasMm: BigDecimal) {
    CM("cm", "cm", BigDecimal("100")),
    IN("in", "pies", BigDecimal("254")),
}
