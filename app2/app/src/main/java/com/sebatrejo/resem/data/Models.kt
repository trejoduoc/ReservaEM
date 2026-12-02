package com.sebatrejo.resem.data

import com.google.firebase.Timestamp
import java.util.Locale

data class User(
    val uid: String = "",
    val nombre: String = "",
    val correo: String = "",
    val rol: String = "ALUMNO"
)

data class Recinto(
    val id: String = "",
    val nombre: String = "",
    val descripcion: String = "",
    val estado: String = ESTADO_DISPONIBLE,
    val cuposTotales: Int = 8
)

data class Reserva(
    val id: String = "",
    val usuarioId: String = "",
    val usuarioNombre: String = "",
    val usuarioCorreo: String = "",
    val recintoId: String = "",
    val recintoNombre: String = "",
    val fecha: String = "",
    val hora: String = "",
    val estado: String = "PENDIENTE",
    val timestamp: Timestamp? = null
)

data class ReservaItem(
    val id: String,
    val recintoNombre: String,
    val fecha: String,
    val hora: String,
    val estado: String,
    val usuarioNombre: String = "",
    val usuarioCorreo: String = ""
)

// Bloques de horario disponibles para reserva
const val ESTADO_DISPONIBLE = "DISPONIBLE"
const val ESTADO_MANTENCION = "MANTENCION"
const val ESTADO_NO_DISPONIBLE = "NO_DISPONIBLE"

fun mapearRecintoFirestore(id: String, data: Map<String, Any?>): Recinto {
    val cupos = (data["cuposTotales"] as? Number)?.toInt() ?: 8
    return Recinto(
        id = id,
        nombre = data["nombre"] as? String ?: "Cancha sin nombre",
        descripcion = data["descripcion"] as? String ?: "",
        estado = normalizarEstadoRecinto(data["estado"] as? String),
        cuposTotales = cupos.coerceAtLeast(1)
    )
}

fun normalizarEstadoRecinto(estado: String?): String {
    val normalized = estado
        ?.trim()
        ?.uppercase(Locale.ROOT)
        ?.replace('Ó', 'O')
        ?.replace(' ', '_')

    return when (normalized) {
        ESTADO_DISPONIBLE -> ESTADO_DISPONIBLE
        ESTADO_MANTENCION, "MANTENIMIENTO" -> ESTADO_MANTENCION
        ESTADO_NO_DISPONIBLE -> ESTADO_NO_DISPONIBLE
        else -> ESTADO_NO_DISPONIBLE
    }
}

val RECINTOS_EJEMPLO = listOf(
    Recinto("1", "Cancha de Fútbol 1", "Césped sintético", cuposTotales = 12),
    Recinto("2", "Cancha de Fútbol 2", "Césped sintético", ESTADO_MANTENCION, 12),
    Recinto("3", "Gimnasio Principal", "Multiuso / Básquetbol", cuposTotales = 20),
    Recinto("4", "Cancha de Tenis 1", "Arcilla", cuposTotales = 4),
    Recinto("5", "Cancha de Tenis 2", "Arcilla", ESTADO_NO_DISPONIBLE, 4),
    Recinto("6", "Piscina Olímpica", "50 metros", cuposTotales = 10),
    Recinto("7", "Piscina Semi-olímpica", "25 metros", cuposTotales = 8),
    Recinto("8", "Sala de Musculación", "Pesas y máquinas", cuposTotales = 16),
    Recinto("9", "Cancha de Vóleibol", "Interior", cuposTotales = 12),
    Recinto("10", "Trote Exterior", "Circuito perimetral", cuposTotales = 20),
    Recinto("11", "Sala de Yoga/Pilates", "Espacio zen", cuposTotales = 10),
    Recinto("12", "Cancha de Handball", "Interior", cuposTotales = 14),
    Recinto("13", "Zona de Calistenia", "Barras exteriores", cuposTotales = 10),
    Recinto("14", "Sala de Boxeo", "Sacos y ring", cuposTotales = 8)
)

val BLOQUES_HORARIO = (8 * 60 until 19 * 60 + 1 step 30).map { inicio ->
    val fin = inicio + 60
    "${inicio / 60}:${(inicio % 60).toString().padStart(2, '0')} - ${fin / 60}:${(fin % 60).toString().padStart(2, '0')}"
}

/**
 * Extrae la hora de inicio de un bloque de horario (ej: "08:00 - 09:00" -> "08:00")
 */
fun getHoraInicio(bloque: String): String {
    return bloque.split(" - ").firstOrNull()?.trim() ?: bloque
}

/**
 * Extrae la hora de fin de un bloque de horario (ej: "08:00 - 09:00" -> "09:00")
 */
fun getHoraFin(bloque: String): String {
    return bloque.split(" - ").lastOrNull()?.trim() ?: bloque
}
