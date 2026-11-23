package com.example.frontend.repository

import com.example.frontend.dao.FavoritoDao
import com.example.frontend.dao.HorarioDao
import com.example.frontend.dao.RecintoDao
import com.example.frontend.model.Favorito
import com.example.frontend.model.Horario
import com.example.frontend.model.Recinto
import com.example.frontend.network.ApiService
import com.example.frontend.network.HorarioRequest
import com.example.frontend.network.RetrofitClient
import com.example.frontend.network.exigirExito
import com.example.frontend.network.llamarApi
import kotlinx.coroutines.flow.Flow

// Recintos, sus horarios y los favoritos
class RecintoRepository(
    private val recintoDao: RecintoDao,
    private val horarioDao: HorarioDao,
    private val favoritoDao: FavoritoDao,
    private val api: ApiService = RetrofitClient.api
) {
    val recintos: Flow<List<Recinto>> = recintoDao.listar()

    fun recinto(id: Int): Flow<Recinto?> = recintoDao.buscarPorId(id)

    suspend fun cambiarEstado(id: Int, estado: String) = recintoDao.cambiarEstado(id, estado)

    // Horarios
    fun horarios(recintoId: Int): Flow<List<Horario>> = horarioDao.listarPorRecinto(recintoId)
    // Horario especial: se crea en el backend y se guarda en Room con el id del servidor.
    // Lanza ApiException si el backend lo rechaza o no hay conexión.
    suspend fun agregarHorario(horario: Horario) {
        val creado = llamarApi {
            api.agregarHorarioEspecial(HorarioRequest(horario.dia, horario.apertura, horario.cierre, horario.descripcion, horario.fecha))
        }
        horarioDao.insertar(horario.copy(id = creado.id))
    }
    suspend fun actualizarHorario(horario: Horario) = horarioDao.actualizar(horario)
    suspend fun eliminarHorario(horario: Horario) {
        llamarApi { api.eliminarHorario(horario.id) }.exigirExito()
        horarioDao.eliminar(horario)
    }

    // Favoritos
    fun favoritos(usuarioId: Int): Flow<List<Recinto>> = favoritoDao.listarRecintos(usuarioId)
    fun esFavorito(usuarioId: Int, recintoId: Int): Flow<Boolean> = favoritoDao.esFavorito(usuarioId, recintoId)

    suspend fun agregarFavorito(usuarioId: Int, recintoId: Int) =
        favoritoDao.agregar(Favorito(usuarioId, recintoId))

    suspend fun quitarFavorito(usuarioId: Int, recintoId: Int) =
        favoritoDao.quitar(usuarioId, recintoId)
}
