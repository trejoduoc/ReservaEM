package com.sebatrejo.resem.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sebatrejo.resem.data.network.SessionStore
import com.sebatrejo.resem.ui.theme.ResemTheme
import com.sebatrejo.resem.ui.viewmodel.AuthViewModel
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LoginScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun clearSession() {
        SessionStore.initialize(InstrumentationRegistry.getInstrumentation().targetContext)
        SessionStore.clear()
    }

    @Test
    fun emptyLoginShowsValidationError() {
        showLoginScreen()

        composeRule.onNodeWithText("Iniciar sesión").performClick()

        composeRule.onNodeWithText("Ingresa tu usuario o correo.").assertIsDisplayed()
    }

    @Test
    fun themeSettingsExposeLightDarkAndSystemChoices() {
        var selectedTheme: String? = null
        showLoginScreen(onThemeModeSelected = { selectedTheme = it })

        composeRule.onNodeWithContentDescription("Configuración").performClick()
        composeRule.onNodeWithText("Claro").assertIsDisplayed()
        composeRule.onNodeWithText("Oscuro").performClick()

        assertEquals("DARK", selectedTheme)
        composeRule.onNodeWithText("Según el dispositivo").assertIsDisplayed()
    }

    @Test
    fun registrationValidatesNameEmailAndPasswordBeforeCallingBackend() {
        showLoginScreen()

        composeRule.onNodeWithText("¿No tienes cuenta? Regístrate").performClick()
        composeRule.onNodeWithText("Crear cuenta").performClick()
        composeRule.onNodeWithText("Ingresa tu nombre.").assertIsDisplayed()

        composeRule.onNodeWithText("Nombre completo").performTextInput("Alumno de prueba")
        composeRule.onNodeWithText("Correo Institucional").performTextInput("correo-invalido")
        composeRule.onNodeWithText("Contraseña").performTextInput("1234")
        composeRule.onNodeWithText("Crear cuenta").performClick()
        composeRule.onNodeWithText("El correo debe tener un formato válido (ej: usuario@duocuc.cl).")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Correo Institucional").performTextReplacement("alumno@example.com")
        composeRule.onNodeWithText("Crear cuenta").performClick()
        composeRule.onNodeWithText("La contraseña debe tener al menos 8 caracteres.").assertIsDisplayed()
    }

    private fun showLoginScreen(onThemeModeSelected: (String) -> Unit = {}) {
        val viewModel = AuthViewModel()
        composeRule.setContent {
            ResemTheme {
                LoginScreen(
                    viewModel = viewModel,
                    onLoginSuccess = {},
                    themeMode = "SYSTEM",
                    onThemeModeSelected = onThemeModeSelected
                )
            }
        }
    }
}