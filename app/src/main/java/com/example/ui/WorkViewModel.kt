package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.WorkRecord
import com.example.data.WorkRecordRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class WorkUiState(
    val totalHours: Double = 0.0,
    val records: List<WorkRecord> = emptyList(),
    val defaultMorningHours: Double = 4.0,
    val defaultAfternoonHours: Double = 4.0,
    val refreshCycle: String = "weekly", // "weekly", "monthly", "manual"
    val suggestedType: String = "morning" // "morning" or "afternoon"
)

class WorkViewModel(private val repository: WorkRecordRepository) : ViewModel() {

    private val _suggestedType = MutableStateFlow("morning")
    val suggestedType: StateFlow<String> = _suggestedType.asStateFlow()

    init {
        checkTimeAndSuggest()
    }

    fun checkTimeAndSuggest() {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        _suggestedType.value = if (hour >= 14) "afternoon" else "morning"
    }

    val uiState: StateFlow<WorkUiState> = combine(
        repository.allRecords,
        repository.defaultMorningHours,
        repository.defaultAfternoonHours,
        repository.refreshCycle,
        _suggestedType
    ) { records, morningHours, afternoonHours, cycle, suggestion ->
        val sinceTimestamp = when (cycle) {
            "weekly" -> getStartOfWeek()
            "monthly" -> getStartOfMonth()
            else -> 0L
        }
        val filteredRecords = records.filter { it.timestamp >= sinceTimestamp }
        val total = filteredRecords.sumOf { it.hours }

        WorkUiState(
            totalHours = total,
            records = filteredRecords,
            defaultMorningHours = morningHours,
            defaultAfternoonHours = afternoonHours,
            refreshCycle = cycle,
            suggestedType = suggestion
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WorkUiState()
    )

    fun addRecord(type: String, hours: Double, note: String? = null, customTimestamp: Long? = null) {
        viewModelScope.launch {
            val timestamp = customTimestamp ?: System.currentTimeMillis()
            repository.insert(
                WorkRecord(
                    timestamp = timestamp,
                    hours = hours,
                    type = type,
                    note = note
                )
            )
        }
    }

    fun deleteRecord(id: Long) {
        viewModelScope.launch {
            repository.delete(id)
        }
    }

    fun clearAllRecords() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    fun updateDefaultMorningHours(hours: Double) {
        viewModelScope.launch {
            repository.saveDefaultMorningHours(hours)
        }
    }

    fun updateDefaultAfternoonHours(hours: Double) {
        viewModelScope.launch {
            repository.saveDefaultAfternoonHours(hours)
        }
    }

    fun updateRefreshCycle(cycle: String) {
        viewModelScope.launch {
            repository.saveRefreshCycle(cycle)
        }
    }

    private fun getStartOfWeek(): Long {
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        return cal.timeInMillis
    }

    private fun getStartOfMonth(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal.timeInMillis
    }
}

class WorkViewModelFactory(private val repository: WorkRecordRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WorkViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return WorkViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
