package com.sebatrejo.resem.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sebatrejo.resem.data.Recinto
import com.sebatrejo.resem.ui.viewmodel.AuthViewModel

@Composable
fun AlumnoNavigationScreen(
    authViewModel: AuthViewModel,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onRecintoSelected: (Recinto) -> Unit,
    onOpenReservationInbox: (String) -> Unit,
    onOpenChatbot: () -> Unit,
    onOpenWeather: () -> Unit,
    onLogout: () -> Unit,
    themeMode: String,
    onThemeModeSelected: (String) -> Unit
) {
    val labels = listOf("Inicio", "Reservas", "Mensajes", "Perfil")
    val icons = listOf(
        Icons.Default.Home,
        Icons.Default.DateRange,
        Icons.Default.Email,
        Icons.Default.AccountCircle
    )

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                labels.forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { onTabSelected(index) },
                        icon = { Icon(icons[index], contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (selectedTab) {
                0 -> AlumnoHomeScreen(
                    authViewModel = authViewModel,
                    onRecintoSelected = onRecintoSelected,
                    onViewMyReservations = { onTabSelected(1) },
                    onOpenMessages = { onTabSelected(2) },
                    onOpenChatbot = onOpenChatbot,
                    onOpenWeather = onOpenWeather,
                    onLogout = onLogout,
                    themeMode = themeMode,
                    onThemeModeSelected = onThemeModeSelected
                )

                1 -> MisReservasScreen(
                    authViewModel = authViewModel,
                    onBack = { onTabSelected(0) },
                    onOpenInbox = onOpenReservationInbox
                )

                3 -> ProfileScreen(authViewModel)

                else -> ReservationChatsScreen(
                    authViewModel = authViewModel,
                    onBack = { onTabSelected(0) },
                    onOpenReservation = onOpenReservationInbox
                )
            }
        }
    }
}