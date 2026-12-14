package com.sebatrejo.resem.backend;

import com.sebatrejo.resem.backend.recintos.RecintoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:sqlite::memory:",
        "spring.datasource.driver-class-name=org.sqlite.JDBC",
        "spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
        "spring.datasource.hikari.maximum-pool-size=1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=test-secret-that-is-long-enough-for-hmac-sha-256"
})
class SQLitePersistenceTest {
    @Autowired
    private RecintoRepository recintos;

    @Test
    void createsSchemaAndSeedsTheVenueCatalogInSqlite() {
        assertEquals(14, recintos.count());
    }
}