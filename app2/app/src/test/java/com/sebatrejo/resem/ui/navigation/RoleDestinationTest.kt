package com.sebatrejo.resem.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RoleDestinationTest {
    @Test
    fun routesEachImplementedRoleToItsOwnHome() {
        assertEquals("admin_home", roleDestination("ADMIN"))
        assertEquals("alumno_home", roleDestination("ALUMNO"))
        assertEquals("encargado_home", roleDestination("ENCARGADO_RECINTO"))
        assertEquals("supervisor_home", roleDestination("SUPERVISOR"))
    }

    @Test
    fun unknownOrMissingRoleDoesNotFallBackToStudent() {
        assertNull(roleDestination("UNRECOGNIZED"))
        assertNull(roleDestination(null))
    }
}