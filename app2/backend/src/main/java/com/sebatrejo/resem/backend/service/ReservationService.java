package com.sebatrejo.resem.backend.service;

import com.google.api.core.ApiFuture;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.cloud.firestore.Transaction;
import com.sebatrejo.resem.backend.api.ApiException;
import com.sebatrejo.resem.backend.api.RecintoResponse;
import com.sebatrejo.resem.backend.api.RecintoDisponibilidadResponse;
import com.sebatrejo.resem.backend.api.ReservaRequest;
import com.sebatrejo.resem.backend.api.ReservaResponse;
import com.sebatrejo.resem.backend.domain.BookingSchedule;
import com.sebatrejo.resem.backend.domain.BookingSchedule.Slot;
import com.sebatrejo.resem.backend.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.concurrent.ExecutionException;

@Service
public class ReservationService {

    private static final String RESERVATIONS = "reservas";
    private static final String VENUES = "recintos";
    private static final String TIME_SLOTS = "cupos_horarios";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private final Firestore firestore;

    public ReservationService(Firestore firestore) {
        this.firestore = firestore;
    }

    public List<ReservaResponse> listReservations(AuthenticatedUser user) {
        Query query = firestore.collection(RESERVATIONS);
        if (!user.isAdmin()) {
            query = query.whereEqualTo("usuarioId", user.uid());
        }

        return await(query.get()).getDocuments().stream()
                .map(this::toReservation)
                .sorted(Comparator.comparing(
                        ReservaResponse::timestamp,
                        Comparator.nullsLast(Comparator.reverseOrder())
                ))
                .toList();
    }

    public ReservaResponse getReservation(String id, AuthenticatedUser user) {
        DocumentSnapshot reservation = await(reservationReference(id).get());
        requireExists(reservation, "La reserva no existe.");
        requireOwnerOrAdmin(reservation, user);
        return toReservation(reservation);
    }

    public ReservaResponse createReservation(ReservaRequest request, AuthenticatedUser user) {
        List<Slot> slots = BookingSchedule.segments(request.recintoId(), request.fecha(), request.hora());
        BookingSchedule.validateFuture(request.fecha(), request.hora());

        DocumentReference venueReference = firestore.collection(VENUES).document(request.recintoId());
        DocumentReference reservationReference = firestore.collection(RESERVATIONS).document();
        Timestamp createdAt = Timestamp.now();
        List<DocumentReference> slotReferences = slots.stream()
                .map(slot -> firestore.collection(TIME_SLOTS).document(slot.key()))
                .toList();

        await(firestore.runTransaction(transaction -> {
            DocumentSnapshot venue = await(transaction.get(venueReference));
            requireExists(venue, "El recinto no existe.");
            String venueStatus = valueOrDefault(venue.getString("estado"), "DISPONIBLE");
            if (!"DISPONIBLE".equals(venueStatus)) {
                throw new ApiException(HttpStatus.CONFLICT, "El recinto no está disponible para reservas.");
            }
            int capacity = Math.max(1, numberOrDefault(venue.getLong("cuposTotales"), 8));

            Query activeDateReservations = firestore.collection(RESERVATIONS)
                    .whereEqualTo("recintoId", request.recintoId())
                    .whereEqualTo("fecha", request.fecha());
            List<QueryDocumentSnapshot> existingReservations = await(transaction.get(activeDateReservations)).getDocuments();
            List<DocumentSnapshot> slotDocuments = new ArrayList<>();
            for (DocumentReference slotReference : slotReferences) {
                slotDocuments.add(await(transaction.get(slotReference)));
            }

            for (QueryDocumentSnapshot existing : existingReservations) {
                if (user.uid().equals(existing.getString("usuarioId"))
                        && "PENDIENTE".equals(existing.getString("estado"))
                        && overlaps(existing.getString("hora"), slots)) {
                    throw new ApiException(HttpStatus.CONFLICT, "Ya tienes una solicitud pendiente para ese horario.");
                }
            }

            for (int index = 0; index < slots.size(); index++) {
                DocumentSnapshot slotDocument = slotDocuments.get(index);
                int occupied = slotDocument.exists()
                        ? Math.max(0, numberOrDefault(slotDocument.getLong("ocupados"), 0))
                        : countReservationsForSlot(existingReservations, slots.get(index).startMinutes());
                if (occupied >= capacity) {
                    throw new ApiException(HttpStatus.CONFLICT, "Ese horario ya no tiene cupos disponibles.");
                }
            }

            for (int index = 0; index < slots.size(); index++) {
                Slot slot = slots.get(index);
                DocumentSnapshot slotDocument = slotDocuments.get(index);
                int occupied = slotDocument.exists()
                        ? Math.max(0, numberOrDefault(slotDocument.getLong("ocupados"), 0))
                        : countReservationsForSlot(existingReservations, slot.startMinutes());
                transaction.set(slotReferences.get(index), Map.of(
                        "recintoId", request.recintoId(),
                        "fecha", request.fecha(),
                        "inicioMinutos", slot.startMinutes(),
                        "ocupados", occupied + 1,
                        "capacidad", capacity
                ));
            }

            Map<String, Object> reservationData = new HashMap<>();
            reservationData.put("recintoId", request.recintoId());
            reservationData.put("recintoNombre", valueOrDefault(venue.getString("nombre"), "Desconocido"));
            reservationData.put("fecha", request.fecha());
            reservationData.put("hora", request.hora());
            reservationData.put("estado", "PENDIENTE");
            reservationData.put("usuarioId", user.uid());
            reservationData.put("usuarioNombre", user.nombre());
            reservationData.put("usuarioCorreo", user.correo());
            reservationData.put("timestamp", createdAt);
            reservationData.put("cupos", 1);
            reservationData.put("slotKeys", slots.stream().map(Slot::key).toList());
            transaction.set(reservationReference, reservationData);
            return null;
        }));

        return getReservation(reservationReference.getId(), user);
    }

