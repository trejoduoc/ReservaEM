package com.sebatrejo.resem.ui.screens

import android.content.Intent
import android.provider.CalendarContract
import com.sebatrejo.resem.data.getHoraFin
import com.sebatrejo.resem.data.getHoraInicio
import java.text.SimpleDateFormat
import java.util.Locale

data class CalendarEventTimes(val startsAt: Long, val endsAt: Long)

internal fun parseCalendarEventTimes(fecha: String, bloque: String): CalendarEventTimes? {
    val formatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).apply {
        isLenient = false
    }
    return try {
        val start = formatter.parse("${fecha.trim()} ${getHoraInicio(bloque)}")?.time ?: return null
        val end = formatter.parse("${fecha.trim()} ${getHoraFin(bloque)}")?.time ?: return null
        if (end <= start) null else CalendarEventTimes(start, end)
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: java.text.ParseException) {
        null
    }
}

fun createCalendarEventIntent(recinto: String, fecha: String, bloque: String): Intent? {
    val times = parseCalendarEventTimes(fecha, bloque) ?: return null
    return Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, "Reserva deportiva: $recinto")
        putExtra(CalendarContract.Events.EVENT_LOCATION, "Escuela Militar")
        putExtra(CalendarContract.Events.DESCRIPTION, "Reserva aprobada de $recinto")
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, times.startsAt)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, times.endsAt)
    }
}