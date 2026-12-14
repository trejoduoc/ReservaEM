package com.sebatrejo.resem

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sebatrejo.resem.ui.screens.LoginScreen
import com.sebatrejo.resem.ui.screens.AlumnoNavigationScreen
import com.sebatrejo.resem.ui.screens.ReservaFormScreen
import com.sebatrejo.resem.ui.screens.AdminNavigationScreen
import com.sebatrejo.resem.ui.screens.MisReservasScreen
import com.sebatrejo.resem.ui.screens.ReservationChatsScreen
import com.sebatrejo.resem.ui.screens.ChatbotScreen
import com.sebatrejo.resem.ui.screens.SolicitudInboxScreen
import com.sebatrejo.resem.ui.screens.WeatherScreen
import com.sebatrejo.resem.ui.screens.EncargadoNavigationScreen
import com.sebatrejo.resem.ui.screens.SupervisorNavigationScreen
import com.sebatrejo.resem.ui.screens.ResetPasswordScreen
import com.sebatrejo.resem.ui.navigation.roleDestination
import com.sebatrejo.resem.ui.viewmodel.AuthViewModel
import com.sebatrejo.resem.ui.theme.ResemTheme
import com.sebatrejo.resem.data.network.SessionStore

class MainActivity : ComponentActivity() {
    private val pendingResetToken = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingResetToken.value = intent?.data?.getQueryParameter("token")
        SessionStore.initialize(applicationContext)
        setContent {
            val preferences = remember { getSharedPreferences("resem_preferences", MODE_PRIVATE) }
            var themeMode by remember {
                mutableStateOf(preferences.getString("theme_mode", "SYSTEM") ?: "SYSTEM")
            }
            var studentTab by remember { mutableIntStateOf(0) }
            val useDarkTheme = when (themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemInDarkTheme()
            }

            ResemTheme(darkTheme = useDarkTheme) {
            val navController = rememberNavController()
            val authViewModel: AuthViewModel = viewModel()
            val startDestination = if (pendingResetToken.value != null) {
                "reset_password"
            } else if (authViewModel.isAuthenticated()) {
                roleDestination(authViewModel.userRole.value) ?: run {
                    authViewModel.logout()
                    "login"
                }
            } else {
                "login"
            }

            LaunchedEffect(authViewModel, navController) {
                SessionStore.sessionExpired.collect {
                    authViewModel.logout()
                    navController.navigate("login") {
                        popUpTo(navController.graph.startDestinationId) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = startDestination
            ) {
                composable("login") {
                    LoginScreen(
                        viewModel = authViewModel,
                        themeMode = themeMode,
                        onThemeModeSelected = { selectedMode ->
                            themeMode = selectedMode
                            preferences.edit().putString("theme_mode", selectedMode).apply()
                        },
                        onLoginSuccess = { role ->
                            val destination = roleDestination(role)
                            if (destination == null) {
                                authViewModel.logout()
                            } else {
                                navController.navigate(destination) {
                                    popUpTo("login") { inclusive = true }
                                }
                            }
                        }
                    )
                }

                composable("reset_password") {
                    ResetPasswordScreen(
                        token = pendingResetToken.value.orEmpty(),
                        authViewModel = authViewModel,
                        onComplete = {
                            pendingResetToken.value = null
                            authViewModel.logout()
                            navController.navigate("login") {
                                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable("alumno_home") {
                    AlumnoNavigationScreen(
                        authViewModel = authViewModel,
                        selectedTab = studentTab,
                        onTabSelected = { studentTab = it },
                        onRecintoSelected = { recinto ->
                            navController.navigate("reserva_form/${recinto.id}/${recinto.nombre}")
                        },
                        onOpenReservationInbox = { solicitudId ->
                            navController.navigate("solicitud_mensajes/$solicitudId")
                        },
                        onOpenChatbot = {
                            navController.navigate("asistente")
                        },
                        onOpenWeather = {
                            navController.navigate("clima")
                        },
                        onLogout = {
                            authViewModel.logout()
                            navController.navigate("login") {
                                popUpTo("login") { inclusive = true }
                            }
                        },
                        themeMode = themeMode,
                        onThemeModeSelected = { selectedMode ->
                            themeMode = selectedMode
                            preferences.edit().putString("theme_mode", selectedMode).apply()
                        }
                    )
                }

                composable("mis_reservas") {
                    MisReservasScreen(
                        authViewModel = authViewModel,
                        onBack = { navController.popBackStack() },
                        onOpenInbox = { solicitudId -> navController.navigate("solicitud_mensajes/$solicitudId") }
                    )
                }

                composable("mensajes") {
                    ReservationChatsScreen(
                        authViewModel = authViewModel,
                        onBack = { navController.popBackStack() },
                        onOpenReservation = { solicitudId ->
                            navController.navigate("solicitud_mensajes/$solicitudId")
                        }
                    )
                }

                composable("asistente") {
                    ChatbotScreen(onBack = { navController.popBackStack() })
                }

                composable("clima") {
                    WeatherScreen(onBack = { navController.popBackStack() })
                }

                composable("solicitud_mensajes/{solicitudId}") { backStackEntry ->
                    val solicitudId = backStackEntry.arguments?.getString("solicitudId") ?: ""
                    SolicitudInboxScreen(
                        solicitudId = solicitudId,
                        authViewModel = authViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("reserva_form/{recintoId}/{recintoNombre}") { backStackEntry ->
                    val id = backStackEntry.arguments?.getString("recintoId") ?: ""
                    val nombre = backStackEntry.arguments?.getString("recintoNombre") ?: ""
                    ReservaFormScreen(
                        recintoId = id,
                        recintoNombre = nombre,
                        onReservationComplete = {
                            studentTab = 1
                            navController.popBackStack()
                        }
                    )
                }

                composable("admin_home") {
                    AdminNavigationScreen(
                        authViewModel = authViewModel,
                        onOpenMessages = { navController.navigate("mensajes") },
                        onOpenReservationInbox = { solicitudId ->
                            navController.navigate("solicitud_mensajes/$solicitudId")
                        },
                        onLogout = {
                            authViewModel.logout()
                            navController.navigate("login") {
                                popUpTo("login") { inclusive = true }
                            }
                        },
                        themeMode = themeMode,
                        onThemeModeSelected = { selectedMode ->
                            themeMode = selectedMode
                            preferences.edit().putString("theme_mode", selectedMode).apply()
                        }
                    )
                }

                composable("encargado_home") {
                    EncargadoNavigationScreen(
                        authViewModel = authViewModel,
                        onLogout = {
                            authViewModel.logout()
                            navController.navigate("login") {
                                popUpTo("login") { inclusive = true }
                            }
                        }
                    )
                }

                composable("supervisor_home") {
                    SupervisorNavigationScreen(
                        authViewModel = authViewModel,
                        onLogout = {
                            authViewModel.logout()
                            navController.navigate("login") {
                                popUpTo("login") { inclusive = true }
                            }
                        }
                    )
                }
            }
            LaunchedEffect(pendingResetToken.value) {
                if (pendingResetToken.value != null && navController.currentDestination?.route != "reset_password") {
                    navController.navigate("reset_password") { launchSingleTop = true }
                }
            }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingResetToken.value = intent.data?.getQueryParameter("token")
    }
}

@Composable
fun AdminHomePlaceholder() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = "ADMIN")
    }
}