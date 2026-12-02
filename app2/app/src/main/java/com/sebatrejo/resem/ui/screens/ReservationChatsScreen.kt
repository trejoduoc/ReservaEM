package com.sebatrejo.resem.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.sebatrejo.resem.data.reservaPermiteChat
import com.sebatrejo.resem.data.reservaTieneMensajesExpirados
import com.sebatrejo.resem.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.delay

private data class ReservaChat(
    val id: String,
    val ownerId: String,
    val persona: String,
    val recinto: String,
    val fecha: String,
    val hora: String,
    val estado: String,
    val ultimoMensaje: String
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ReservationChatsScreen(
    authViewModel: AuthViewModel,
    onBack: () -> Unit,
    onOpenReservation: (String) -> Unit
) {
    val db = remember { FirebaseFirestore.getInstance() }
    val currentUserId = authViewModel.currentUserId
    val isAdmin = authViewModel.userRole.value == "ADMIN"
    var reservas by remember { mutableStateOf<List<ReservaChat>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    val limpiezaIntentada = remember { mutableSetOf<String>() }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            nowMillis = System.currentTimeMillis()
        }
    }

    DisposableEffect(currentUserId, isAdmin) {
        var registration: ListenerRegistration? = null
        if (currentUserId.isBlank()) {
            errorMessage = "Inicia sesión para consultar tus mensajes."
            isLoading = false
        } else {
            val query = if (isAdmin) {
                db.collection("reservas")
            } else {
                db.collection("reservas").whereEqualTo("usuarioId", currentUserId)
            }
            registration = query.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    errorMessage = "No se pudieron cargar las conversaciones."
                    isLoading = false
                } else {
                    val documentos = snapshot?.documents.orEmpty()
                    val nuevasReservas = documentos.mapNotNull { document ->
                        val ownerId = document.getString("usuarioId") ?: return@mapNotNull null
                        val fecha = document.getString("fecha") ?: ""
                        val hora = document.getString("hora") ?: ""
                        val estado = document.getString("estado") ?: ""
                        ReservaChat(
                            id = document.id,
                            ownerId = ownerId,
                            persona = document.getString("usuarioNombre") ?: "Alumno",
                            recinto = document.getString("recintoNombre") ?: "Reserva",
                            fecha = fecha,
                            hora = hora,
                            estado = estado,
                            ultimoMensaje = document.getString("ultimoMensaje").orEmpty()
                        )
                    }.sortedBy { it.fecha + it.hora }
                    reservas = nuevasReservas
                    errorMessage = null
                    isLoading = false
                }
            }
        }
        onDispose { registration?.remove() }
    }

    val chats = reservas.filter { chat ->
        (isAdmin || chat.ownerId == currentUserId) &&
            reservaPermiteChat(chat.estado, chat.fecha, chat.hora, nowMillis)
    }

    LaunchedEffect(reservas, nowMillis) {
        reservas.forEach { reserva ->
            if (reservaTieneMensajesExpirados(reserva.fecha, reserva.hora, nowMillis) && limpiezaIntentada.add(reserva.id)) {
                eliminarMensajesExpirados(db, reserva.id)
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Mensajes", fontWeight = FontWeight.Bold) },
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
        when {
            isLoading -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            errorMessage != null -> Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center
            ) { Text(errorMessage.orEmpty(), color = MaterialTheme.colorScheme.error) }

            chats.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Email,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        if (isAdmin) "No hay reservas vigentes con chat disponible."
                        else "No tienes chats disponibles. Aparecerán aquí cuando tengas una solicitud pendiente o aprobada dentro de la semana de disponibilidad.",
                        modifier = Modifier.padding(top = 12.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(chats, key = { it.id }) { chat ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenReservation(chat.id) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(
                                if (isAdmin) "${chat.persona} · ${chat.recinto}" else "Administración · ${chat.recinto}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text("${chat.fecha} · ${chat.hora}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                chat.ultimoMensaje.ifBlank { "Iniciar conversación sobre esta reserva" },
                                modifier = Modifier.padding(top = 6.dp),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun eliminarMensajesExpirados(db: FirebaseFirestore, reservaId: String) {
    db.collection("reservas").document(reservaId).collection("mensajes").get()
        .addOnSuccessListener { snapshot ->
            snapshot.documents.chunked(450).forEach { documentos ->
                val batch = db.batch()
                documentos.forEach { batch.delete(it.reference) }
                batch.commit()
            }
        }
}