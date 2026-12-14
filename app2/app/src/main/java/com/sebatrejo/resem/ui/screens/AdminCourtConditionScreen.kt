package com.sebatrejo.resem.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.TextButton
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sebatrejo.resem.data.ESTADO_DISPONIBLE
import com.sebatrejo.resem.data.ESTADO_MANTENCION
import com.sebatrejo.resem.data.ESTADO_NO_DISPONIBLE
import com.sebatrejo.resem.data.Recinto
import com.sebatrejo.resem.data.reservations.ReservationsApiFactory
import com.sebatrejo.resem.data.reservations.ActualizarEstadoRecintoApiRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AdminCourtConditionScreen(modifier: Modifier = Modifier) {
    var recintos by remember { mutableStateOf<List<Recinto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var refreshVersion by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(refreshVersion) {
        while (true) {
            try {
                val api = ReservationsApiFactory.createOrNull()
                    ?: error("No se pudo configurar la conexión con el servidor.")
                recintos = api.recintos().map { it.toRecinto() }
                loadError = null
            } catch (error: Exception) {
                loadError = error.localizedMessage ?: "No se pudo cargar la condición de las canchas."
            } finally {
                isLoading = false
            }
            delay(30_000)
        }
    }

    fun actualizarEstado(recintoId: String, estado: String) {
        scope.launch {
            try {
                val api = ReservationsApiFactory.createOrNull()
                    ?: error("No se pudo configurar la conexión con el servidor.")
                api.actualizarEstadoRecinto(recintoId, ActualizarEstadoRecintoApiRequest(estado))
                refreshVersion++
            } catch (error: Exception) {
                loadError = error.localizedMessage ?: "No se pudo actualizar el estado del recinto."
            }
        }
    }

    when {
        isLoading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        loadError != null -> Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(loadError.orEmpty(), color = MaterialTheme.colorScheme.error)
        }
        recintos.isEmpty() -> Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                "No hay recintos registrados en el servidor.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Estado actual de los recintos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            items(recintos, key = { it.id }) { recinto ->
                CourtConditionCard(recinto, onStateChange = { estado -> actualizarEstado(recinto.id, estado) })
            }
        }
    }
}

@Composable
private fun CourtConditionCard(recinto: Recinto, onStateChange: (String) -> Unit) {
    var menuExpanded by remember(recinto.estado) { mutableStateOf(false) }
    val statusText = when (recinto.estado) {
        ESTADO_DISPONIBLE -> "Disponible"
        ESTADO_MANTENCION -> "En mantención"
        ESTADO_NO_DISPONIBLE -> "No disponible"
        else -> recinto.estado
    }
    val statusColor = when (recinto.estado) {
        ESTADO_DISPONIBLE -> MaterialTheme.colorScheme.primary
        ESTADO_MANTENCION -> Color(0xFFE6A700)
        else -> MaterialTheme.colorScheme.error
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(recinto.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (recinto.descripcion.isNotBlank()) {
                    Text(recinto.descripcion, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (recinto.estado == ESTADO_DISPONIBLE) {
                    Text(
                        "${recinto.cuposTotales} cupos por bloque",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.size(2.dp))
            Surface(
                shape = MaterialTheme.shapes.small,
                color = statusColor.copy(alpha = 0.12f)
            ) {
                Text(
                    statusText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = statusColor
                )
            }
            Box {
                TextButton(onClick = { menuExpanded = true }) { Text("Cambiar") }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    listOf(
                        ESTADO_DISPONIBLE to "Disponible",
                        ESTADO_MANTENCION to "En mantención",
                        ESTADO_NO_DISPONIBLE to "No disponible"
                    ).forEach { (estado, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                menuExpanded = false
                                onStateChange(estado)
                            }
                        )
                    }
                }
            }
        }
    }
}