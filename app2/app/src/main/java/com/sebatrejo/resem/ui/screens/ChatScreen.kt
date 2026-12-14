package com.sebatrejo.resem.ui.screens

/*

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.sp
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.sebatrejo.resem.ui.viewmodel.AuthViewModel

private data class ChatConversation(
    val id: String,
    val studentId: String,
    val studentName: String,
    val adminId: String,
    val adminName: String,
    val lastMessage: String,
    val updatedAt: Timestamp?
)

private data class ChatMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val body: String
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(authViewModel: AuthViewModel, onBack: () -> Unit) {
    val db = remember { FirebaseFirestore.getInstance() }
    val currentUserId = authViewModel.currentUserId
    val isAdmin = authViewModel.userRole.value == "ADMIN"
    val currentUserName = authViewModel.currentUserName.ifBlank {
        if (isAdmin) "Administrador" else "Alumno"
    }

    var conversations by remember { mutableStateOf<List<ChatConversation>>(emptyList()) }
    var activeConversation by remember { mutableStateOf<ChatConversation?>(null) }
    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isSending by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val messageListState = rememberLazyListState()

    DisposableEffect(currentUserId, isAdmin) {
        var registration: ListenerRegistration? = null
        if (currentUserId.isBlank()) {
            errorMessage = "Inicia sesión para consultar tus mensajes."
            isLoading = false
        } else if (isAdmin) {
            registration = db.collection("conversaciones")
                .whereEqualTo("adminId", currentUserId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        errorMessage = "No se pudieron cargar las conversaciones."
                        isLoading = false
                    } else {
                        conversations = snapshot?.documents?.mapNotNull { document ->
                            val studentId = document.getString("studentId") ?: return@mapNotNull null
                            ChatConversation(
                                id = document.id,
                                studentId = studentId,
                                studentName = document.getString("studentName") ?: "Alumno",
                                adminId = document.getString("adminId") ?: currentUserId,
                                adminName = document.getString("adminName") ?: currentUserName,
                                lastMessage = document.getString("lastMessage") ?: "Inicia la conversación",
                                updatedAt = document.getTimestamp("updatedAt")
                            )
                        }?.sortedByDescending { it.updatedAt?.seconds ?: 0L } ?: emptyList()
                        errorMessage = null
                        isLoading = false
                    }
                }
        } else {
            db.collection("users")
                .whereEqualTo("role", "ADMIN")
                .limit(1)
                .get()
                .addOnSuccessListener { admins ->
                    val admin = admins.documents.firstOrNull()
                    if (admin == null) {
                        errorMessage = "No hay un administrador disponible para atenderte."
                        isLoading = false
                    } else {
                        val conversationRef = db.collection("conversaciones").document(currentUserId)
                        conversationRef.get()
                            .addOnSuccessListener { existing ->
                                val adminId = existing.getString("adminId") ?: admin.id
                                val adminName = existing.getString("adminName")
                                    ?: admin.getString("nombre")
                                    ?: admin.getString("name")
                                    ?: "Administrador"
                                val conversation = ChatConversation(
                                    id = currentUserId,
                                    studentId = currentUserId,
                                    studentName = authViewModel.currentUserName.ifBlank { "Alumno" },
                                    adminId = adminId,
                                    adminName = adminName,
                                    lastMessage = existing.getString("lastMessage") ?: "Inicia la conversación",
                                    updatedAt = existing.getTimestamp("updatedAt")
                                )
                                if (existing.exists()) {
                                    activeConversation = conversation
                                    isLoading = false
                                } else {
                                    conversationRef.set(
                                        mapOf(
                                            "studentId" to conversation.studentId,
                                            "studentName" to conversation.studentName,
                                            "adminId" to conversation.adminId,
                                            "adminName" to conversation.adminName,
                                            "lastMessage" to "",
                                            "updatedAt" to Timestamp.now()
                                        )
                                    ).addOnSuccessListener {
                                        activeConversation = conversation
                                        isLoading = false
                                    }.addOnFailureListener {
                                        errorMessage = "No se pudo iniciar el chat. Revisa la conexión e inténtalo otra vez."
                                        isLoading = false
                                    }
                                }
                            }
                            .addOnFailureListener {
                                errorMessage = "No se pudo abrir tu conversación."
                                isLoading = false
                            }
                    }
                }
                .addOnFailureListener {
                    errorMessage = "No se pudo localizar al administrador."
                    isLoading = false
                }
        }
        onDispose { registration?.remove() }
    }

    DisposableEffect(activeConversation?.id) {
        val conversation = activeConversation
        val registration = conversation?.let {
            db.collection("conversaciones").document(it.id)
                .collection("mensajes")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        errorMessage = "No se pudieron cargar los mensajes."
                    } else {
                        messages = snapshot?.documents?.map { document ->
                            ChatMessage(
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
        onDispose {
            registration?.remove()
            messages = emptyList()
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) messageListState.animateScrollToItem(messages.lastIndex)
    }

    fun sendMessage() {
        val conversation = activeConversation ?: return
        val body = draft.trim()
        if (body.isEmpty() || isSending || currentUserId.isBlank()) return

        isSending = true
        val conversationRef = db.collection("conversaciones").document(conversation.id)
        val messageRef = conversationRef.collection("mensajes").document()
        val now = Timestamp.now()
        val batch = db.batch()
        batch.set(
            messageRef,
            mapOf(
                "senderId" to currentUserId,
                "senderName" to currentUserName,
                "body" to body,
                "timestamp" to now
            )
        )
        batch.set(
            conversationRef,
            mapOf("lastMessage" to body, "updatedAt" to now),
            SetOptions.merge()
        )
        batch.commit()
            .addOnSuccessListener {
                draft = ""
                isSending = false
            }
            .addOnFailureListener {
                errorMessage = "No se pudo enviar el mensaje. Inténtalo nuevamente."
                isSending = false
            }
    }

    val title = activeConversation?.let {
        if (isAdmin) it.studentName else it.adminName
    } ?: "Mensajes"

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (isAdmin && activeConversation != null) {
                            activeConversation = null
                            errorMessage = null
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        when {
            isLoading -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            errorMessage != null && activeConversation == null -> Box(
                modifier = Modifier.fillMaxSize().padding(24.dp).padding(padding),
                contentAlignment = Alignment.Center
            ) { Text(errorMessage ?: "", color = MaterialTheme.colorScheme.error) }

            isAdmin && activeConversation == null -> {
                if (conversations.isEmpty()) {
                    EmptyChatState(Modifier.fillMaxSize().padding(padding))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(conversations, key = { it.id }) { conversation ->
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    activeConversation = conversation
                                    errorMessage = null
                                },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        modifier = Modifier.size(46.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(conversation.studentName, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            conversation.lastMessage.ifBlank { "Inicia la conversación" },
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            activeConversation != null -> Column(
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    state = messageListState,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { message ->
                        val mine = message.senderId == currentUserId
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                shadowElevation = 1.dp
                            ) {
                                Column(Modifier.widthIn(max = 300.dp).padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    if (!mine) {
                                        Text(message.senderName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.height(3.dp))
                                    }
                                    Text(message.body, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 600) draft = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Escribe un mensaje") },
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendMessage() })
                    )
                    IconButton(
                        onClick = { sendMessage() },
                        enabled = draft.isNotBlank() && !isSending,
                        modifier = Modifier.padding(start = 4.dp)
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Send, contentDescription = "Enviar mensaje", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            else -> EmptyChatState(Modifier.fillMaxSize().padding(padding))
        }
    }
}

@Composable
private fun EmptyChatState(modifier: Modifier = Modifier) {
    Box(modifier = modifier.padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Text("Aún no hay conversaciones", fontWeight = FontWeight.SemiBold)
            Text("Cuando recibas un mensaje, aparecerá aquí.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
*/

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.sebatrejo.resem.ui.viewmodel.AuthViewModel

@Composable
fun ChatScreen(authViewModel: AuthViewModel, onBack: () -> Unit) {
    var solicitudSeleccionada by remember { mutableStateOf<String?>(null) }
    val solicitudId = solicitudSeleccionada
    if (solicitudId == null) {
        ReservationChatsScreen(
            authViewModel = authViewModel,
            onBack = onBack,
            onOpenReservation = { solicitudSeleccionada = it }
        )
    } else {
        SolicitudInboxScreen(
            solicitudId = solicitudId,
            authViewModel = authViewModel,
            onBack = { solicitudSeleccionada = null }
        )
    }
}