package com.sebatrejo.resem.ui.screens

import androidx.compose.foundation.layout.*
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
import com.google.firebase.firestore.FirebaseFirestore
import com.sebatrejo.resem.data.ESTADO_DISPONIBLE
import com.sebatrejo.resem.data.ESTADO_MANTENCION
import com.sebatrejo.resem.data.ESTADO_NO_DISPONIBLE
import com.sebatrejo.resem.data.Recinto

@Composable
fun AdminCourtConditionScreen(modifier: Modifier = Modifier) {
    val db = remember { FirebaseFirestore.getInstance() }
    var recintos by remember { mutableStateOf<List<Recinto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(db) {
        val registration = db.collection("recintos").addSnapshotListener { snapshot, error ->
            if (error != null) {
                loadError = error.localizedMessage ?: "No se pudo cargar la condición de las canchas."
                isLoading = false
            } else {
                recintos = snapshot?.documents?.map { document ->
                    Recinto(
                        id = document.id,
                        nombre = document.getString("nombre") ?: "Cancha sin nombre",
                        descripcion = document.getString("descripcion") ?: "",
                        estado = document.getString("estado") ?: ESTADO_DISPONIBLE,
                        cuposTotales = document.getLong("cuposTotales")?.toInt() ?: 8
                    )
                }?.sortedBy { it.nombre }.orEmpty()
                loadError = null
                isLoading = false
            }
        }
        onDispose { registration.remove() }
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
                "No hay canchas registradas en Firestore.",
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
                CourtConditionCard(recinto)
            }
        }
    }
}

@Composable
private fun CourtConditionCard(recinto: Recinto) {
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
        }
    }
}