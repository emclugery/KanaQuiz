package fr.enssat.kanaquiz.agrosboi_eclugery.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.enssat.kanaquiz.agrosboi_eclugery.data.repository.ResultRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = ResultRepository.get(app)

    val grade: StateFlow<Double?> = repository.currentGrade
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val progression: StateFlow<List<Double>> = repository.progression
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}