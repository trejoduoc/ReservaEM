package com.sebatrejo.resem.data

import java.text.Normalizer
import java.util.Locale

data class ReservaCupo(val hora: String, val estado: String)

data class SegmentoCupo(val inicioMinutos: Int, val clave: String)

enum class EstadoDisponibilidadDia {
    DISPONIBLE,
    PARCIAL,
    COMPLETO,
    CERRADO,
    SIN_HORARIOS
}

fun intervalosDeBloque(bloque: String): List<Pair<Int, Int>> {
    val partes = bloque.split(" - ")
    if (partes.size != 2) return emptyList()
    val inicio = parseMinutos(partes[0]) ?: return emptyList()
    val fin = parseMinutos(partes[1]) ?: return emptyList()
    if (fin <= inicio) return emptyList()
    return (inicio until fin step 30).map { it to (it + 30).coerceAtMost(fin) }
}

fun claveSegmentoCupo(recintoId: String, fecha: String, inicioMinutos: Int): String {
    val fechaSegura = fecha.replace('/', '-')
    return "${recintoId}_${fechaSegura}_${inicioMinutos.toString().padStart(4, '0')}"
}

fun segmentosDeBloque(recintoId: String, fecha: String, bloque: String): List<SegmentoCupo> =
    intervalosDeBloque(bloque).map { (inicio, _) ->
        SegmentoCupo(inicio, claveSegmentoCupo(recintoId, fecha, inicio))
    }

fun esReservaActiva(estado: String): Boolean = estado == "PENDIENTE" || estado == "APROBADA"

fun cuposDisponibles(bloque: String, capacidad: Int, reservas: List<ReservaCupo>): Int {
    val horario = intervalosDeBloque(bloque)
    if (horario.isEmpty()) return 0
    val ocupados = reservas.count { reserva ->
        esReservaActiva(reserva.estado) && intervalosDeBloque(reserva.hora).any { ocupado ->
            horario.any { solicitado -> ocupado.first < solicitado.second && solicitado.first < ocupado.second }
        }
    }
    return (capacidad - ocupados).coerceAtLeast(0)
}

fun calcularDisponibilidadDia(
    fecha: String,
    capacidad: Int,
    reservas: List<ReservaCupo>,
    estadoRecinto: String = ESTADO_DISPONIBLE,
    ahoraMillis: Long = System.currentTimeMillis()
): EstadoDisponibilidadDia {
    if (estadoRecinto != ESTADO_DISPONIBLE || capacidad <= 0) return EstadoDisponibilidadDia.CERRADO

    val bloquesFuturos = BLOQUES_HORARIO.filter { bloqueEsFuturo(fecha, it, ahoraMillis) }
    if (bloquesFuturos.isEmpty()) return EstadoDisponibilidadDia.SIN_HORARIOS

    if (bloquesFuturos.none { cuposDisponibles(it, capacidad, reservas) > 0 }) {
        return EstadoDisponibilidadDia.COMPLETO
    }

    val hayReservasActivas = reservas.any { reserva ->
        esReservaActiva(reserva.estado) && bloquesFuturos.any { bloque ->
            val reservaIntervalos = intervalosDeBloque(reserva.hora)
            val bloqueIntervalos = intervalosDeBloque(bloque)
            reservaIntervalos.any { reservado ->
                bloqueIntervalos.any { disponible ->
                    reservado.first < disponible.second && disponible.first < reservado.second
                }
            }
        }
    }
    return if (hayReservasActivas) EstadoDisponibilidadDia.PARCIAL else EstadoDisponibilidadDia.DISPONIBLE
}

fun conteoInicialSegmento(inicioMinutos: Int, reservas: List<ReservaCupo>): Int =
    reservas.count { reserva ->
        esReservaActiva(reserva.estado) && intervalosDeBloque(reserva.hora).any { (inicio, fin) ->
            inicio < inicioMinutos + 30 && inicioMinutos < fin
        }
    }

