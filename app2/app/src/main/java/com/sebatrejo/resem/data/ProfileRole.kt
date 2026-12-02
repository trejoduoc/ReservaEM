package com.sebatrejo.resem.data

import java.util.Locale

fun resolveUserRole(role: String?, legacyRole: String?): String {
    val configuredRole = sequenceOf(role, legacyRole)
        .mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }
        .firstOrNull()
    return configuredRole?.uppercase(Locale.ROOT) ?: "ALUMNO"
}