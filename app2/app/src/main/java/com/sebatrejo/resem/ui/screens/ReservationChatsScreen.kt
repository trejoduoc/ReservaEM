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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sebatrejo.resem.data.reservations.ReservationsApiFactory
import com.sebatrejo.resem.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.delay

private data class ReservaChat(
    val id: String,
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
    val isAdmin = authViewModel.userRole.value == "ADMIN"
    var reservas by remember { mutableStateOf<List<ReservaChat>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshVersion by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshVersion) {
        while (true) {
            try {
                val api = ReservationsApiFactory.createOrNull()
                    ?: error("No se pudo configurar la conexión con el servidor.")
                reservas = api.conversaciones().map { chat ->
                    ReservaChat(
                        id = chat.id,
                        persona = chat.usuarioNombre,
                        recinto = chat.recintoNombre,
                        fecha = chat.fecha,
                        hora = chat.hora,
                        estado = chat.estado,
                        ultimoMensaje = chat.ultimoMensaje
                    )
                }
                errorMessage = null
            } catch (error: Exception) {
                errorMessage = error.localizedMessage ?: "No se pudieron cargar las conversaciones."
            } finally {
                isLoading = false
            }
            delay(30_000)
        }
    }

    val chats = reservas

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
                        if (isAdmin) "No hay reservas pendientes o aprobadas cuyo bloque aún no haya terminado."
                        else "No tienes chats disponibles. Aparecerán aquí cuando tengas una solicitud pendiente o aprobada cuyo bloque aún no haya terminado.",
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