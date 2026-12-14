package com.sebatrejo.resem.data

/*
import com.google.firebase.firestore.FirebaseFirestore

fun crearReservaConCupos(
    db: FirebaseFirestore,
    datosReserva: Map<String, Any>,
    recintoId: String,
    fecha: String,
    bloque: String,
    capacidad: Int,
    reservasExistentes: List<ReservaCupo>,
    onResult: (String?) -> Unit
) {
    val segmentos = segmentosDeBloque(recintoId, fecha, bloque)
    if (segmentos.isEmpty() || capacidad <= 0) {
        onResult("El horario o la capacidad de la cancha no son válidos.")
        return
    }

    val reservasRef = db.collection("reservas")
    val nuevaReservaRef = reservasRef.document()
    val recintoRef = db.collection("recintos").document(recintoId)
    val segmentosRef = segmentos.map { db.collection("cupos_horarios").document(it.clave) }
    val ocupacionInicial = segmentos.associate { segmento ->
        segmento.clave to conteoInicialSegmento(segmento.inicioMinutos, reservasExistentes)
    }

    db.runTransaction { transaction ->
        val recinto = transaction.get(recintoRef)
        val estadoRecinto = normalizarEstadoRecinto(recinto.getString("estado"))
        check(estadoRecinto == ESTADO_DISPONIBLE) { "CANCHA_NO_DISPONIBLE" }
        val capacidadActual = (recinto.getLong("cuposTotales")?.toInt() ?: capacidad).coerceAtLeast(1)
        val reservaExistente = transaction.get(nuevaReservaRef)
        check(!reservaExistente.exists()) { "La solicitud ya existe." }
        val documentosCupo = segmentosRef.map { transaction.get(it) }
        val ocupados = documentosCupo.mapIndexed { index, documento ->
            if (documento.exists()) documento.getLong("ocupados")?.toInt() ?: 0
            else ocupacionInicial[segmentos[index].clave] ?: 0
        }
        check(ocupados.all { it < capacidadActual }) { "NO_HAY_CUPOS" }

        segmentosRef.forEachIndexed { index, referencia ->
            transaction.set(
                referencia,
                mapOf(
                    "recintoId" to recintoId,
                    "fecha" to fecha,
                    "inicioMinutos" to segmentos[index].inicioMinutos,
                    "ocupados" to ocupados[index] + 1,
                    "capacidad" to capacidadActual
                )
            )
        }
        transaction.set(
            nuevaReservaRef,
            datosReserva + mapOf(
                "cupos" to 1,
                "slotKeys" to segmentos.map { it.clave }
            )
        )
        nuevaReservaRef.id
    }.addOnSuccessListener {
        onResult(null)
    }.addOnFailureListener { error ->
        onResult(
            if (error.message?.contains("NO_HAY_CUPOS") == true) {
                "Ese horario acaba de completar sus cupos. Actualiza la disponibilidad y elige otro bloque."
            } else if (error.message?.contains("CANCHA_NO_DISPONIBLE") == true) {
                "El recinto está en mantención o no disponible. Elige otra cancha."
            } else {
                error.message ?: "No se pudo enviar la solicitud. Inténtalo nuevamente."
            }
        )
    }
}

fun eliminarReservaYLiberarCupos(
    db: FirebaseFirestore,
    reservaId: String,
    usuarioId: String,
    onResult: (String?) -> Unit
) {
    val reservaRef = db.collection("reservas").document(reservaId)
    db.runTransaction { transaction ->
        val reserva = transaction.get(reservaRef)
        check(reserva.exists()) { "La solicitud ya no existe." }
        check(reserva.getString("usuarioId") == usuarioId) { "No puedes eliminar una solicitud ajena." }
        val estado = reserva.getString("estado") ?: ""
        check(esReservaActiva(estado)) { "Solo puedes eliminar solicitudes pendientes o aprobadas." }

        val storedSlotKeys = (reserva.get("slotKeys") as? List<*>)
            ?.mapNotNull { it as? String }
            .orEmpty()
        val slotKeys = if (storedSlotKeys.isNotEmpty()) storedSlotKeys else {
            val recintoId = reserva.getString("recintoId") ?: ""
            val fecha = reserva.getString("fecha") ?: ""
            val hora = reserva.getString("hora") ?: ""
            segmentosDeBloque(recintoId, fecha, hora).map { it.clave }
        }
        val cuposRefs = slotKeys.map { db.collection("cupos_horarios").document(it) }
        val documentosCupo = cuposRefs.map { transaction.get(it) }
        cuposRefs.forEachIndexed { index, referencia ->
            val documento = documentosCupo[index]
            if (documento.exists()) {
                val ocupados = (documento.getLong("ocupados")?.toInt() ?: 0).coerceAtLeast(0)
                transaction.update(referencia, "ocupados", (ocupados - 1).coerceAtLeast(0))
            }
        }
        transaction.delete(reservaRef)
        true
    }.addOnSuccessListener {
        onResult(null)
    }.addOnFailureListener { error ->
        onResult(error.message ?: "No se pudo eliminar la solicitud.")
    }
}

fun rechazarReservaYLiberarCupos(db: FirebaseFirestore, reservaId: String) {
    val reservaRef = db.collection("reservas").document(reservaId)
    db.runTransaction { transaction ->
        val reserva = transaction.get(reservaRef)
        if (!reserva.exists() || reserva.getString("estado") != "PENDIENTE") return@runTransaction false

        val storedSlotKeys = (reserva.get("slotKeys") as? List<*>)
            ?.mapNotNull { it as? String }
            .orEmpty()
        val slotKeys = if (storedSlotKeys.isNotEmpty()) storedSlotKeys else {
            segmentosDeBloque(
                reserva.getString("recintoId") ?: "",
                reserva.getString("fecha") ?: "",
                reserva.getString("hora") ?: ""
            ).map { it.clave }
        }
        val cuposRefs = slotKeys.map { db.collection("cupos_horarios").document(it) }
        val documentosCupo = cuposRefs.map { transaction.get(it) }
        cuposRefs.forEachIndexed { index, referencia ->
            val documento = documentosCupo[index]
            if (documento.exists()) {
                val ocupados = (documento.getLong("ocupados")?.toInt() ?: 0).coerceAtLeast(0)
                transaction.update(referencia, "ocupados", (ocupados - 1).coerceAtLeast(0))
            }
        }
        transaction.update(reservaRef, "estado", "RECHAZADA")
        true
    }
}
*/

import com.sebatrejo.resem.data.reservations.CrearReservaApiRequest
import com.sebatrejo.resem.data.reservations.ReservationsApi

class ReservationRepository(private val api: ReservationsApi) {
    suspend fun crear(request: CrearReservaApiRequest) = api.crear(request)

    suspend fun listar() = api.listar()

    suspend fun eliminar(id: String) = api.eliminar(id)
}