package com.sebatrejo.resem.data

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val DURACION_RESERVA_MINUTOS = 60
private const val RETENCION_MENSAJES_DIAS = 7

fun reservaPermiteChat(
    estado: String,
    fecha: String,
    hora: String,
    ahoraMillis: Long = System.currentTimeMillis()
): Boolean {
    if (estado.uppercase(Locale.ROOT) !in setOf("PENDIENTE", "APROBADA")) return false

    val inicio = parsearInicioReserva(fecha, hora) ?: return false
    val fin = Calendar.getInstance().apply {
        time = inicio
        add(Calendar.MINUTE, DURACION_RESERVA_MINUTOS)
    }.timeInMillis

    return fin > ahoraMillis
}

fun reservaTieneMensajesExpirados(
    fecha: String,
    hora: String,
    ahoraMillis: Long = System.currentTimeMillis()
): Boolean {
    val inicio = parsearInicioReserva(fecha, hora) ?: return false
    val expiracion = Calendar.getInstance().apply {
        time = inicio
        add(Calendar.MINUTE, DURACION_RESERVA_MINUTOS)
        add(Calendar.DAY_OF_YEAR, RETENCION_MENSAJES_DIAS)
    }.timeInMillis
    return expiracion <= ahoraMillis
}

private fun parsearInicioReserva(fecha: String, hora: String): Date? {
    val inicioHora = getHoraInicio(hora)
    return listOf("dd/MM/yyyy", "yyyy-MM-dd").firstNotNullOfOrNull { formatoFecha ->
        val formato = SimpleDateFormat("$formatoFecha HH:mm", Locale.ROOT).apply {
            isLenient = false
        }
        val valor = "$fecha $inicioHora"
        val posicion = ParsePosition(0)
        formato.parse(valor, posicion)?.takeIf { posicion.index == valor.length }
    }
}