package com.example.shalatku

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.shalatku.data.LocationProvider
import com.example.shalatku.data.PrayerLogDao
import com.example.shalatku.data.PrayerLogEntry
import com.example.shalatku.data.PrayerRepository
import com.example.shalatku.data.SalatKuSettingsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SalatKuViewModel(
    private val dao: PrayerLogDao,
    private val settingsRepository: SalatKuSettingsRepository,
    private val locationProvider: LocationProvider,
    private val repository: PrayerRepository = PrayerRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SalatKuUiState())
    val uiState: StateFlow<SalatKuUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    private val today: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    init {
        // Observe Room prayer log for today
        viewModelScope.launch {
            dao.observeByDate(today).collect { entries ->
                val done = entries.filter { it.isDone }.map { it.prayerName }
                _uiState.update { it.copy(donePrayers = done) }
            }
        }

        // Observe DataStore for tasbih roundSize
        viewModelScope.launch {
            settingsRepository.roundSize.collect { size ->
                _uiState.update { it.copy(roundSize = size) }
            }
        }

        // Load Qiblah Direction
        loadQibla()
    }

    fun loadQibla() {
        viewModelScope.launch {
            val (lat, lng) = locationProvider.getLastLocation()
            val direction = repository.getQiblaDirection(lat, lng)
            _uiState.update { it.copy(qiblaDirection = direction) }
        }
    }

    fun loadPrayers(shouldFail: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val (lat, lng) = locationProvider.getLastLocation()
                coroutineScope {
                    val prayersDeferred = async {
                        if (shouldFail) repository.getPrayersWithFailure() else repository.getPrayers(lat, lng)
                    }
                    val reminderDeferred = async { repository.getReminderById(_uiState.value.reminderId) }
                    val qiblaDeferred = async { repository.getQiblaDirection(lat, lng) }

                    val prayers = prayersDeferred.await()
                    val reminder = reminderDeferred.await()
                    val qibla = qiblaDeferred.await()

                    _uiState.update {
                        it.copy(
                            prayers = prayers,
                            reminder = reminder,
                            qiblaDirection = qibla,
                            isLoading = false
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message ?: "Failed to load data") }
            }
        }
    }

    fun loadNextReminder() {
        viewModelScope.launch {
            val nextId = (_uiState.value.reminderId % 5) + 1
            try {
                val text = repository.getReminderById(nextId)
                _uiState.update { it.copy(reminderId = nextId, reminder = text) }
            } catch (e: Exception) {
                // Keep current reminder on error
            }
        }
    }

    fun cancelLoading() {
        loadJob?.cancel()
        _uiState.update { it.copy(isLoading = false) }
    }

    fun togglePrayer(name: String) {
        val isCurrentlyDone = _uiState.value.donePrayers.contains(name)
        viewModelScope.launch {
            dao.upsert(
                PrayerLogEntry(
                    prayerName = name,
                    date = today,
                    isDone = !isCurrentlyDone
                )
            )
        }
    }

    fun clearPrayers() {
        viewModelScope.launch {
            dao.clearDate(today)
        }
    }

    fun selectDay(index: Int) {
        _uiState.update {
            it.copy(selectedDay = index)
        }
    }

    fun incrementTasbih() {
        _uiState.update { state ->
            val next = state.tasbihCount + 1
            if (next == state.roundSize) {
                state.copy(
                    tasbihCount = 0,
                    completedRounds = state.completedRounds + 1
                )
            } else {
                state.copy(
                    tasbihCount = next
                )
            }
        }
    }

    fun resetTasbih() {
        _uiState.update {
            it.copy(
                tasbihCount = 0,
                completedRounds = 0
            )
        }
    }

    fun setRoundSize(size: Int) {
        _uiState.update { it.copy(roundSize = size, tasbihCount = 0) }
        viewModelScope.launch {
            settingsRepository.setRoundSize(size)
        }
    }

    fun loadPrayerTimes() {
        if (_uiState.value.prayerTimes is PrayerTimesUiState.Loading) {
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    prayerTimes = PrayerTimesUiState.Loading
                )
            }

            delay(1500)

            _uiState.update {
                it.copy(
                    prayerTimes = PrayerTimesUiState.Success(_uiState.value.prayers)
                )
            }
        }
    }
}
