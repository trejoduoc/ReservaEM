package com.sebatrejo.resem.backend.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DemoUsersBootstrapTest {
    @Test
    void enabledDemoSeedIsRejectedInProduction() {
        DemoUsersBootstrap bootstrap = new DemoUsersBootstrap(null, null, true, "production", "");

        assertThrows(IllegalStateException.class, () -> bootstrap.run(null));
    }

    @Test
    void disabledDemoSeedRemainsSafeInProduction() {
        DemoUsersBootstrap bootstrap = new DemoUsersBootstrap(null, null, false, "production", "");

        assertDoesNotThrow(() -> bootstrap.run(null));
    }

    @Test
    void enabledDemoSeedRequiresConfiguredPassword() {
        DemoUsersBootstrap bootstrap = new DemoUsersBootstrap(null, null, true, "evaluation", " ");

        assertThrows(IllegalStateException.class, () -> bootstrap.run(null));
    }

    @Test
    void enabledDemoSeedRejectsPasswordLongerThanCharacterLimit() {
        DemoUsersBootstrap bootstrap = new DemoUsersBootstrap(null, null, true, "evaluation", "a".repeat(73));

        assertThrows(IllegalStateException.class, () -> bootstrap.run(null));
    }

    @Test
    void enabledDemoSeedRejectsWhitespaceOnlyPassword() {
        DemoUsersBootstrap bootstrap = new DemoUsersBootstrap(null, null, true, "evaluation", "        ");

        assertThrows(IllegalStateException.class, () -> bootstrap.run(null));
    }

    @Test
    void enabledDemoSeedRejectsPasswordExceedingBcryptByteLimit() {
        DemoUsersBootstrap bootstrap = new DemoUsersBootstrap(null, null, true, "evaluation", "é".repeat(37));

        assertThrows(IllegalStateException.class, () -> bootstrap.run(null));
    }
}