    public ReservaResponse changeStatus(String id, String requestedStatus, AuthenticatedUser user) {
        requireAdmin(user);
        String status = requestedStatus.toUpperCase(Locale.ROOT);
        if (!"APROBADA".equals(status) && !"RECHAZADA".equals(status)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El estado debe ser APROBADA o RECHAZADA.");
        }

        DocumentReference reservationReference = reservationReference(id);
        await(firestore.runTransaction(transaction -> {
            DocumentSnapshot reservation = await(transaction.get(reservationReference));
            requireExists(reservation, "La reserva no existe.");
            if (!"PENDIENTE".equals(reservation.getString("estado"))) {
                throw new ApiException(HttpStatus.CONFLICT, "Solo se pueden procesar reservas pendientes.");
            }

            List<DocumentReference> slotReferences = slotReferencesFor(reservation);
            List<DocumentSnapshot> slotDocuments = readDocuments(transaction, slotReferences);
            if ("RECHAZADA".equals(status)) {
                releaseSlots(transaction, slotReferences, slotDocuments);
            }
            transaction.update(reservationReference, "estado", status);
            return null;
        }));

        return getReservation(id, user);
    }

    public void deleteReservation(String id, AuthenticatedUser user) {
        DocumentReference reservationReference = reservationReference(id);
        await(firestore.runTransaction(transaction -> {
            DocumentSnapshot reservation = await(transaction.get(reservationReference));
            requireExists(reservation, "La reserva no existe.");
            if (!user.uid().equals(reservation.getString("usuarioId"))) {
                throw new ApiException(HttpStatus.FORBIDDEN, "No puedes eliminar una solicitud ajena.");
            }
            if (!BookingSchedule.isActive(reservation.getString("estado"))) {
                throw new ApiException(HttpStatus.CONFLICT, "Solo puedes eliminar solicitudes pendientes o aprobadas.");
            }

            List<DocumentReference> slotReferences = slotReferencesFor(reservation);
            List<DocumentSnapshot> slotDocuments = readDocuments(transaction, slotReferences);
            releaseSlots(transaction, slotReferences, slotDocuments);
            transaction.delete(reservationReference);
            return null;
        }));
    }

