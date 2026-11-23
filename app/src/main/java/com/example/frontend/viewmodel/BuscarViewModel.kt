package com.example.frontend.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.frontend.database.AppDatabase
import com.example.frontend.model.Recinto
import com.example.frontend.repository.PatrimonioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import java.text.Normalizer

/** Lo que el usuario escribió y los filtros que eligió (null = "Todos"). */
data class FiltrosBusqueda(
    val texto: String = "",
    val estado: String? = null,
    val comuna: String? = null,
    val tipo: String? = null
)

/** Resultado de la búsqueda + las comunas y tipos que existen (para armar los filtros). */
data class ResultadoBusqueda(
    val recintos: List<Recinto>,
    val comunas: List<String>,
    val tipos: List<String>
)

class BuscarViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = PatrimonioRepository(AppDatabase.getDatabase(application).patrimonioDao())

    private val _filtros = MutableStateFlow(FiltrosBusqueda())
    val filtros: StateFlow<FiltrosBusqueda> = _filtros.asStateFlow()

    // combine: se vuelve a calcular cuando cambia la lista de recintos (Room) o cualquier filtro
    val uiState: StateFlow<UiState<ResultadoBusqueda>> =
        combine(repo.recintos(), _filtros) { recintos, f ->
            val texto = sinTildes(f.texto.trim())
            ResultadoBusqueda(
                recintos = recintos.filter { r ->
                    (texto.isEmpty() || sinTildes(r.nombre).contains(texto) || sinTildes(r.comuna).contains(texto)) &&
                        (f.estado == null || r.estado == f.estado) &&
                        (f.comuna == null || r.comuna == f.comuna) &&
                        (f.tipo == null || r.tipo == f.tipo)
                },
                comunas = recintos.map { it.comuna }.distinct().sorted(),
                tipos = recintos.map { it.tipo }.distinct().sorted()
            )
        }.toUiState(viewModelScope)

    fun cambiarTexto(v: String) { _filtros.value = _filtros.value.copy(texto = v.take(40)) }
    fun cambiarEstado(v: String?) { _filtros.value = _filtros.value.copy(estado = v) }
    fun cambiarComuna(v: String?) { _filtros.value = _filtros.value.copy(comuna = v) }
    fun cambiarTipo(v: String?) { _filtros.value = _filtros.value.copy(tipo = v) }
    fun limpiar() { _filtros.value = FiltrosBusqueda() }

    /** "Basílica" -> "basilica": así "basilica" también encuentra "Basílica". */
    private fun sinTildes(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").lowercase()
}
