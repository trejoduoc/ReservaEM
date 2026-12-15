package com.sebatrejo.resem.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sebatrejo.resem.data.Recinto
import com.sebatrejo.resem.data.reservations.AsignarEncargadoApiRequest
import com.sebatrejo.resem.data.reservations.EncargadoApiDto
import com.sebatrejo.resem.data.reservations.ReservationsApiFactory
import kotlinx.coroutines.launch

@Composable
fun AdminCourtAssignmentScreen(modifier: Modifier = Modifier) {
    var recintos by remember { mutableStateOf<List<Recinto>>(emptyList()) }
    var encargados by remember { mutableStateOf<List<EncargadoApiDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshVersion by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(refreshVersion) {
        loading = true
        try {
            val api = ReservationsApiFactory.createOrNull()
                ?: error("No se pudo configurar la conexión con el servidor.")
            recintos = api.recintos().map { it.toRecinto() }
            encargados = api.encargados()
            error = null
        } catch (exception: Exception) {
            error = exception.localizedMessage ?: "No se pudieron cargar las asignaciones."
        } finally {
            loading = false
        }
    }

    when {
        loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        error != null -> Text(
            error.orEmpty(),
            modifier = modifier.fillMaxWidth().padding(24.dp),
            color = MaterialTheme.colorScheme.error
        )
        encargados.isEmpty() -> Text(
            "No hay cuentas con rol ENCARGADO_RECINTO.",
            modifier = modifier.fillMaxWidth().padding(24.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Asigna cada recinto al encargado responsable.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            items(recintos, key = { it.id }) { recinto ->
                var menuExpanded by remember(recinto.encargadoId) { mutableStateOf(false) }
                val encargadoActual = encargados.firstOrNull { it.id == recinto.encargadoId }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(
                            recinto.nombre,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            encargadoActual?.nombre ?: "Sin encargado asignado",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box {
                            TextButton(onClick = { menuExpanded = true }) {
                                Text("Asignar encargado")
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                encargados.forEach { encargado ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(encargado.nombre, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            scope.launch {
                                                try {
                                                    val api = ReservationsApiFactory.createOrNull()
                                                        ?: error("No se pudo configurar la conexión con el servidor.")
                                                    api.asignarEncargado(
                                                        recinto.id,
                                                        AsignarEncargadoApiRequest(encargado.id)
                                                    )
                                                    refreshVersion++
                                                } catch (exception: Exception) {
                                                    error = exception.localizedMessage
                                                        ?: "No se pudo guardar la asignación."
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}