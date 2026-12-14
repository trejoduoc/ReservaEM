package com.sebatrejo.resem.ui.viewmodel

import com.sebatrejo.resem.data.auth.ActualizarPerfilApiRequest
import com.sebatrejo.resem.data.auth.AuthApiResponse
import com.sebatrejo.resem.data.auth.AuthRepository
import com.sebatrejo.resem.data.auth.LoginApiRequest
import com.sebatrejo.resem.data.auth.MensajeApiResponse
import com.sebatrejo.resem.data.auth.RegistroApiRequest
import com.sebatrejo.resem.data.auth.RestablecerPasswordApiRequest
import com.sebatrejo.resem.data.auth.SolicitarRestablecimientoApiRequest
import com.sebatrejo.resem.data.auth.UsuarioApiDto
import com.sebatrejo.resem.data.User
import com.sebatrejo.resem.data.network.AuthSessionStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.io.IOException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun loginStoresAuthenticatedUserAndRole() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository()
        val session = FakeAuthSessionStorage()
        val viewModel = AuthViewModel(repository, session)
        var result: Boolean? = null

        viewModel.login(" alumno@example.com ", "secret") { result = it }
        advanceUntilIdle()

        assertEquals(true, result)
        assertEquals("user-1", viewModel.currentUserId)
        assertEquals("ALUMNO", viewModel.userRole.value)
        assertFalse(viewModel.isLoading.value)
        assertEquals("alumno@example.com", repository.loginRequest?.correo)
        assertEquals("test-token", session.accessToken)
        assertEquals("user-1", session.savedUser?.uid)
    }

    @Test
    fun profileAccessorsReturnEmptyValuesBeforeLogin() {
        val viewModel = createViewModel(FakeAuthRepository())

        assertEquals("", viewModel.currentUserId)
        assertEquals("", viewModel.currentUserName)
        assertEquals("", viewModel.currentUserEmail)
        assertNull(viewModel.userRole.value)
    }

    @Test
    fun loginNetworkFailureReturnsUserFacingErrorAndClearsLoading() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository().apply { loginFailure = IOException("offline") }
        val viewModel = AuthViewModel(repository)
        var result: Boolean? = null

        viewModel.login("alumno@example.com", "secret") { result = it }
        advanceUntilIdle()

        assertEquals(false, result)
        assertTrue(viewModel.authError.value.orEmpty().contains("conectar"))
        assertFalse(viewModel.isLoading.value)
    }

    @Test
    fun authenticationMapsCredentialAndValidationHttpErrors() = runTest(mainDispatcherRule.dispatcher) {
        val cases = listOf(
            401 to "incorrectos",
            409 to "existe",
            400 to "datos",
            500 to "servidor respondió"
        )

        cases.forEach { (code, expectedMessage) ->
            val repository = FakeAuthRepository().apply { loginFailure = httpException(code) }
            val viewModel = createViewModel(repository)
            viewModel.login("alumno@example.com", "secret") {}
            advanceUntilIdle()

            assertTrue("HTTP $code", viewModel.authError.value.orEmpty().contains(expectedMessage))
        }
    }

    @Test
    fun authenticationReportsUnexpectedRepositoryFailure() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository().apply { loginFailure = IllegalStateException("auth unavailable") }
        val viewModel = createViewModel(repository)

        viewModel.login("alumno@example.com", "secret") {}
        advanceUntilIdle()

        assertTrue(viewModel.authError.value.orEmpty().contains("auth unavailable"))
    }

    @Test
    fun aSecondAuthenticationAttemptIsIgnoredWhileTheFirstIsLoading() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository()
        val viewModel = createViewModel(repository)
        var secondResult: Boolean? = null

        viewModel.login("alumno@example.com", "secret") {}
        viewModel.register("Alumno", "other@example.com", "StudentPass123!") { secondResult = it }
        advanceUntilIdle()

        assertNull(repository.registerRequest)
        assertNull(secondResult)
    }

    @Test
    fun profileAndPasswordRequestsAreIgnoredWhileAnotherOperationIsLoading() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository()
        val viewModel = createViewModel(repository)
        viewModel.isLoading.value = true
        var profileResult: Boolean? = null
        var refreshResult: Boolean? = null
        var resetRequestResult: String? = null
        var resetPasswordResult: Boolean? = null

        viewModel.updateProfile("Name") { profileResult = it }
        viewModel.refreshProfile { refreshResult = it }
        viewModel.requestPasswordReset("user@example.com") { resetRequestResult = it }
        viewModel.resetPassword("token", "NewPassword123!") { resetPasswordResult = it }
        advanceUntilIdle()

        assertNull(repository.profileRequest)
        assertEquals(0, repository.profileCalls)
        assertNull(repository.resetRequest)
        assertNull(repository.resetPasswordRequest)
        assertNull(profileResult)
        assertNull(refreshResult)
        assertNull(resetRequestResult)
        assertNull(resetPasswordResult)
    }

    @Test
    fun registerCreatesAnAlumnoAccountAndTrimsTheProfileData() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository()
        val viewModel = AuthViewModel(repository)
        var result: Boolean? = null

        viewModel.register(" Alumna ", " alumna@example.com ", "StudentPass123!") { result = it }
        advanceUntilIdle()

        assertEquals(true, result)
        assertEquals("ALUMNO", viewModel.userRole.value)
        assertEquals("Alumna", viewModel.currentUserName)
        assertEquals("alumna@example.com", repository.registerRequest?.correo)
    }

    @Test
    fun profileUpdateChangesNameWithoutChangingRole() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository()
        val viewModel = AuthViewModel(repository)
        var loginResult = false
        viewModel.login("alumno@example.com", "secret") { loginResult = it }
        advanceUntilIdle()
        assertTrue(loginResult)

        repository.profileResponse = UsuarioApiDto("user-1", "Nombre actualizado", "alumno@example.com", "ALUMNO")
        var updateResult: Boolean? = null
        viewModel.updateProfile(" Nombre actualizado ") { updateResult = it }
        advanceUntilIdle()

        assertEquals(true, updateResult)
        assertEquals("Nombre actualizado", viewModel.currentUserName)
        assertEquals("ALUMNO", viewModel.userRole.value)
        assertEquals("Nombre actualizado", repository.profileRequest?.nombre)
    }

    @Test
    fun profileUpdateNetworkFailureDoesNotReplaceTheExistingUser() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository()
        val viewModel = AuthViewModel(repository)
        viewModel.login("alumno@example.com", "secret") {}
        advanceUntilIdle()
        val oldName = viewModel.currentUserName
        repository.profileFailure = IOException("offline")
        var result: Boolean? = null

        viewModel.updateProfile("Otro nombre") { result = it }
        advanceUntilIdle()

        assertEquals(false, result)
        assertEquals(oldName, viewModel.currentUserName)
        assertTrue(viewModel.authError.value.orEmpty().contains("conectar"))
    }

    @Test
    fun profileUpdateMapsExpiredAndInvalidRequests() = runTest(mainDispatcherRule.dispatcher) {
        listOf(
            httpException(401) to "sesión expiró",
            httpException(400) to "Revisa el nombre",
            httpException(500) to "servidor respondió",
            IllegalStateException("profile failed") to "profile failed"
        ).forEach { (failure, expectedMessage) ->
            val repository = FakeAuthRepository().apply { profileFailure = failure }
            val viewModel = createViewModel(repository)

            viewModel.updateProfile("Nuevo nombre") {}
            advanceUntilIdle()

            assertTrue(expectedMessage, viewModel.authError.value.orEmpty().contains(expectedMessage))
        }
    }

    @Test
    fun refreshProfileReplacesCachedDataWithServerProfile() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository()
        val viewModel = AuthViewModel(repository)
        viewModel.login("alumno@example.com", "secret") {}
        advanceUntilIdle()
        repository.profileResponse = UsuarioApiDto("user-1", "Nombre del servidor", "alumno@example.com", "ALUMNO")
        var result: Boolean? = null

        viewModel.refreshProfile { result = it }
        advanceUntilIdle()

        assertEquals(true, result)
        assertEquals("Nombre del servidor", viewModel.currentUserName)
    }

    @Test
    fun refreshProfileReportsExpiredSessionAndServerFailure() = runTest(mainDispatcherRule.dispatcher) {
        listOf(
            httpException(401) to "sesión expiró",
            httpException(500) to "servidor respondió",
            IOException("offline") to "conectar",
            IllegalStateException("profile unavailable") to "profile unavailable"
        ).forEach { (failure, expectedMessage) ->
            val repository = FakeAuthRepository().apply { profileFailure = failure }
            val viewModel = createViewModel(repository)
            var result: Boolean? = null

            viewModel.refreshProfile { result = it }
            advanceUntilIdle()

            assertEquals(false, result)
            assertTrue(viewModel.authError.value.orEmpty().contains(expectedMessage))
        }
    }

    @Test
    fun passwordResetRequestReturnsGenericServerMessage() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository()
        val viewModel = AuthViewModel(repository)
        var message: String? = null

        viewModel.requestPasswordReset(" user@example.com ") { message = it }
        advanceUntilIdle()

        assertEquals("Si la cuenta existe, recibirás un enlace.", message)
        assertEquals("user@example.com", repository.resetRequest?.correo)
        assertNull(viewModel.authError.value)
    }

    @Test
    fun passwordResetRequestNetworkFailureReturnsNoConfirmation() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository().apply { resetRequestFailure = IOException("offline") }
        val viewModel = AuthViewModel(repository)
        var message: String? = "not-set"

        viewModel.requestPasswordReset("user@example.com") { message = it }
        advanceUntilIdle()

        assertNull(message)
        assertTrue(viewModel.authError.value.orEmpty().contains("conectar"))
    }

    @Test
    fun passwordResetRequestReportsHttpFailure() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository().apply { resetRequestFailure = httpException(503) }
        val viewModel = createViewModel(repository)
        var message: String? = "not-set"

        viewModel.requestPasswordReset("user@example.com") { message = it }
        advanceUntilIdle()

        assertNull(message)
        assertTrue(viewModel.authError.value.orEmpty().contains("503"))
    }

    @Test
    fun passwordResetRequestReportsUnexpectedFailure() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository().apply { resetRequestFailure = IllegalStateException("mail unavailable") }
        val viewModel = createViewModel(repository)
        var message: String? = "not-set"

        viewModel.requestPasswordReset("user@example.com") { message = it }
        advanceUntilIdle()

        assertNull(message)
        assertTrue(viewModel.authError.value.orEmpty().contains("mail unavailable"))
    }

    @Test
    fun successfulPasswordResetUsesTheProvidedTokenAndPassword() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository()
        val viewModel = AuthViewModel(repository)
        var result: Boolean? = null

        viewModel.resetPassword("one-time-token", "NewPassword123!") { result = it }
        advanceUntilIdle()

        assertEquals(true, result)
        assertEquals("one-time-token", repository.resetPasswordRequest?.token)
        assertFalse(viewModel.isLoading.value)
    }

    @Test
    fun passwordResetNetworkFailureIsReported() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository().apply { resetFailure = IOException("offline") }
        val viewModel = AuthViewModel(repository)
        var result: Boolean? = null

        viewModel.resetPassword("token", "NewPassword123!") { result = it }
        advanceUntilIdle()

        assertEquals(false, result)
        assertTrue(viewModel.authError.value.orEmpty().contains("conectar"))
    }

    @Test
    fun invalidPasswordResetTokenGetsSpecificMessage() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository().apply { resetFailure = httpException(400) }
        val viewModel = AuthViewModel(repository)
        var result: Boolean? = null

        viewModel.resetPassword("expired-token", "NewPassword123!") { result = it }
        advanceUntilIdle()

        assertEquals(false, result)
        assertTrue(viewModel.authError.value.orEmpty().contains("expiró"))
    }

    @Test
    fun passwordResetReportsOtherHttpAndUnexpectedErrors() = runTest(mainDispatcherRule.dispatcher) {
        val failures = listOf(
            httpException(500) to "500",
            IllegalStateException("unexpected") to "unexpected"
        )

        failures.forEach { (failure, expectedMessage) ->
            val repository = FakeAuthRepository().apply { resetFailure = failure }
            val viewModel = createViewModel(repository)
            viewModel.resetPassword("token", "NewPassword123!") {}
            advanceUntilIdle()

            assertTrue(viewModel.authError.value.orEmpty().contains(expectedMessage))
        }
    }

    @Test
    fun logoutClearsTheAuthenticatedUserAndRole() = runTest(mainDispatcherRule.dispatcher) {
        val session = FakeAuthSessionStorage()
        val viewModel = AuthViewModel(FakeAuthRepository(), session)
        viewModel.login("alumno@example.com", "secret") {}
        advanceUntilIdle()

        viewModel.logout()

        assertNull(viewModel.currentUser.value)
        assertNull(viewModel.userRole.value)
        assertFalse(viewModel.isAuthenticated())
        assertNull(session.accessToken)
    }

    @Test
    fun restoresTheSavedProfileAndChecksEmptyOrPresentSessionTokens() {
        val user = User("saved-user", "Saved Name", "saved@example.com", "SUPERVISOR")
        val session = FakeAuthSessionStorage(token = "saved-token", savedUser = user)
        val viewModel = AuthViewModel(FakeAuthRepository(), session)

        assertEquals("saved-user", viewModel.currentUserId)
        assertEquals("Saved Name", viewModel.currentUserName)
        assertEquals("saved@example.com", viewModel.currentUserEmail)
        assertEquals("SUPERVISOR", viewModel.userRole.value)
        assertTrue(viewModel.isAuthenticated())

        session.token = " "
        assertFalse(viewModel.isAuthenticated())
        session.token = null
        assertFalse(viewModel.isAuthenticated())
    }

    private fun httpException(code: Int) = HttpException(
        Response.error<Any>(code, "failure".toResponseBody("text/plain".toMediaType()))
    )

    private fun createViewModel(repository: AuthRepository) =
        AuthViewModel(repository, FakeAuthSessionStorage())

    private class FakeAuthRepository : AuthRepository {
        var loginRequest: LoginApiRequest? = null
        var registerRequest: RegistroApiRequest? = null
        var profileRequest: ActualizarPerfilApiRequest? = null
        var resetRequest: SolicitarRestablecimientoApiRequest? = null
        var resetPasswordRequest: RestablecerPasswordApiRequest? = null
        var profileResponse = UsuarioApiDto("user-1", "Alumno", "alumno@example.com", "ALUMNO")
        var profileCalls = 0
        var loginFailure: Exception? = null
        var profileFailure: Exception? = null
        var resetRequestFailure: Exception? = null
        var resetFailure: Exception? = null

        override suspend fun login(request: LoginApiRequest): AuthApiResponse {
            loginRequest = request
            loginFailure?.let { throw it }
            return AuthApiResponse("test-token", UsuarioApiDto("user-1", "Alumno", request.correo, "ALUMNO"))
        }

        override suspend fun register(request: RegistroApiRequest): AuthApiResponse {
            registerRequest = request
            return AuthApiResponse(
                "test-token",
                UsuarioApiDto("user-1", request.nombre.trim(), request.correo.trim(), "ALUMNO")
            )
        }

        override suspend fun profile(): UsuarioApiDto {
            profileCalls++
            profileFailure?.let { throw it }
            return profileResponse
        }

        override suspend fun updateProfile(request: ActualizarPerfilApiRequest): UsuarioApiDto {
            profileRequest = request
            profileFailure?.let { throw it }
            return profileResponse
        }

        override suspend fun requestPasswordReset(request: SolicitarRestablecimientoApiRequest): MensajeApiResponse {
            resetRequest = request
            resetRequestFailure?.let { throw it }
            return MensajeApiResponse("Si la cuenta existe, recibirás un enlace.")
        }

        override suspend fun resetPassword(request: RestablecerPasswordApiRequest) {
            resetPasswordRequest = request
            resetFailure?.let { throw it }
        }
    }

    private class FakeAuthSessionStorage(
        var token: String? = null,
        var savedUser: User? = null
    ) : AuthSessionStorage {
        override val accessToken: String?
            get() = token

        override fun save(token: String, user: User) {
            this.token = token
            savedUser = user
        }

        override fun currentUser(): User? = savedUser

        override fun clear() {
            token = null
            savedUser = null
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}