fun responderConsultaReservas(
    consulta: String,
    recintos: List<Recinto>,
    reservasPorRecinto: Map<String, List<ReservaCupo>>,
    fechaConsulta: String? = null,
    ahoraMillis: Long = System.currentTimeMillis()
): String {
    val texto = normalizar(consulta)
    if (texto.isBlank()) return "Pregúntame por canchas disponibles, cupos o un horario para reservar."
    if (listOf("ayuda", "como reservar", "como puedo", "como agendar", "pasos para").any { it in texto }) {
        return "Para agendar, elige una cancha, selecciona una fecha y un bloque disponible. Cada reserva ocupa 1 cupo y puedes revisar la bandeja de esa solicitud para hablar con administración."
    }

    val recintosMencionados = recintos.filter { normalizar(it.nombre) in texto }
    val candidatos = if (recintosMencionados.isNotEmpty()) recintosMencionados else recintos
    val bloqueMediodia = listOf("12:30 - 13:30", "12:00 - 13:00", "11:30 - 12:30", "13:00 - 14:00")
    val consultaMediodia = "12" in texto || "mediodia" in texto || "cerca" in texto

    if (consultaMediodia) {
        val opciones = candidatos.asSequence()
            .filter { it.estado == ESTADO_DISPONIBLE }
            .flatMap { recinto ->
                bloqueMediodia.asSequence().mapNotNull { bloque ->
                    val cupos = cuposDisponibles(bloque, recinto.cuposTotales, reservasPorRecinto[recinto.id].orEmpty())
                    if (cupos > 0 && bloqueEsFuturo(fechaConsulta, bloque, ahoraMillis)) Triple(recinto, bloque, cupos) else null
                }
            }
            .toList()
        val mejor = opciones.firstOrNull()
        return if (mejor == null) {
            "No veo ventanas disponibles cerca de las 12:00 para esa fecha. Prueba otro día o una cancha diferente."
        } else {
            "Hay una ventana a las ${mejor.second} en ${mejor.first.nombre}: quedan ${mejor.third} cupos. Puedes seleccionarla en Reservar Recinto."
        }
    }

    val consultaHorarios = listOf("horario", "horarios", "hora para", "agendar", "reservar").any { it in texto }
    if (consultaHorarios) {
        val opciones = candidatos.asSequence()
            .filter { it.estado == ESTADO_DISPONIBLE }
            .mapNotNull { recinto ->
                val bloques = BLOQUES_HORARIO.filter { bloque ->
                    bloqueEsFuturo(fechaConsulta, bloque, ahoraMillis) &&
                        cuposDisponibles(bloque, recinto.cuposTotales, reservasPorRecinto[recinto.id].orEmpty()) > 0
                }.take(5)
                if (bloques.isEmpty()) null else "${recinto.nombre}: ${bloques.joinToString(", ")}"
            }
            .take(5)
            .toList()
        return if (opciones.isEmpty()) {
            "No encontré bloques con cupos para esa fecha. Elige otra fecha o consulta por una cancha específica."
        } else {
            "Estos bloques tienen cupos para ${fechaConsulta ?: "la fecha seleccionada"}:\n${opciones.joinToString("\n") { "• $it" }}\n\nCada solicitud ocupa 1 cupo."
        }
    }

    val consultaDisponibilidad = listOf("cancha", "canchas", "recinto", "recintos", "disponible", "disponibilidad", "cupo", "cupos")
        .any { it in texto }
    if (!consultaDisponibilidad) {
        return "No entendí esa consulta. Puedo ayudarte con preguntas frecuentes sobre canchas disponibles, cupos cerca del mediodía o cómo agendar. Elige una opción."
    }

    val opciones = candidatos.mapNotNull { recinto ->
        if (recinto.estado != ESTADO_DISPONIBLE) return@mapNotNull null
        val reservas = reservasPorRecinto[recinto.id].orEmpty()
        val primeraVentana = BLOQUES_HORARIO.firstNotNullOfOrNull { bloque ->
            if (!bloqueEsFuturo(fechaConsulta, bloque, ahoraMillis)) return@firstNotNullOfOrNull null
            val cupos = cuposDisponibles(bloque, recinto.cuposTotales, reservas)
            if (cupos > 0) bloque to cupos else null
        }
        primeraVentana?.let { (bloque, cupos) -> "${recinto.nombre}: $cupos cupos a las $bloque" }
    }
    return if (opciones.isEmpty()) {
        "No encontré canchas con cupos disponibles para esa fecha. Prueba otra fecha o consulta por un horario específico."
    } else {
        "Canchas con cupos disponibles:\n${opciones.joinToString("\n") { "• $it" }}\n\nCada solicitud reserva un cupo."
    }
}

