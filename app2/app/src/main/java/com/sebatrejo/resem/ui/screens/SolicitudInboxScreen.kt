package com.sebatrejo.resem.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.sebatrejo.resem.data.reservaPermiteChat
import com.sebatrejo.resem.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.delay

private data class SolicitudMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val body: String
)

private data class SolicitudChatAccess(
    val ownerId: String,
    val fecha: String,
    val hora: String,
    val estado: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolicitudInboxScreen(
    solicitudId: String,
    authViewModel: AuthViewModel,
    onBack: () -> Unit
) {
    val db = remember { FirebaseFirestore.getInstance() }
    val currentUserId = authViewModel.currentUserId
    val isAdmin = authViewModel.userRole.value == "ADMIN"
    val currentUserName = authViewModel.currentUserName.ifBlank { if (isAdmin) "Administración" else "Alumno" }
    var title by remember { mutableStateOf("Bandeja de la solicitud") }
    var solicitudAccess by remember { mutableStateOf<SolicitudChatAccess?>(null) }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var isLoading by remember { mutableStateOf(true) }
    var isSending by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var messages by remember { mutableStateOf<List<SolicitudMessage>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            nowMillis = System.currentTimeMillis()
        }
    }

    val esParticipante = solicitudAccess?.let {
        currentUserId.isNotBlank() && (isAdmin || it.ownerId == currentUserId)
    } == true
    val chatVigente = solicitudAccess?.let {
        reservaPermiteChat(it.estado, it.fecha, it.hora, nowMillis)
    } == true
    val isAuthorized = esParticipante && chatVigente
    val accessError = when {
        solicitudAccess == null -> null
        !esParticipante -> "Solo el alumno solicitante y administración pueden leer este hilo."
        !chatVigente -> "El chat solo está disponible para reservas pendientes o aprobadas dentro de la semana de disponibilidad y hasta el término del bloque."
        else -> null
    }

    DisposableEffect(solicitudId, currentUserId, isAdmin) {
        val registration = db.collection("reservas").document(solicitudId)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || !snapshot.exists()) {
                    solicitudAccess = null
                    errorMessage = "No se pudo encontrar esta solicitud."
                    isLoading = false
                } else {
                    val ownerId = snapshot.getString("usuarioId") ?: ""
                    val fecha = snapshot.getString("fecha") ?: ""
                    val hora = snapshot.getString("hora") ?: ""
                    val estado = snapshot.getString("estado") ?: ""
                    solicitudAccess = SolicitudChatAccess(ownerId, fecha, hora, estado)
                    title = "${snapshot.getString("recintoNombre") ?: "Reserva"} · $fecha"
                    errorMessage = null
                    isLoading = false
                }
            }
        onDispose { registration.remove() }
    }

    DisposableEffect(solicitudId, isAuthorized) {
        var registration: ListenerRegistration? = null
        if (isAuthorized) {
            registration = db.collection("reservas").document(solicitudId)
                .collection("mensajes")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        errorMessage = "No se pudieron cargar los mensajes."
                    } else {
                        messages = snapshot?.documents?.map { document ->
                            SolicitudMessage(
                                id = document.id,
                                senderId = document.getString("senderId") ?: "",
                                senderName = document.getString("senderName") ?: "Usuario",
                                body = document.getString("body") ?: ""
                            )
                        } ?: emptyList()
                        errorMessage = null
                    }
                }
        }
        onDispose { registration?.remove() }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    fun sendMessage() {
        val body = draft.trim()
        if (!isAuthorized || body.isEmpty() || isSending || currentUserId.isBlank()) return
        isSending = true
        val requestRef = db.collection("reservas").document(solicitudId)
        val messageRef = requestRef.collection("mensajes").document()
        val now = Timestamp.now()
        db.runTransaction { transaction ->
            val reservation = transaction.get(requestRef)
            val ownerId = reservation.getString("usuarioId") ?: ""
            val fecha = reservation.getString("fecha") ?: ""
            val hora = reservation.getString("hora") ?: ""
            val estado = reservation.getString("estado") ?: ""
            check(reservation.exists() && (isAdmin || ownerId == currentUserId)) {
                "No tienes acceso a esta reserva."
            }
            check(reservaPermiteChat(estado, fecha, hora, System.currentTimeMillis())) {
                "El chat de esta reserva ya no está disponible."
            }
            transaction.set(
                messageRef,
                mapOf("senderId" to currentUserId, "senderName" to currentUserName, "body" to body, "timestamp" to now)
            )
            transaction.update(requestRef, mapOf("ultimoMensaje" to body, "ultimaActualizacionMensajes" to now))
            true
        }.addOnSuccessListener {
            draft = ""
            isSending = false
        }.addOnFailureListener { error ->
            errorMessage = error.message ?: "No se pudo enviar el mensaje. Inténtalo nuevamente."
            isSending = false
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Volver") }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        }
    ) { padding ->
        when {
            isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            !isAuthorized -> Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(accessError ?: errorMessage ?: "No tienes acceso a esta bandeja.", color = MaterialTheme.colorScheme.error)
            }
            else -> Column(Modifier.fillMaxSize().padding(padding).padding(12.dp)) {
                if (messages.isEmpty()) {
                    Text(
                        "Esta conversación pertenece solo a esta solicitud. Escribe aquí para coordinar con administración.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { message ->
                        val mine = message.senderId == currentUserId
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                            Card(
                                modifier = Modifier.fillMaxWidth(0.86f),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(message.senderName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(message.body, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                    }
                }
                errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(6.dp)) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Escribe un mensaje") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendMessage() }),
                        enabled = !isSending,
                        maxLines = 3
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = { sendMessage() }, enabled = draft.isNotBlank() && !isSending) {
                        if (isSending) CircularProgressIndicator(Modifier.size(22.dp))
                        else Icon(Icons.Default.Send, contentDescription = "Enviar mensaje")
                    }
                }
            }
        }
    }
}