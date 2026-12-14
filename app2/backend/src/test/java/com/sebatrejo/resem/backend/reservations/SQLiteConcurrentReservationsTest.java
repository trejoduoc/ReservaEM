package com.sebatrejo.resem.backend.reservations;

import com.sebatrejo.resem.backend.auth.UsuarioEntity;
import com.sebatrejo.resem.backend.auth.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.driver-class-name=org.sqlite.JDBC",
        "spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
        "spring.datasource.hikari.maximum-pool-size=1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.environment=test",
        "app.jwt.secret=test-secret-that-is-long-enough-for-hmac-sha-256"
})
class SQLiteConcurrentReservationsTest {
    private static final Path DATABASE_FILE = createDatabaseFile();

    @Autowired
    private ReservaService reservas;

    @Autowired
    private ReservaRepository reservaRepository;

    @Autowired
    private UsuarioRepository usuarios;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + DATABASE_FILE.toAbsolutePath());
    }

    @Test
    void simultaneousRequestsForTheLastSlotDoNotExceedSqliteCapacity() throws Exception {
        List<UsuarioEntity> alumnos = new ArrayList<>();
        for (int index = 0; index < 13; index++) {
            alumnos.add(new UsuarioEntity(
                    UUID.randomUUID().toString(),
                    "concurrent-%d-%s@example.com".formatted(index, UUID.randomUUID()),
                    "Alumno concurrente %d".formatted(index),
                    "unused-test-hash",
                    "ALUMNO"
            ));
        }
        usuarios.saveAll(alumnos);

        String fecha = LocalDate.now().plusDays(2).format(DateTimeFormatter.ofPattern("dd/MM/uuuu"));
        ReservaRequest solicitud = new ReservaRequest("1", fecha, "12:00 - 13:00");
        for (int index = 0; index < 11; index++) {
            reservas.crear(solicitud, alumnos.get(index).getId());
        }

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = executor.submit(() -> reservarEnParalelo(ready, start, solicitud, alumnos.get(11)));
            Future<Boolean> second = executor.submit(() -> reservarEnParalelo(ready, start, solicitud, alumnos.get(12)));
            assertTrue(ready.await(5, TimeUnit.SECONDS), "Las dos solicitudes deben alcanzar la barrera.");
            start.countDown();

            int accepted = (first.get(30, TimeUnit.SECONDS) ? 1 : 0)
                    + (second.get(30, TimeUnit.SECONDS) ? 1 : 0);
            assertEquals(1, accepted);
            assertEquals(12, reservaRepository.count());
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    private boolean reservarEnParalelo(
            CountDownLatch ready,
            CountDownLatch start,
            ReservaRequest solicitud,
            UsuarioEntity alumno
    ) throws InterruptedException {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("No se liberó la barrera de solicitudes.");
        }
        try {
            reservas.crear(solicitud, alumno.getId());
            return true;
        } catch (ResponseStatusException error) {
            if (error.getStatusCode().value() == 409) return false;
            throw error;
        }
    }

    private static Path createDatabaseFile() {
        try {
            Path directory = Path.of("build", "tmp");
            Files.createDirectories(directory);
            return Files.createTempFile(directory, "resem-concurrency-", ".db");
        } catch (IOException error) {
            throw new ExceptionInInitializerError(error);
        }
    }
}