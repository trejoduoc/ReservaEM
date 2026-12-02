package com.sebatrejo.resem.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import com.sebatrejo.resem.data.ESTADO_DISPONIBLE
import com.sebatrejo.resem.data.Recinto
import com.sebatrejo.resem.data.mapearRecintoFirestore
import com.sebatrejo.resem.ui.viewmodel.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlumnoHomeScreen(
    authViewModel: AuthViewModel,
    onRecintoSelected: (Recinto) -> Unit,
    onViewMyReservations: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenChatbot: () -> Unit,
    onOpenWeather: () -> Unit,
    onLogout: () -> Unit,
    themeMode: String,
    onThemeModeSelected: (String) -> Unit
) {
    val db = remember { FirebaseFirestore.getInstance() }
    var recintos by remember { mutableStateOf<List<Recinto>>(emptyList()) }
    var isLoadingRecintos by remember { mutableStateOf(true) }
    var recintosError by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }

    DisposableEffect(db) {
        val registration = db.collection("recintos").addSnapshotListener { snapshot, error ->
            if (error != null) {
                recintosError = error.localizedMessage ?: "No se pudieron cargar los recintos."
                isLoadingRecintos = false
            } else {
                recintos = snapshot?.documents
                    ?.map { document -> mapearRecintoFirestore(document.id, document.data.orEmpty()) }
                    ?.sortedBy { it.nombre }
                    .orEmpty()
                recintosError = null
                isLoadingRecintos = false
            }
        }
        onDispose { registration.remove() }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Inicio", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Configuración")
                    }
                    IconButton(onClick = onOpenChatbot) {
                        Icon(Icons.Default.Info, contentDescription = "Ayuda para reservar")
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Cerrar sesión")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Column(modifier = Modifier.padding(22.dp)) {
                        Text(
                            text = "¡Hola, ${authViewModel.currentUserName.ifBlank { "alumno" }}!",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Encuentra tu espacio, elige un horario y solicita tu reserva.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "Estados y cupos sincronizados en tiempo real",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        TextButton(
                            onClick = onOpenWeather,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text("☁")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Consultar clima para planificar")
                        }
                    }
                }
            }
            item {
                Column(modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)) {
                    Text("Espacios deportivos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Estados sincronizados desde Firestore", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (isLoadingRecintos) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Cargando recintos…")
                    }
                }
            } else if (recintosError != null) {
                item {
                    Text(
                        recintosError.orEmpty(),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else if (recintos.isEmpty()) {
                item {
                    Text(
                        "No hay recintos registrados en Firestore.",
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(recintos) { recinto ->
                RecintoCard(recinto = recinto, onClick = { onRecintoSelected(recinto) })
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Configuración") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Tema de la aplicación", style = MaterialTheme.typography.titleSmall)
                    listOf("LIGHT" to "Claro", "DARK" to "Oscuro", "SYSTEM" to "Según el dispositivo").forEach { (value, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onThemeModeSelected(value) },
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

@Composable
fun RecintoCard(recinto: Recinto, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = recinto.estado == ESTADO_DISPONIBLE) { onClick() },
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            CourtIllustration(
                name = recinto.nombre,
                modifier = Modifier.fillMaxWidth().height(132.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = recinto.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = recinto.descripcion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val estadoColor = when (recinto.estado) {
                        com.sebatrejo.resem.data.ESTADO_DISPONIBLE -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.error
                    }
                    Text(
                        text = when (recinto.estado) {
                            com.sebatrejo.resem.data.ESTADO_DISPONIBLE -> "Disponible · ${recinto.cuposTotales} cupos por bloque"
                            com.sebatrejo.resem.data.ESTADO_MANTENCION -> "En mantención · reservas pausadas"
                            else -> "No disponible · reservas pausadas"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = estadoColor,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                }
                Icon(Icons.Default.ArrowForward, contentDescription = "Ver horarios", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
