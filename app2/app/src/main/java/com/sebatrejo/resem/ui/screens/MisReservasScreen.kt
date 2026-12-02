package com.sebatrejo.resem.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.sebatrejo.resem.data.ReservaItem
import com.sebatrejo.resem.data.eliminarReservaYLiberarCupos
import com.sebatrejo.resem.data.reservaPermiteChat
import com.sebatrejo.resem.ui.viewmodel.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MisReservasScreen(
    authViewModel: AuthViewModel,
    onBack: () -> Unit,
    onOpenInbox: (String) -> Unit
) {
    val db = FirebaseFirestore.getInstance()
    val currentUserId = authViewModel.currentUserId.ifBlank { "anonymous" }

    var misReservas by remember { mutableStateOf<List<ReservaItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedFilter by remember { mutableIntStateOf(0) } // 0=Todas, 1=Pendientes, 2=Aprobadas, 3=Rechazadas
    var solicitudAEliminar by remember { mutableStateOf<ReservaItem?>(null) }
    var isDeleting by remember { mutableStateOf(false) }
    var actionMessage by remember { mutableStateOf<String?>(null) }

    val filters = listOf("Todas", "Pendientes", "Aprobadas", "Rechazadas")

    LaunchedEffect(Unit) {
        db.collection("reservas")
            .whereEqualTo("usuarioId", currentUserId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { value, error ->
                if (error != null) {
                    isLoading = false
                    return@addSnapshotListener
                }

                misReservas = value?.documents?.map { doc ->
                    ReservaItem(
                        id = doc.id,
                        recintoNombre = doc.getString("recintoNombre") ?: "Desconocido",
                        fecha = doc.getString("fecha") ?: "Sin fecha",
                        hora = doc.getString("hora") ?: "Sin hora",
                        estado = doc.getString("estado") ?: "PENDIENTE",
                        usuarioNombre = doc.getString("usuarioNombre") ?: "",
                        usuarioCorreo = doc.getString("usuarioCorreo") ?: ""
                    )
                } ?: emptyList()
                isLoading = false
            }
    }

    // selectedFilter: 0=Todas, 1=Pendientes, 2=Aprobadas, 3=Rechazadas
    val filteredReservas = when (selectedFilter) {
        1 -> misReservas.filter { it.estado == "PENDIENTE" }
        2 -> misReservas.filter { it.estado == "APROBADA" }
        3 -> misReservas.filter { it.estado == "RECHAZADA" }
        else -> misReservas
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Mis Reservas", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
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
                Text(
                    message,
                    color = if (message.startsWith("Error")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            // Filtros
            if (!isLoading && misReservas.isNotEmpty()) {
                ScrollableTabRow(
                    selectedTabIndex = selectedFilter,
                    edgePadding = 8.dp,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    filters.forEachIndexed { index, title ->
                        val count = when (index) {
                            0 -> misReservas.size
                            1 -> misReservas.count { it.estado == "PENDIENTE" }
                            2 -> misReservas.count { it.estado == "APROBADA" }
                            3 -> misReservas.count { it.estado == "RECHAZADA" }
                            else -> 0
                        }
                        Tab(
                            selected = selectedFilter == index,
                            onClick = { selectedFilter = index },
                            text = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(text = title, fontSize = 12.sp)
                                    if (count > 0) {
                                        Text(
                                            text = "($count)",
                                            fontSize = 10.sp,
                                            color = if (selectedFilter == index) MaterialTheme.colorScheme.primary else Color.Gray
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Cargando tus reservas...", fontSize = 14.sp, color = Color.Gray)
                    }
                }
            } else if (filteredReservas.isEmpty()) {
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
                            text = when (selectedFilter) {
                                1 -> "No tienes solicitudes pendientes"
                                2 -> "No tienes reservas aprobadas"
                                3 -> "No tienes reservas rechazadas"
                                else -> "Aún no tienes reservas realizadas 🕒"
                            },
                            fontSize = 16.sp,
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
                    items(filteredReservas) { reserva ->
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(animationSpec = tween(300)) + slideInVertically(
                                initialOffsetY = { it },
                                animationSpec = tween(300)
                            )
                        ) {
                            ReservaStatusCard(
                                reserva = reserva,
                                onOpenInbox = { onOpenInbox(reserva.id) },
                                onDelete = { solicitudAEliminar = reserva }
                            )
                        }
                    }
                }
            }
        }
    }

    solicitudAEliminar?.let { reserva ->
        AlertDialog(
            onDismissRequest = { if (!isDeleting) solicitudAEliminar = null },
            title = { Text("Eliminar solicitud") },
            text = { Text("¿Quieres eliminar la solicitud de ${reserva.recintoNombre} del ${reserva.fecha} a las ${reserva.hora}? Los cupos se liberarán para otros alumnos.") },
            confirmButton = {
                Button(onClick = {
                    isDeleting = true
                    actionMessage = null
                    eliminarReservaYLiberarCupos(db, reserva.id, currentUserId) { error ->
                        isDeleting = false
                        if (error == null) {
                            actionMessage = "Solicitud eliminada y cupos liberados."
                            solicitudAEliminar = null
                        } else {
                            actionMessage = "Error al eliminar: $error"
                        }
                    }
                }, enabled = !isDeleting) {
                    if (isDeleting) CircularProgressIndicator(modifier = Modifier.size(18.dp)) else Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { solicitudAEliminar = null }, enabled = !isDeleting) { Text("Conservar") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3Api::class)
@Composable
fun ReservaStatusCard(
    reserva: ReservaItem,
    onOpenInbox: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val chatDisponible = reservaPermiteChat(reserva.estado, reserva.fecha, reserva.hora)
    val statusColor = when (reserva.estado) {
        "APROBADA" -> Color(0xFF4CAF50)
        "RECHAZADA" -> Color.Red
        else -> Color(0xFFFFC107)
    }
    val icon = when (reserva.estado) {
        "APROBADA" -> Icons.Default.CheckCircle
        "RECHAZADA" -> Icons.Default.Close
        else -> Icons.Default.Warning
    }
    val statusText = when (reserva.estado) {
        "APROBADA" -> "Aprobada"
        "RECHAZADA" -> "Rechazada"
        else -> "Pendiente"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Icono de estado
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = statusColor.copy(alpha = 0.15f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Info del recinto
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = reserva.recintoNombre,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "📅 ${reserva.fecha}",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = "🕐 ${reserva.hora}",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                }

                // Badge de estado
                Column(horizontalAlignment = Alignment.End) {
                    Badge(containerColor = statusColor) {
                        Text(statusText, color = Color.White, fontSize = 11.sp)
                    }
                }
            }

            if (reserva.estado == "APROBADA") {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        val intent = createCalendarEventIntent(reserva.recintoNombre, reserva.fecha, reserva.hora)
                        if (intent != null) {
                            try {
                                context.startActivity(intent)
                            } catch (_: android.content.ActivityNotFoundException) {
                                android.widget.Toast.makeText(context, "No hay una aplicación de calendario disponible.", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            android.widget.Toast.makeText(context, "No se pudo interpretar la fecha u horario.", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Añadir a Google Calendar")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (chatDisponible) {
                    OutlinedButton(onClick = onOpenInbox, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Chat con administración")
                    }
                }
                if (reserva.estado == "PENDIENTE" || reserva.estado == "APROBADA") {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar solicitud", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
