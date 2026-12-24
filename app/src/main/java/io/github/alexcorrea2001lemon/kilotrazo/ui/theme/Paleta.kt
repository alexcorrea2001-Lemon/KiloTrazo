package io.github.alexcorrea2001lemon.kilotrazo.ui.theme

import androidx.compose.ui.graphics.Color

/** Colores de acento de la app. El orden es el de Ajustes → Apariencia. */
enum class Acento(val nombre: String, val argb: Long) {
    VERDE_MENTA("Verde menta", 0xFF34D399),
    TURQUESA("Turquesa", 0xFF2DD4BF),
    CIAN("Cian", 0xFF22D3EE),
    AZUL("Azul", 0xFF60A5FA),
    INDIGO("Índigo", 0xFF818CF8),
    VIOLETA("Violeta", 0xFFA78BFA),
    ROSA("Rosa", 0xFFF472B6),
    CORAL("Coral", 0xFFFD6365),
    NARANJA("Naranja", 0xFFFB923C),
    AMBAR("Ámbar", 0xFFFBBF24),
    LIMA("Lima", 0xFFA3E635),
    PIZARRA("Pizarra", 0xFF94A3B8),
    ;

    val color: Color get() = Color(argb)

    companion object {
        val POR_DEFECTO = CORAL
    }
}

enum class Tema(val nombre: String, val descripcion: String) {
    AUTOMATICO("Automático", "Según tu móvil"),
    CLARO("Claro", "Fondo blanco"),
    OSCURO("Oscuro", "Fondo gris oscuro"),
    AMOLED("Negro AMOLED", "Negro puro, ahorra batería"),
}

enum class ModoAcento { PALETA, PERSONALIZADO, FONDO_PANTALLA }

/** Iconos de la app. Los nombres no se cambian: los accesos directos de la pantalla de inicio dependen de ellos. */
enum class Logo(val nombre: String) {
    BASCULA("Báscula"),
    SILUETA("Silueta"),
    CINTA("Cinta métrica"),
}

enum class TamanoTexto(val nombre: String, val escala: Float) {
    PEQUENO("Pequeño", 0.9f),
    NORMAL("Normal", 1f),
    GRANDE("Grande", 1.12f),
    MUY_GRANDE("Muy grande", 1.25f),
}

/** Tipo de letra de toda la app. La propia (Barlow) va en el APK; las otras las trae Android. */
enum class TipoLetra(val nombre: String, val corto: String, val descripcion: String) {
    KILOTRAZO("De KiloTrazo", "KiloTrazo", "Como las cifras de una cinta métrica"),
    SISTEMA("Del sistema", "Sistema", "La de tu móvil"),
    SERIFA("Con serifa", "Serifa", "Aire de cuaderno"),
    MONO("Monoespaciada", "Mono", "Cifras de ancho fijo"),
}
