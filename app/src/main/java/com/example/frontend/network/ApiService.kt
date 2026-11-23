package com.example.frontend.network

import com.example.frontend.model.Guia
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/*
 * Todos los endpoints del backend que usa la app.
 * Retrofit genera el código que hace cada llamada HTTP a partir de estas anotaciones.
 * Son funciones "suspend": se llaman desde una corrutina y no bloquean la pantalla.
 * Los que no devuelven datos usan Response<Unit> para poder revisar si la llamada resultó.
 */
interface ApiService {

    // ---------- Autenticación (públicos) ----------
    @POST("api/auth/login")
    suspend fun login(@Body datos: LoginRequest): AuthResponse

    @POST("api/auth/register")
    suspend fun registrar(@Body datos: RegistroRequest): AuthResponse

    // ---------- Perfil (requiere token) ----------
    @GET("api/perfil")
    suspend fun perfil(): AuthResponse

    @PUT("api/perfil")
    suspend fun actualizarPerfil(@Body datos: PerfilRequest): AuthResponse

    // ---------- Datos públicos ----------
    @GET("api/catalogo")
    suspend fun catalogo(): CatalogoResponse

    @GET("api/recintos/{id}/guias-disponibles")
    suspend fun guiasDisponibles(
        @Path("id") recintoId: Int,
        @Query("fecha") fecha: String,     // "2026-11-20"
        @Query("hora") hora: String        // "10:30"
    ): List<Guia>

    // ---------- Favoritos ----------
    @GET("api/favoritos")
    suspend fun favoritos(): List<IdRef>

    @POST("api/favoritos/{recintoId}")
    suspend fun agregarFavorito(@Path("recintoId") recintoId: Int): Response<Unit>

    @DELETE("api/favoritos/{recintoId}")
    suspend fun quitarFavorito(@Path("recintoId") recintoId: Int): Response<Unit>

    // ---------- Visitas ----------
    @GET("api/visitas/mias")
    suspend fun misVisitas(): List<VisitaResponse>

    @POST("api/visitas")
    suspend fun agendarVisita(@Body datos: VisitaRequest): VisitaResponse

    @PATCH("api/visitas/{id}/cancelar")
    suspend fun cancelarVisita(@Path("id") id: Int): VisitaResponse

    // ---------- Rutas ----------
    @GET("api/rutas")
    suspend fun misRutas(): List<RutaResponse>

    @POST("api/rutas")
    suspend fun crearRuta(@Body datos: RutaRequest): RutaResponse

    @DELETE("api/rutas/{id}")
    suspend fun eliminarRuta(@Path("id") id: Int): Response<Unit>

    // ---------- Encargado (requiere token con rol ENCARGADO) ----------
    @PATCH("api/encargado/recinto/estado")
    suspend fun cambiarEstado(@Body datos: EstadoRequest): IdRef

    @PUT("api/encargado/horarios")
    suspend fun reemplazarHorarios(@Body horarios: List<HorarioRequest>): List<HorarioResponse>

    @POST("api/encargado/horarios/especiales")
    suspend fun agregarHorarioEspecial(@Body datos: HorarioRequest): HorarioResponse

    @DELETE("api/encargado/horarios/{id}")
    suspend fun eliminarHorario(@Path("id") id: Int): Response<Unit>

    @POST("api/encargado/eventos")
    suspend fun crearEvento(@Body datos: EventoRequest): IdRef

    @PUT("api/encargado/eventos/{id}")
    suspend fun editarEvento(@Path("id") id: Int, @Body datos: EventoRequest): IdRef

    @DELETE("api/encargado/eventos/{id}")
    suspend fun eliminarEvento(@Path("id") id: Int): Response<Unit>

    @POST("api/encargado/guias/disponibilidad")
    suspend fun agregarDisponibilidad(@Body datos: DisponibilidadRequest): IdRef

    @DELETE("api/encargado/guias/disponibilidad/{id}")
    suspend fun eliminarDisponibilidad(@Path("id") id: Int): Response<Unit>
}
