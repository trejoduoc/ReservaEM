package com.sebatrejo.resem.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.sebatrejo.resem.ui.viewmodel.AuthViewModel

@Composable
fun ResetPasswordScreen(
    token: String,
    authViewModel: AuthViewModel,
    onComplete: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var completed by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Restablecer contraseña", style = MaterialTheme.typography.headlineSmall)
        if (completed) {
            Text("La contraseña se actualizó. Ya puedes iniciar sesión.")
            Button(onClick = onComplete, modifier = Modifier.fillMaxWidth()) {
                Text("Volver al inicio de sesión")
            }
        } else {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it.take(72); validationError = null },
                label = { Text("Nueva contraseña") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = confirmation,
                onValueChange = { confirmation = it.take(72); validationError = null },
                label = { Text("Confirmar contraseña") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            validationError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            authViewModel.authError.value?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = {
                    validationError = when {
                        token.isBlank() -> "El enlace no contiene un token válido. Solicita otro."
                        password.length < 8 -> "La contraseña debe tener al menos 8 caracteres."
                        password != confirmation -> "Las contraseñas no coinciden."
                        else -> null
                    }
                    if (validationError == null) {
                        authViewModel.resetPassword(token, password) { success ->
                            completed = success
                        }
                    }
                },
                enabled = !authViewModel.isLoading.value,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (authViewModel.isLoading.value) {
                    CircularProgressIndicator(strokeWidth = 2.dp)
                } else {
                    Text("Guardar contraseña")
                }
            }
        }
    }
}