package com.sebatrejo.resem.ui.navigation

internal fun roleDestination(role: String?): String? = when (role) {
    "ADMIN" -> "admin_home"
    "ALUMNO" -> "alumno_home"
    "ENCARGADO_RECINTO" -> "encargado_home"
    "SUPERVISOR" -> "supervisor_home"
    else -> null
}