package com.example.gymloop.protein.presentation

import com.example.gymloop.protein.application.DeleteProteinEntryUseCase
import com.example.gymloop.protein.application.GetDailyProteinLogUseCase
import com.example.gymloop.protein.application.LogProteinEntryUseCase
import com.example.gymloop.protein.application.SetProteinGoalUseCase
import com.example.gymloop.protein.domain.DailyProteinLog
import com.example.gymloop.protein.domain.DomainResult
import com.example.gymloop.protein.domain.EpochMillis
import com.example.gymloop.protein.domain.ProteinEntryId
import com.example.gymloop.protein.domain.ProteinRepository
import com.example.gymloop.protein.domain.TrackingDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.round

data class ProteinUiState(
    val selectedDate: TrackingDate,
    val dailyLog: DailyProteinLog,
    val goalInput: String = "",
    val amountInput: String = "",
    val labelInput: String = "",
    val isEditingGoal: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
)

/**
 * Presentation state holder orchestrating protein tracking use cases without duplicating
 * domain validation or progress calculations.
 */
class ProteinTrackerStateHolder(
    repository: ProteinRepository,
    initialDate: TrackingDate = TrackingDate("2026-11-30"),
    private val nowMillis: () -> Long = { 1_764_500_000_000L },
) {
    private val getDailyLog = GetDailyProteinLogUseCase(repository)
    private val setProteinGoal = SetProteinGoalUseCase(repository)
    private val logProteinEntry = LogProteinEntryUseCase(repository)
    private val deleteProteinEntry = DeleteProteinEntryUseCase(repository)

    private var idSequence = 0L

    private val _uiState = MutableStateFlow(
        ProteinUiState(
            selectedDate = initialDate,
            dailyLog = DailyProteinLog(date = initialDate, goal = null),
        ),
    )
    val uiState: StateFlow<ProteinUiState> = _uiState.asStateFlow()

    suspend fun refresh() {
        val date = _uiState.value.selectedDate
        val log = getDailyLog(date)
        _uiState.update { state ->
            state.copy(
                dailyLog = log,
                goalInput = if (state.goalInput.isEmpty() && log.goal != null) {
                    formatRawNumber(log.goal!!.dailyTarget.value)
                } else {
                    state.goalInput
                },
            )
        }
    }

    suspend fun selectPreviousDay() {
        val prev = _uiState.value.selectedDate.previousDay()
        val log = getDailyLog(prev)
        _uiState.update {
            it.copy(
                selectedDate = prev,
                dailyLog = log,
                errorMessage = null,
                statusMessage = null,
            )
        }
    }

    suspend fun selectNextDay() {
        val next = _uiState.value.selectedDate.nextDay()
        val log = getDailyLog(next)
        _uiState.update {
            it.copy(
                selectedDate = next,
                dailyLog = log,
                errorMessage = null,
                statusMessage = null,
            )
        }
    }

    fun openGoalEditor() {
        val currentGoal = _uiState.value.dailyLog.goal?.dailyTarget?.value
        _uiState.update {
            it.copy(
                isEditingGoal = true,
                goalInput = currentGoal?.let(::formatRawNumber) ?: it.goalInput,
                errorMessage = null,
            )
        }
    }

    fun closeGoalEditor() {
        _uiState.update { it.copy(isEditingGoal = false, errorMessage = null) }
    }

    fun onGoalInputChanged(value: String) {
        _uiState.update { it.copy(goalInput = value, errorMessage = null) }
    }

    fun onAmountInputChanged(value: String) {
        _uiState.update { it.copy(amountInput = value, errorMessage = null) }
    }

    fun onLabelInputChanged(value: String) {
        _uiState.update { it.copy(labelInput = value, errorMessage = null) }
    }

    fun dismissMessages() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    suspend fun saveGoal() {
        val parsed = parseDecimal(_uiState.value.goalInput)
        if (parsed == null) {
            _uiState.update {
                it.copy(errorMessage = "Bitte gib ein gültiges Proteinziel in Gramm ein (z. B. 150).")
            }
            return
        }

        when (val result = setProteinGoal(parsed, EpochMillis(nowMillis()))) {
            is DomainResult.Success -> {
                val updatedLog = getDailyLog(_uiState.value.selectedDate)
                _uiState.update {
                    it.copy(
                        dailyLog = updatedLog,
                        isEditingGoal = false,
                        errorMessage = null,
                        statusMessage = "Tagesziel auf ${formatGrams(result.value.dailyTarget.value)} gesetzt.",
                    )
                }
            }
            is DomainResult.Failure -> {
                _uiState.update { it.copy(errorMessage = result.error.message) }
            }
        }
    }

    suspend fun addEntry() {
        val state = _uiState.value
        val parsedAmount = parseDecimal(state.amountInput)
        if (parsedAmount == null) {
            _uiState.update {
                it.copy(errorMessage = "Bitte gib eine gültige Proteinmenge in Gramm ein (z. B. 30).")
            }
            return
        }
        val label = state.labelInput.ifBlank { "Protein-Eintrag" }
        submitEntry(amountGrams = parsedAmount, label = label, clearInputs = true)
    }

    suspend fun quickAdd(amountGrams: Double, label: String) {
        submitEntry(amountGrams = amountGrams, label = label, clearInputs = false)
    }

    private suspend fun submitEntry(
        amountGrams: Double,
        label: String,
        clearInputs: Boolean,
    ) {
        val date = _uiState.value.selectedDate
        val entryId = ProteinEntryId("entry-${nowMillis()}-${++idSequence}")
        val result = logProteinEntry(
            entryId = entryId,
            rawDate = date.isoDate,
            amountGrams = amountGrams,
            rawLabel = label,
            recordedAt = EpochMillis(nowMillis() + idSequence),
        )
        when (result) {
            is DomainResult.Success -> {
                _uiState.update { state ->
                    state.copy(
                        dailyLog = result.value,
                        amountInput = if (clearInputs) "" else state.amountInput,
                        labelInput = if (clearInputs) "" else state.labelInput,
                        errorMessage = null,
                        statusMessage = "${formatGrams(amountGrams)} ($label) hinzugefügt.",
                    )
                }
            }
            is DomainResult.Failure -> {
                _uiState.update { it.copy(errorMessage = result.error.message) }
            }
        }
    }

    suspend fun deleteEntry(entryId: ProteinEntryId) {
        val date = _uiState.value.selectedDate
        when (val result = deleteProteinEntry(date, entryId)) {
            is DomainResult.Success -> {
                _uiState.update {
                    it.copy(
                        dailyLog = result.value,
                        errorMessage = null,
                        statusMessage = "Eintrag entfernt.",
                    )
                }
            }
            is DomainResult.Failure -> {
                _uiState.update { it.copy(errorMessage = result.error.message) }
            }
        }
    }

    private fun parseDecimal(raw: String): Double? =
        raw.trim().replace(',', '.').toDoubleOrNull()
}

fun formatGrams(value: Double): String = "${formatRawNumber(value)} g"

private fun formatRawNumber(value: Double): String {
    val rounded = round(value * 10.0) / 10.0
    val asLong = rounded.toLong()
    return if (rounded == asLong.toDouble()) {
        asLong.toString()
    } else {
        rounded.toString().replace('.', ',')
    }
}
