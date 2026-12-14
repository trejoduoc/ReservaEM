package com.sebatrejo.resem.ui.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sebatrejo.resem.data.User
import com.sebatrejo.resem.data.auth.ActualizarPerfilApiRequest
import com.sebatrejo.resem.data.auth.AuthRepository
import com.sebatrejo.resem.data.auth.LoginApiRequest
import com.sebatrejo.resem.data.auth.RegistroApiRequest
import com.sebatrejo.resem.data.auth.SolicitarRestablecimientoApiRequest
import com.sebatrejo.resem.data.auth.RestablecerPasswordApiRequest
import com.sebatrejo.resem.data.auth.RemoteAuthRepository
import com.sebatrejo.resem.data.network.SessionStore
import com.sebatrejo.resem.data.network.AuthSessionStorage
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

class AuthViewModel(
    private val authRepository: AuthRepository = RemoteAuthRepository(),
    private val sessionStore: AuthSessionStorage = SessionStore
) : ViewModel() {
    var isLoading = mutableStateOf(false)
    var userRole = mutableStateOf<String?>(null)
    var authError = mutableStateOf<String?>(null)
    var currentUser = mutableStateOf<User?>(null)

    val currentUserId: String
        get() = currentUser.value?.uid.orEmpty()

    val currentUserName: String
        get() = currentUser.value?.nombre.orEmpty()

    val currentUserEmail: String
        get() = currentUser.value?.correo.orEmpty()

    init {
        sessionStore.currentUser()?.let(::setAuthenticatedUser)
    }

    fun login(email: String, pass: String, onResult: (Boolean) -> Unit) {
        authenticate(onResult) {
            authRepository.login(LoginApiRequest(email.trim(), pass))
        }
    }

    fun register(name: String, email: String, pass: String, onResult: (Boolean) -> Unit) {
        authenticate(onResult) {
            authRepository.register(RegistroApiRequest(name.trim(), email.trim(), pass))
        }
    }

    fun updateProfile(name: String, onResult: (Boolean) -> Unit) {
        if (isLoading.value) return
        isLoading.value = true
        authError.value = null
        viewModelScope.launch {
            try {
                val response = authRepository.updateProfile(ActualizarPerfilApiRequest(name.trim()))
                val user = response.toUser()
                sessionStore.accessToken?.let { sessionStore.save(it, user) }
                setAuthenticatedUser(user)
                onResult(true)
            } catch (error: Exception) {
                authError.value = when (error) {
                    is HttpException -> when (error.code()) {
                        401 -> "Tu sesión expiró. Inicia sesión nuevamente."
                        400 -> "Revisa el nombre ingresado."
                        else -> "El servidor respondió con error (${error.code()})."
                    }
                    is IOException -> "No se pudo conectar con el servidor local. Comprueba Docker y la dirección de la API."
                    else -> error.localizedMessage ?: "No se pudo actualizar el perfil."
                }
                onResult(false)
            } finally {
                isLoading.value = false
            }
        }
    }

    fun refreshProfile(onResult: (Boolean) -> Unit) {
        if (isLoading.value) return
        isLoading.value = true
        authError.value = null
        viewModelScope.launch {
            try {
                val user = authRepository.profile().toUser()
                sessionStore.accessToken?.let { sessionStore.save(it, user) }
                setAuthenticatedUser(user)
                onResult(true)
            } catch (error: Exception) {
                authError.value = when (error) {
                    is HttpException -> when (error.code()) {
                        401 -> "Tu sesión expiró. Inicia sesión nuevamente."
                        else -> "El servidor respondió con error (${error.code()})."
                    }
                    is IOException -> "No se pudo conectar con el servidor local. Comprueba Docker y la dirección de la API."
                    else -> error.localizedMessage ?: "No se pudo cargar el perfil."
                }
                onResult(false)
            } finally {
                isLoading.value = false
            }
        }
    }

    fun requestPasswordReset(email: String, onResult: (String?) -> Unit) {
        if (isLoading.value) return
        isLoading.value = true
        authError.value = null
        viewModelScope.launch {
            try {
                val response = authRepository.requestPasswordReset(
                    SolicitarRestablecimientoApiRequest(email.trim())
                )
                onResult(response.message)
            } catch (error: Exception) {
                authError.value = when (error) {
                    is HttpException -> "No se pudo solicitar la recuperación (${error.code()})."
                    is IOException -> "No se pudo conectar con el servidor local."
                    else -> error.localizedMessage ?: "No se pudo solicitar la recuperación."
                }
                onResult(null)
            } finally {
                isLoading.value = false
            }
        }
    }

    fun resetPassword(token: String, password: String, onResult: (Boolean) -> Unit) {
        if (isLoading.value) return
        isLoading.value = true
        authError.value = null
        viewModelScope.launch {
            try {
                authRepository.resetPassword(RestablecerPasswordApiRequest(token, password))
                onResult(true)
            } catch (error: Exception) {
                authError.value = when (error) {
                    is HttpException -> when (error.code()) {
                        400 -> "El enlace no es válido o expiró. Solicita uno nuevo."
                        else -> "No se pudo cambiar la contraseña (${error.code()})."
                    }
                    is IOException -> "No se pudo conectar con el servidor local."
                    else -> error.localizedMessage ?: "No se pudo cambiar la contraseña."
                }
                onResult(false)
            } finally {
                isLoading.value = false
            }
        }
    }

    private fun authenticate(onResult: (Boolean) -> Unit, request: suspend () -> com.sebatrejo.resem.data.auth.AuthApiResponse) {
        if (isLoading.value) return
        isLoading.value = true
        authError.value = null
        viewModelScope.launch {
            try {
                val response = request()
                val user = response.toUser()
                sessionStore.save(response.token, user)
                setAuthenticatedUser(user)
                onResult(true)
            } catch (error: Exception) {
                authError.value = when (error) {
                    is HttpException -> when (error.code()) {
                        401 -> "Usuario/correo o contraseña incorrectos."
                        409 -> "Ya existe una cuenta con ese correo."
                        400 -> "Revisa los datos ingresados."
                        else -> "El servidor respondió con error (${error.code()})."
                    }
                    is IOException -> "No se pudo conectar con el servidor local. Comprueba Docker y la dirección de la API."
                    else -> error.localizedMessage ?: "No se pudo iniciar la sesión."
                }
                onResult(false)
            } finally {
                isLoading.value = false
            }
        }
    }

    private fun setAuthenticatedUser(user: User) {
        currentUser.value = user
        userRole.value = user.rol
    }

    fun logout() {
        sessionStore.clear()
        userRole.value = null
        currentUser.value = null
    }

    fun isAuthenticated(): Boolean = !sessionStore.accessToken.isNullOrBlank()
}