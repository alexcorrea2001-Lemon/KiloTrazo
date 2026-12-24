package io.github.alexcorrea2001lemon.kilotrazo.domain.medida

import java.math.BigDecimal

/** Unidad en la que se muestra y se escribe el peso. Siempre se guarda en gramos. */
enum class UnidadPeso(val simbolo: String, internal val gramos: BigDecimal) {
    KG("kg", BigDecimal("1000")),
    LB("lb", BigDecimal("453.59237")),
}

/** Unidad en la que se muestran y se escriben las medidas. Siempre se guardan en décimas de milímetro. */
enum class UnidadLongitud(val simbolo: String, internal val decimasMm: BigDecimal) {
    CM("cm", BigDecimal("100")),
    IN("in", BigDecimal("254")),
}