fun responderConsultaDisponibilidad(
    consulta: String,
    recintos: List<Recinto>,
    cuposPorRecinto: Map<String, Map<String, Int>>,
    fechaConsulta: String? = null,
    ahoraMillis: Long = System.currentTimeMillis()
): String {
    val texto = normalizar(consulta)
    if (texto.isBlank()) return "Pregúntame por canchas disponibles, cupos o un horario para reservar."
    if (listOf("ayuda", "como reservar", "como puedo", "como agendar", "pasos para").any { it in texto }) {
        return "Para agendar, elige una cancha, selecciona una fecha y un bloque disponible. Cada reserva ocupa 1 cupo y puedes revisar la bandeja de esa solicitud para hablar con administración."
    }

    val recintosMencionados = recintos.filter { normalizar(it.nombre) in texto }
    val candidatos = if (recintosMencionados.isNotEmpty()) recintosMencionados else recintos
    val bloquesMediodia = listOf("12:30 - 13:30", "12:00 - 13:00", "11:30 - 12:30", "13:00 - 14:00")
    val consultaMediodia = "12" in texto || "mediodia" in texto || "cerca" in texto

    if (consultaMediodia) {
        val opcion = candidatos.asSequence()
            .filter { it.estado == ESTADO_DISPONIBLE }
            .flatMap { recinto ->
                bloquesMediodia.asSequence().mapNotNull { bloque ->
                    val cupos = cuposPorRecinto[recinto.id]?.get(bloque) ?: 0
                    if (cupos > 0 && bloqueEsFuturo(fechaConsulta, bloque, ahoraMillis)) Triple(recinto, bloque, cupos) else null
                }
            }
            .firstOrNull()
        return opcion?.let { "Hay una ventana a las ${it.second} en ${it.first.nombre}: quedan ${it.third} cupos. Puedes seleccionarla en Reservar Recinto." }
            ?: "No veo ventanas disponibles cerca de las 12:00 para esa fecha. Prueba otro día o una cancha diferente."
    }

    val consultaHorarios = listOf("horario", "horarios", "hora para", "agendar", "reservar").any { it in texto }
    if (consultaHorarios) {
        val opciones = candidatos.asSequence()
            .filter { it.estado == ESTADO_DISPONIBLE }
            .mapNotNull { recinto ->
                val bloques = BLOQUES_HORARIO.filter { bloque ->
                    bloqueEsFuturo(fechaConsulta, bloque, ahoraMillis) &&
                        (cuposPorRecinto[recinto.id]?.get(bloque) ?: 0) > 0
                }.take(5)
                if (bloques.isEmpty()) null else "${recinto.nombre}: ${bloques.joinToString(", ")}"
            }
            .take(5)
            .toList()
        return if (opciones.isEmpty()) {
            "No encontré bloques con cupos para esa fecha. Elige otra fecha o consulta por una cancha específica."
        } else {
            "Estos bloques tienen cupos para ${fechaConsulta ?: "la fecha seleccionada"}:\n${opciones.joinToString("\n") { "• $it" }}\n\nCada solicitud ocupa 1 cupo."
        }
    }

    val consultaDisponibilidad = listOf("cancha", "canchas", "recinto", "recintos", "disponible", "disponibilidad", "cupo", "cupos")
        .any { it in texto }
    if (!consultaDisponibilidad) {
        return "No entendí esa consulta. Puedo ayudarte con preguntas frecuentes sobre canchas disponibles, cupos cerca del mediodía o cómo agendar. Elige una opción."
    }
    val opciones = candidatos.mapNotNull { recinto ->
        if (recinto.estado != ESTADO_DISPONIBLE) return@mapNotNull null
        val primeraVentana = BLOQUES_HORARIO.firstNotNullOfOrNull { bloque ->
            if (!bloqueEsFuturo(fechaConsulta, bloque, ahoraMillis)) return@firstNotNullOfOrNull null
            val cupos = cuposPorRecinto[recinto.id]?.get(bloque) ?: 0
            if (cupos > 0) bloque to cupos else null
        }
        primeraVentana?.let { (bloque, cupos) -> "${recinto.nombre}: $cupos cupos a las $bloque" }
    }
    return if (opciones.isEmpty()) {
        "No encontré canchas con cupos disponibles para esa fecha. Prueba otra fecha o consulta por un horario específico."
    } else {
        "Canchas con cupos disponibles:\n${opciones.joinToString("\n") { "• $it" }}\n\nCada solicitud reserva un cupo."
    }
}

fun bloqueEsFuturo(fecha: String?, bloque: String, ahoraMillis: Long = System.currentTimeMillis()): Boolean {
    if (fecha.isNullOrBlank()) return true
    val inicio = bloque.substringBefore(" - ")
    val format = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).apply { isLenient = false }
    return try {
        val inicioMillis = format.parse("$fecha $inicio")?.time ?: return false
        inicioMillis > ahoraMillis
    } catch (_: java.text.ParseException) {
        false
    }
}

private fun parseMinutos(hora: String): Int? {
    val partes = hora.trim().split(":")
    if (partes.size != 2) return null
    val horas = partes[0].toIntOrNull() ?: return null
    val minutos = partes[1].toIntOrNull() ?: return null
    if (horas !in 0..23 || minutos !in 0..59) return null
    return horas * 60 + minutos
}

private fun normalizar(texto: String): String = Normalizer
    .normalize(texto.lowercase(Locale.ROOT), Normalizer.Form.NFD)
    .replace("\\p{Mn}+".toRegex(), "")