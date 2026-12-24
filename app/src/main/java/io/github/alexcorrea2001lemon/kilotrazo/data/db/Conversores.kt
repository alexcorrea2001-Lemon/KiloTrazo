package io.github.alexcorrea2001lemon.kilotrazo.data.db

import androidx.room.TypeConverter
import java.time.LocalDate
import java.time.LocalTime

/** Fechas como día (epoch) y horas como minuto del día: se ordenan y se comparan como números. */
class Conversores {
    @TypeConverter fun fecha(v: Long?): LocalDate? = v?.let(LocalDate::ofEpochDay)
    @TypeConverter fun fecha(v: LocalDate?): Long? = v?.toEpochDay()
    @TypeConverter fun hora(v: Int?): LocalTime? = v?.let { LocalTime.of(it / 60, it % 60) }
    @TypeConverter fun hora(v: LocalTime?): Int? = v?.let { it.hour * 60 + it.minute }
}
