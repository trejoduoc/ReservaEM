package com.sebatrejo.resem.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sebatrejo.resem.data.ReservaItem
import com.sebatrejo.resem.data.ReservationRepository
import com.sebatrejo.resem.data.toApiMessage
import com.sebatrejo.resem.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminHomeScreen(
    authViewModel: AuthViewModel? = null,
    onOpenMessages: () -> Unit = {},
    onOpenReservationInbox: (String) -> Unit = {},
    onLogout: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var isUpdating by remember { mutableStateOf(false) }
    var refreshVersion by remember { mutableIntStateOf(0) }
    var actionMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // Tres listas: pendientes, aprobadas, rechazadas
    var reservasPendientes by remember { mutableStateOf<List<ReservaItem>>(emptyList()) }
    var reservasAprobadas by remember { mutableStateOf<List<ReservaItem>>(emptyList()) }
    var reservasRechazadas by remember { mutableStateOf<List<ReservaItem>>(emptyList()) }

    val tabs = listOf("Pendientes", "Aprobadas", "Rechazadas")

    LaunchedEffect(refreshVersion) {
        isLoading = true
        try {
            val allReservas = ReservationRepository.getReservas().map { it.toItem() }
            reservasPendientes = allReservas.filter { it.estado == "PENDIENTE" }
            reservasAprobadas = allReservas.filter { it.estado == "APROBADA" }
            reservasRechazadas = allReservas.filter { it.estado == "RECHAZADA" }
            actionMessage = null
        } catch (error: Exception) {
            actionMessage = "Error al cargar reservas: ${error.toApiMessage()}"
        } finally {
            isLoading = false
        }
    }

    fun actualizarEstado(id: String, estado: String) {
        if (isUpdating) return
        scope.launch {
            isUpdating = true
            actionMessage = null
            try {
                val updatedReservation = actualizarEstadoReserva(id, estado)
                actionMessage = if (updatedReservation.estado == "APROBADA") {
                    "Solicitud aprobada."
                } else {
                    "Solicitud rechazada y cupos liberados."
                }
                refreshVersion++
            } catch (error: Exception) {
                actionMessage = "Error al actualizar la solicitud: ${error.toApiMessage()}"
            } finally {
                isUpdating = false
            }
        }
    }

    val currentReservas = when (selectedTab) {
        1 -> reservasAprobadas
        2 -> reservasRechazadas
        else -> reservasPendientes
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Panel del Teniente", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        authViewModel?.logout()
                        onLogout()
                    }) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Cerrar Sesión")
                    }
                },
                actions = {
                    IconButton(onClick = onOpenMessages) {
                        Icon(Icons.Default.Email, contentDescription = "Mensajes de alumnos")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            actionMessage?.let { message ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        message,
                        color = if (message.startsWith("Error")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    if (message.startsWith("Error")) {
                        TextButton(onClick = { refreshVersion++ }) { Text("Reintentar") }
                    }
                }
            }
            // Tabs
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                tabs.forEachIndexed { index, title ->
                    val count = when (index) {
                        0 -> reservasPendientes.size
                        1 -> reservasAprobadas.size
                        2 -> reservasRechazadas.size
                        else -> 0
                    }
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = title, fontSize = 13.sp)
                                if (count > 0) {
                                    Text(
                                        text = "($count)",
                                        fontSize = 11.sp,
                                        color = if (selectedTab == index) MaterialTheme.colorScheme.primary else Color.Gray
                                    )
                                }
                            }
                        }
                    )
                }
            }

            // Contenido
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (currentReservas.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = when (selectedTab) {
                                1 -> "No hay reservas aprobadas"
                                2 -> "No hay reservas rechazadas"
                                else -> "No hay solicitudes pendientes 🎖️"
                            },
                            fontSize = 18.sp,
                            color = Color.Gray
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(currentReservas) { reserva ->
                        when (selectedTab) {
                            0 -> {
                                // Pendientes: mostrar botones de aprobar/rechazar
                                AdminReservaCard(
                                    reserva = reserva,
                                    showActions = true,
                                    onApprove = { actualizarEstado(reserva.id, "APROBADA") },
                                    onReject = { actualizarEstado(reserva.id, "RECHAZADA") },
                                    onOpenInbox = { onOpenReservationInbox(reserva.id) }
                                )
                            }
                            else -> {
                                // Historial: solo mostrar info
                                AdminReservaCard(
                                    reserva = reserva,
                                    showActions = false,
                                    onApprove = {},
                                    onReject = {},
                                    onOpenInbox = { onOpenReservationInbox(reserva.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminReservaCard(
    reserva: ReservaItem,
    showActions: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onOpenInbox: () -> Unit
) {
    val statusColor = when (reserva.estado) {
        "APROBADA" -> Color(0xFF4CAF50)
        "RECHAZADA" -> Color.Red
        else -> Color(0xFFFFC107)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Encabezado con recinto y estado
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = reserva.recintoNombre, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(text = "📅 ${reserva.fecha}", color = Color.Gray, fontSize = 14.sp)
                    Text(text = "🕐 ${reserva.hora}", color = Color.Gray, fontSize = 14.sp)
                }
                Badge(containerColor = statusColor) {
                    Text(reserva.estado, color = Color.White, fontSize = 11.sp)
                }
            }

            Divider(modifier = Modifier.padding(vertical = 12.dp))

            // Datos del solicitante
            Column {
                Text(
                    text = "Solicitante:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.Gray
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = reserva.usuarioNombre, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = reserva.usuarioCorreo, fontSize = 13.sp, color = Color.Gray)
                }
            }

            // Botones de acción (solo para pendientes)
            OutlinedButton(onClick = onOpenInbox, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Abrir bandeja de esta solicitud")
            }

            AnimatedVisibility(
                visible = showActions,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Rechazar", fontSize = 13.sp)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Aprobar", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

private suspend fun actualizarEstadoReserva(id: String, estado: String): ReservaItem {
    return ReservationRepository.cambiarEstado(id, estado).toItem()
}

