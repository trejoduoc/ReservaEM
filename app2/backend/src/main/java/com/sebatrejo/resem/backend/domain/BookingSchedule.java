package com.sebatrejo.resem.backend.domain;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class BookingSchedule {

    private static final ZoneId TIME_ZONE = ZoneId.of("America/Santiago");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final Pattern TIME_PATTERN = Pattern.compile("(\\d{1,2}):(\\d{2})");

    private BookingSchedule() {
    }

    public static List<Slot> segments(String recintoId, String fecha, String bloque) {
        if (recintoId == null || recintoId.isBlank() || recintoId.contains("/")) {
            throw new IllegalArgumentException("El identificador del recinto no es válido.");
        }
        parseDate(fecha);
        String[] times = bloque == null ? new String[0] : bloque.split(" - ", -1);
        if (times.length != 2) {
            throw new IllegalArgumentException("El horario debe tener el formato HH:mm - HH:mm.");
        }

        int start = parseMinutes(times[0]);
        int end = parseMinutes(times[1]);
        if (end - start != 60 || start < 8 * 60 || start % 30 != 0 || end > 20 * 60) {
            throw new IllegalArgumentException("El horario debe ser un bloque disponible de una hora entre 08:00 y 20:00.");
        }

        String safeDate = fecha.replace('/', '-');
        List<Slot> slots = new ArrayList<>();
        for (int minute = start; minute < end; minute += 30) {
            String key = recintoId + "_" + safeDate + "_" + String.format(Locale.ROOT, "%04d", minute);
            slots.add(new Slot(minute, key));
        }
        return List.copyOf(slots);
    }

    public static void validateFuture(String fecha, String bloque) {
        LocalDate date = parseDate(fecha);
        String[] times = bloque.split(" - ", -1);
        if (times.length != 2) {
            throw new IllegalArgumentException("El horario debe tener el formato HH:mm - HH:mm.");
        }
        LocalDateTime start = LocalDateTime.of(date, LocalTime.of(0, 0).plusMinutes(parseMinutes(times[0])));
        if (!start.atZone(TIME_ZONE).isAfter(ZonedDateTime.now(TIME_ZONE))) {
            throw new IllegalArgumentException("Solo se pueden solicitar reservas futuras.");
        }
    }

    public static boolean isActive(String status) {
        return "PENDIENTE".equals(status) || "APROBADA".equals(status);
    }

    public static boolean occupiesSegment(String block, int segmentStart) {
        String[] times = block == null ? new String[0] : block.split(" - ", -1);
        if (times.length != 2) {
            return false;
        }
        try {
            int start = parseMinutes(times[0]);
            int end = parseMinutes(times[1]);
            return start < segmentStart + 30 && segmentStart < end;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static int parseMinutes(String time) {
        Matcher matcher = TIME_PATTERN.matcher(time.trim());
        if (!matcher.matches()) {
            throw new IllegalArgumentException("La hora no tiene un formato válido.");
        }
        int hour = Integer.parseInt(matcher.group(1));
        int minute = Integer.parseInt(matcher.group(2));
        if (hour < 0 || hour > 23 || minute > 59) {
            throw new IllegalArgumentException("La hora no tiene un formato válido.");
        }
        return hour * 60 + minute;
    }

    private static LocalDate parseDate(String date) {
        if (date == null || date.isBlank()) {
            throw new IllegalArgumentException("La fecha no tiene un formato válido (dd/MM/yyyy).");
        }
        try {
            return LocalDate.parse(date, DATE_FORMAT);
        } catch (DateTimeException exception) {
            throw new IllegalArgumentException("La fecha no tiene un formato válido (dd/MM/yyyy).", exception);
        }
    }

    public record Slot(int startMinutes, String key) {
    }
}