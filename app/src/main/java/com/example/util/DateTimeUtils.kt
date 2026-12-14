package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Utilitários de data/hora baseados em Calendar, compatíveis com minSdk 24.
 */
object DateTimeUtils {

    private const val MILLIS_PER_DAY = 86_400_000L
    private val LOCALE_PT_BR = Locale("pt", "BR")

    fun todayEpochDay(): Long = millisToEpochDay(System.currentTimeMillis())

    fun millisToEpochDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offset = cal.get(Calendar.ZONE_OFFSET) + cal.get(Calendar.DST_OFFSET)
        return (cal.timeInMillis + offset) / MILLIS_PER_DAY
    }

    fun epochDayToStartMillis(epochDay: Long): Long {
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun epochDayAndMinuteToMillis(epochDay: Long, minuteOfDay: Int): Long {
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, (minuteOfDay / 60).coerceIn(0, 23))
            set(Calendar.MINUTE, (minuteOfDay % 60).coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun currentMinuteOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    /**
     * Retorna 0 = Segunda .. 6 = Domingo para combinar com a máscara de dias da semana.
     */
    fun dayOfWeekIndex(epochDay: Long): Int {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochDayToStartMillis(epochDay)
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }

    fun formatEpochDay(epochDay: Long, pattern: String = "EEE, d 'de' MMM"): String {
        val sdf = SimpleDateFormat(pattern, LOCALE_PT_BR)
        return sdf.format(Date(epochDayToStartMillis(epochDay)))
    }

    fun formatMillis(millis: Long, pattern: String = "d 'de' MMM, HH:mm"): String {
        val sdf = SimpleDateFormat(pattern, LOCALE_PT_BR)
        return sdf.format(Date(millis))
    }

    fun formatMinuteOfDay(minuteOfDay: Int): String {
        val h24 = (minuteOfDay / 60).coerceIn(0, 23)
        val m = (minuteOfDay % 60).coerceIn(0, 59)
        return String.format(LOCALE_PT_BR, "%02d:%02d", h24, m)
    }

    fun formatDosage(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            amount.roundToInt().toString()
        } else {
            String.format(LOCALE_PT_BR, "%.2f", amount).trimEnd('0').trimEnd(',')
        }
    }

    fun dayShortName(index: Int): String = when (index) {
        0 -> "Seg"
        1 -> "Ter"
        2 -> "Qua"
        3 -> "Qui"
        4 -> "Sex"
        5 -> "Sáb"
        6 -> "Dom"
        else -> ""
    }

    fun dayFullName(index: Int): String = when (index) {
        0 -> "Segunda"
        1 -> "Terça"
        2 -> "Quarta"
        3 -> "Quinta"
        4 -> "Sexta"
        5 -> "Sábado"
        6 -> "Domingo"
        else -> ""
    }

    fun translateChangeDirection(direction: String): String = when (direction) {
        "INITIAL" -> "INICIAL"
        "INCREASED" -> "AUMENTO"
        "DECREASED" -> "REDUÇÃO"
        "ADJUSTED" -> "AJUSTE"
        else -> direction
    }
}
