package com.example.frontend.viewmodel

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.frontend.database.AppDatabase
import com.example.frontend.model.Recinto
import com.example.frontend.repository.PatrimonioRepository
import com.example.frontend.util.UbicacionUtil
import kotlinx.coroutines.flow.StateFlow

class MapaViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = PatrimonioRepository(AppDatabase.getDatabase(application).patrimonioDao())

    /** Recintos desde Room (Flow): si un encargado cambia el estado, el color del marcador cambia solo. */
    val uiState: StateFlow<UiState<List<Recinto>>> = repo.recintos().toUiState(viewModelScope)

    /** Última ubicación conocida del celular (null si no hay permiso o no hay GPS). */
    fun miUbicacion(): Location? = UbicacionUtil.ultimaUbicacion(getApplication())
}
