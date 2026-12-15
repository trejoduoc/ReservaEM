package com.sebatrejo.resem.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sebatrejo.resem.ui.viewmodel.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminNavigationScreen(
    authViewModel: AuthViewModel,
    onOpenMessages: () -> Unit,
    onOpenReservationInbox: (String) -> Unit,
    onLogout: () -> Unit,
    themeMode: String,
    onThemeModeSelected: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    val labels = listOf("Inicio", "Canchas", "Solicitudes", "Encargados", "Perfil")
    val icons = listOf(
        Icons.Default.Home,
        Icons.Default.Place,
        Icons.Default.DateRange,
        Icons.Default.Person,
        Icons.Default.AccountCircle
    )
    val pageTitle = when (selectedTab) {
        1 -> "Condición de canchas"
        2 -> "Solicitudes"
        3 -> "Encargados"
        4 -> "Mi perfil"
        else -> "ADMIN"
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        pageTitle,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Configuración")
                    }
                    IconButton(onClick = onOpenMessages) {
                        Icon(Icons.Default.Email, contentDescription = "Mensajes de alumnos")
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
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                labels.forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icons[index], contentDescription = label) },
                        label = {
                            Text(label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (selectedTab) {
                1 -> AdminCourtConditionScreen()
                2 -> AdminHomeScreen(
                    authViewModel = authViewModel,
                    onOpenMessages = onOpenMessages,
                    onOpenReservationInbox = onOpenReservationInbox,
                    onLogout = onLogout,
                    showTopBar = false
                )
                3 -> AdminCourtAssignmentScreen()
                4 -> ProfileScreen(authViewModel)
                else -> AdminDashboardScreen(
                    name = authViewModel.currentUserName,
                    onOpenCourts = { selectedTab = 1 },
                    onOpenRequests = { selectedTab = 2 },
                    onOpenAssignments = { selectedTab = 3 }
                )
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
                    listOf("LIGHT" to "Claro", "DARK" to "Oscuro", "SYSTEM" to "Según el dispositivo")
                        .forEach { (value, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onThemeModeSelected(value) },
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
private fun AdminDashboardScreen(
    name: String,
    onOpenCourts: () -> Unit,
    onOpenRequests: () -> Unit,
    onOpenAssignments: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "¡Hola, ${name.ifBlank { "administrador" }}!",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "Administra las solicitudes y consulta la condición actual de los recintos.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        AdminDashboardAction(
            title = "Condición de canchas",
            description = "Revisa disponibilidad, mantención y otros estados.",
            icon = { Icon(Icons.Default.Place, contentDescription = null) },
            onClick = onOpenCourts
        )
        AdminDashboardAction(
            title = "Solicitudes",
            description = "Aprueba o rechaza reservas y consulta su historial.",
            icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
            onClick = onOpenRequests
        )
        AdminDashboardAction(
            title = "Encargados",
            description = "Asigna responsables a los recintos deportivos.",
            icon = { Icon(Icons.Default.Person, contentDescription = null) },
            onClick = onOpenAssignments
        )
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun AdminDashboardAction(
    title: String,
    description: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            icon()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}