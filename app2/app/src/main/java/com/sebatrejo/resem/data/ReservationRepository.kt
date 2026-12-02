package com.sebatrejo.resem.data

object ReservationRepository {
    private val api = ReservationApiFactory.create()

    suspend fun getRecintos(): List<Recinto> = api.getRecintos().map(RecintoApiDto::toModel)

    suspend fun getRecinto(id: String): Recinto = api.getRecinto(id).toModel()

    suspend fun getDisponibilidad(id: String, desde: String, hasta: String): RecintoDisponibilidadApiDto =
        api.getDisponibilidad(id, desde, hasta)

    suspend fun getReservas(): List<ReservaApiDto> = api.getReservas()

    suspend fun crearReserva(recintoId: String, fecha: String, hora: String): ReservaApiDto =
        api.crearReserva(ReservaRequestApiDto(recintoId, fecha, hora))

    suspend fun cambiarEstado(id: String, estado: String): ReservaApiDto =
        api.cambiarEstado(id, ReservaEstadoApiDto(estado))

    suspend fun eliminarReserva(id: String) = api.eliminarReserva(id)
}