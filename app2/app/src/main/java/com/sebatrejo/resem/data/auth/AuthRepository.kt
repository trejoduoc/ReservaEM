package com.sebatrejo.resem.data.auth

interface AuthRepository {
    suspend fun login(request: LoginApiRequest): AuthApiResponse
    suspend fun register(request: RegistroApiRequest): AuthApiResponse
    suspend fun profile(): UsuarioApiDto
    suspend fun updateProfile(request: ActualizarPerfilApiRequest): UsuarioApiDto
    suspend fun requestPasswordReset(request: SolicitarRestablecimientoApiRequest): MensajeApiResponse
    suspend fun resetPassword(request: RestablecerPasswordApiRequest)
}

class RemoteAuthRepository(
    private val apiProvider: () -> AuthApi? = { AuthApiFactory.createOrNull() }
) : AuthRepository {
    private fun api(): AuthApi = apiProvider()
        ?: error("No se pudo configurar la conexión con el servidor.")

    override suspend fun login(request: LoginApiRequest): AuthApiResponse = api().login(request)

    override suspend fun register(request: RegistroApiRequest): AuthApiResponse = api().register(request)

    override suspend fun profile(): UsuarioApiDto = api().profile()

    override suspend fun updateProfile(request: ActualizarPerfilApiRequest): UsuarioApiDto = api().updateProfile(request)

    override suspend fun requestPasswordReset(request: SolicitarRestablecimientoApiRequest): MensajeApiResponse =
        api().requestPasswordReset(request)

    override suspend fun resetPassword(request: RestablecerPasswordApiRequest) {
        api().resetPassword(request)
    }
}