package com.sebatrejo.resem.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sebatrejo.resem.ui.viewmodel.AuthViewModel

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onLoginSuccess: (String) -> Unit,
    themeMode: String,
    onThemeModeSelected: (String) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var isRegistering by remember { mutableStateOf(false) }
    var isRecovering by remember { mutableStateOf(false) }
    var recoveryMessage by remember { mutableStateOf<String?>(null) }

    fun validateInputs(): Boolean {
        validationError = null
        if (isRegistering && nombre.isBlank()) {
            validationError = "Ingresa tu nombre."
            return false
        }
        if (email.isBlank()) {
            validationError = if (isRegistering || isRecovering) "Ingresa tu correo." else "Ingresa tu usuario o correo."
            return false
        }
        if ((isRegistering || isRecovering) && !email.contains("@")) {
            validationError = "El correo debe tener un formato válido (ej: usuario@duocuc.cl)."
            return false
        }
        if (isRecovering) return true
        if (password.isBlank()) {
            validationError = "Por favor ingresa tu contraseña."
            return false
        }
        if (password.length < if (isRegistering) 8 else 6) {
            validationError = if (isRegistering) "La contraseña debe tener al menos 8 caracteres." else "La contraseña debe tener al menos 6 caracteres."
            return false
        }
        return true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
        // Icono y título
        Surface(
            modifier = Modifier.size(72.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.primary
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Place,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Escuela Militar",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Gestión de Recintos Deportivos",
            fontSize = 16.sp,
            modifier = Modifier.padding(bottom = 32.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (isRegistering) {
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it; validationError = null },
                label = { Text("Nombre completo") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(20.dp)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Campo de correo o usuario
        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                validationError = null
            },
            label = {
                Text(
                    when {
                        isRegistering -> "Correo Institucional"
                        isRecovering -> "Correo registrado"
                        else -> "Usuario o correo"
                    }
                )
            },
            leadingIcon = {
                Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(20.dp))
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = MaterialTheme.shapes.medium
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (!isRecovering) {
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    validationError = null
                },
                label = { Text("Contraseña") },
                leadingIcon = {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(20.dp))
                },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )
        }

        validationError?.let { error ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Error de autenticación
        viewModel.authError.value?.let { error ->
            Spacer(modifier = Modifier.height(8.dp))
            AnimatedVisibility(visible = true, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = error, color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 13.sp)
                    }
                }
            }
        }

        recoveryMessage?.let { message ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(message, color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth())
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Botón de autenticación
        Button(
            onClick = {
                if (validateInputs()) {
                    if (isRecovering) {
                        recoveryMessage = null
                        viewModel.requestPasswordReset(email) { message ->
                            recoveryMessage = message
                        }
                    } else {
                        val authenticate: ((Boolean) -> Unit) -> Unit = if (isRegistering) {
                            { onResult -> viewModel.register(nombre, email, password, onResult) }
                        } else {
                            { onResult -> viewModel.login(email, password, onResult) }
                        }
                        authenticate { success ->
                            if (success) onLoginSuccess(viewModel.userRole.value ?: "ALUMNO")
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            enabled = !viewModel.isLoading.value,
            shape = MaterialTheme.shapes.medium
        ) {
            if (viewModel.isLoading.value) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    when {
                        isRegistering -> "Crear cuenta"
                        isRecovering -> "Solicitar enlace"
                        else -> "Iniciar sesión"
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (isRecovering) {
            TextButton(onClick = {
                isRecovering = false
                recoveryMessage = null
                validationError = null
                viewModel.authError.value = null
            }) {
                Text("Volver a iniciar sesión")
            }
        } else {
            TextButton(onClick = {
                isRegistering = !isRegistering
                recoveryMessage = null
                validationError = null
                viewModel.authError.value = null
            }) {
                Text(if (isRegistering) "Ya tengo cuenta · Iniciar sesión" else "¿No tienes cuenta? Regístrate")
            }
        }

        if (!isRegistering && !isRecovering) {
            TextButton(onClick = {
                isRecovering = true
                recoveryMessage = null
                validationError = null
                viewModel.authError.value = null
            }) {
                Text("¿Olvidaste tu contraseña?")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = when {
                isRegistering -> "Las cuentas nuevas se crean con rol alumno"
                isRecovering -> "Si el correo existe, recibirás un enlace de recuperación"
                else -> "Acceso para alumnos y administración"
            },
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
        }

        IconButton(
            onClick = { showSettings = true },
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
        ) {
            Icon(Icons.Default.Settings, contentDescription = "Configuración")
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Configuración") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Tema de la aplicación", style = MaterialTheme.typography.titleSmall)
                    listOf("LIGHT" to "Claro", "DARK" to "Oscuro", "SYSTEM" to "Según el dispositivo")
                        .forEach { (value, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onThemeModeSelected(value) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = themeMode == value,
                                    onClick = { onThemeModeSelected(value) }
                                )
                                Text(label)
                            }
                        }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettings = false }) { Text("Listo") }
            }
        )
    }
}