    public List<RecintoResponse> listRecintos() {
        return await(firestore.collection(VENUES).get()).getDocuments().stream()
                .map(this::toRecinto)
                .sorted(Comparator.comparing(RecintoResponse::nombre, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public RecintoResponse getRecinto(String id) {
        DocumentSnapshot venue = await(venueReference(id).get());
        requireExists(venue, "El recinto no existe.");
        return toRecinto(venue);
    }

    public RecintoDisponibilidadResponse getRecintoAvailability(String id, String desde, String hasta) {
        DocumentSnapshot venue = await(venueReference(id).get());
        requireExists(venue, "El recinto no existe.");

        LocalDate start = parseAvailabilityDate(desde);
        LocalDate end = parseAvailabilityDate(hasta);
        if (end.isBefore(start) || end.isAfter(start.plusDays(30))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El rango de disponibilidad debe abarcar entre 1 y 31 días.");
        }

        List<String> dates = start.datesUntil(end.plusDays(1))
                .map(DATE_FORMAT::format)
                .toList();
        List<RecintoDisponibilidadResponse.OcupacionResponse> occupancies = new ArrayList<>();
        for (int offset = 0; offset < dates.size(); offset += 30) {
            List<String> dateChunk = dates.subList(offset, Math.min(offset + 30, dates.size()));
            Query query = firestore.collection(RESERVATIONS)
                    .whereEqualTo("recintoId", id)
                    .whereIn("fecha", dateChunk);
            await(query.get()).getDocuments().stream()
                    .filter(reservation -> BookingSchedule.isActive(reservation.getString("estado")))
                    .forEach(reservation -> {
                        String date = reservation.getString("fecha");
                        String hour = reservation.getString("hora");
                        if (date != null && hour != null) {
                            occupancies.add(new RecintoDisponibilidadResponse.OcupacionResponse(date, hour));
                        }
                    });
        }

        return new RecintoDisponibilidadResponse(
                id,
                valueOrDefault(venue.getString("estado"), "DISPONIBLE"),
                Math.max(1, numberOrDefault(venue.getLong("cuposTotales"), 8)),
                List.copyOf(occupancies)
        );
    }

    private LocalDate parseAvailabilityDate(String date) {
        try {
            return LocalDate.parse(date, DATE_FORMAT);
        } catch (DateTimeException | NullPointerException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha debe tener el formato dd/MM/yyyy.");
        }
    }

    private List<DocumentReference> slotReferencesFor(DocumentSnapshot reservation) {
        String venueId = reservation.getString("recintoId");
        String date = reservation.getString("fecha");
        String block = reservation.getString("hora");
        try {
            return BookingSchedule.segments(venueId, date, block).stream()
                    .map(slot -> firestore.collection(TIME_SLOTS).document(slot.key()))
                    .toList();
        } catch (IllegalArgumentException | NullPointerException exception) {
            return List.of();
        }
    }

    private List<DocumentSnapshot> readDocuments(Transaction transaction, List<DocumentReference> references) {
        List<DocumentSnapshot> documents = new ArrayList<>();
        for (DocumentReference reference : references) {
            documents.add(await(transaction.get(reference)));
        }
        return documents;
    }

    private void releaseSlots(
            Transaction transaction,
            List<DocumentReference> references,
            List<DocumentSnapshot> documents
    ) {
        for (int index = 0; index < documents.size(); index++) {
            DocumentSnapshot document = documents.get(index);
            if (document.exists()) {
                int occupied = Math.max(0, numberOrDefault(document.getLong("ocupados"), 0));
                transaction.update(references.get(index), "ocupados", Math.max(0, occupied - 1));
            }
        }
    }

    private int countReservationsForSlot(List<QueryDocumentSnapshot> reservations, int segmentStart) {
        return (int) reservations.stream()
                .filter(reservation -> BookingSchedule.isActive(reservation.getString("estado")))
                .filter(reservation -> BookingSchedule.occupiesSegment(reservation.getString("hora"), segmentStart))
                .count();
    }

    private boolean overlaps(String existingBlock, List<Slot> requestedSlots) {
        return requestedSlots.stream().anyMatch(slot ->
                BookingSchedule.occupiesSegment(existingBlock, slot.startMinutes()));
    }

    private ReservaResponse toReservation(DocumentSnapshot document) {
        List<String> slotKeys = List.of();
        Object storedKeys = document.get("slotKeys");
        if (storedKeys instanceof List<?> keys) {
            slotKeys = keys.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .toList();
        }
        Timestamp timestamp = document.getTimestamp("timestamp");
        return new ReservaResponse(
                document.getId(),
                valueOrDefault(document.getString("usuarioId"), ""),
                valueOrDefault(document.getString("usuarioNombre"), ""),
                valueOrDefault(document.getString("usuarioCorreo"), ""),
                valueOrDefault(document.getString("recintoId"), ""),
                valueOrDefault(document.getString("recintoNombre"), "Desconocido"),
                valueOrDefault(document.getString("fecha"), ""),
                valueOrDefault(document.getString("hora"), ""),
                valueOrDefault(document.getString("estado"), "PENDIENTE"),
                timestamp == null ? null : timestamp.toDate().toInstant(),
                numberOrDefault(document.getLong("cupos"), 1),
                slotKeys
        );
    }

    private RecintoResponse toRecinto(DocumentSnapshot document) {
        return new RecintoResponse(
                document.getId(),
                valueOrDefault(document.getString("nombre"), "Desconocido"),
                valueOrDefault(document.getString("descripcion"), ""),
                valueOrDefault(document.getString("estado"), "DISPONIBLE"),
                numberOrDefault(document.getLong("cuposTotales"), 8)
        );
    }

    private DocumentReference reservationReference(String id) {
        if (id == null || id.isBlank() || id.contains("/")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El identificador de reserva no es válido.");
        }
        return firestore.collection(RESERVATIONS).document(id);
    }

    private DocumentReference venueReference(String id) {
        if (id == null || id.isBlank() || id.contains("/")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El identificador del recinto no es válido.");
        }
        return firestore.collection(VENUES).document(id);
    }

    private void requireExists(DocumentSnapshot document, String message) {
        if (!document.exists()) {
            throw new ApiException(HttpStatus.NOT_FOUND, message);
        }
    }

    private void requireOwnerOrAdmin(DocumentSnapshot reservation, AuthenticatedUser user) {
        if (!user.isAdmin() && !user.uid().equals(reservation.getString("usuarioId"))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "No tienes permiso para consultar esta reserva.");
        }
    }

    private void requireAdmin(AuthenticatedUser user) {
        if (!user.isAdmin()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Esta operación está reservada para administración.");
        }
    }

    private String valueOrDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private int numberOrDefault(Long value, int fallback) {
        return value == null ? fallback : value.intValue();
    }

    private <T> T await(ApiFuture<T> future) {
        try {
            return future.get();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "La operación de Firestore fue interrumpida.");
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause();
            while (cause != null) {
                if (cause instanceof ApiException apiException) {
                    throw apiException;
                }
                cause = cause.getCause();
            }
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "No fue posible completar la operación en Firestore.");
        }
    }
}