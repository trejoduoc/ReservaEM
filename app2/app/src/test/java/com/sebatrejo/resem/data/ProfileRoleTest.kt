package com.sebatrejo.resem.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileRoleTest {

    @Test
    fun normalizesPrimaryRoleAndPrefersItOverLegacyRole() {
        assertEquals("ADMIN", resolveUserRole(" admin ", "ALUMNO"))
    }

    @Test
    fun usesLegacyRoleWhenPrimaryRoleIsBlank() {
        assertEquals("ADMIN", resolveUserRole(" ", "admin"))
    }

    @Test
    fun defaultsToStudentWhenProfileHasNoRole() {
        assertEquals("ALUMNO", resolveUserRole(null, null))
    }
}