package io.github.alexcorrea2001lemon.kilotrazo.domain.texto

import java.text.Normalizer

private val TILDES = Regex("\\p{Mn}+")
private val ESPACIOS = Regex("\\s+")

/** «  MÉDICO » y «medico» son la misma clave: para buscar y para no repetir nombres. */
fun claveTexto(s: String): String =
    Normalizer.normalize(s.trim(), Normalizer.Form.NFD).replace(TILDES, "").replace(ESPACIOS, " ").lowercase()
