package com.sebatrejo.resem.data

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val DURACION_RESERVA_MINUTOS = 60
private const val VENTANA_DISPONIBILIDAD_DIAS = 7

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
    val finVentana = Calendar.getInstance().apply {
        timeInMillis = ahoraMillis
        add(Calendar.DAY_OF_YEAR, VENTANA_DISPONIBILIDAD_DIAS)
    }.timeInMillis

    return inicio.time <= finVentana && fin > ahoraMillis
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
        add(Calendar.DAY_OF_YEAR, VENTANA_DISPONIBILIDAD_DIAS)
    }.timeInMillis
    return expiracion <= ahoraMillis
}

private fun parsearInicioReserva(fecha: String, hora: String): Date? {
    val inicioHora = getHoraInicio(hora)
    val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ROOT).apply {
        isLenient = false
    }
    val valor = "$fecha $inicioHora"
    val posicion = ParsePosition(0)
    val resultado = formato.parse(valor, posicion)
    return resultado?.takeIf { posicion.index == valor.length }
}