package com.example.mentalmathtrainer.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mentalmathtrainer.data.RecordStorage
import com.example.mentalmathtrainer.logic.MathEngine
import com.example.mentalmathtrainer.model.AttemptRecord
import com.example.mentalmathtrainer.model.EvaluationResult
import com.example.mentalmathtrainer.model.Operator
import com.example.mentalmathtrainer.model.Question
import com.example.mentalmathtrainer.model.TrainingAnalysis
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AnswerFeedback(
    val userAnswerText: String,
    val correctAnswerText: String,
    val evaluation: EvaluationResult,
    val elapsedSec: Double
)

data class MentalMathUiState(
    val enabledOperators: Set<Operator> = Operator.entries.toSet(),
    val currentQuestion: Question = MathEngine.generateQuestion(Operator.entries.toSet()),
    val userInput: String = "",
    val inputError: String? = null,
    val feedback: AnswerFeedback? = null,
    val autoAdvanceProgress: Float = 0f,
    val autoAdvanceDelayMs: Long = 1800L,
    val currentElapsedSec: Double = 0.0,
    val records: List<AttemptRecord> = emptyList(),
    val analysis: TrainingAnalysis = MathEngine.analyze(emptyList())
)

class MentalMathViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = RecordStorage(application.applicationContext)
    private val _uiState = MutableStateFlow(MentalMathUiState())
    val uiState: StateFlow<MentalMathUiState> = _uiState.asStateFlow()

    private var questionStartMs: Long = System.currentTimeMillis()
    private var autoAdvanceJob: Job? = null
    private var timerJob: Job? = null

    init {
        val saved = storage.loadRecords()
        _uiState.update {
            it.copy(
                records = saved,
                analysis = MathEngine.analyze(saved)
            )
        }
        startQuestionTimer()
    }

    private fun startQuestionTimer() {
        timerJob?.cancel()
        questionStartMs = System.currentTimeMillis()
        timerJob = viewModelScope.launch {
            while (true) {
                val elapsed = (System.currentTimeMillis() - questionStartMs) / 1000.0
                _uiState.update { it.copy(currentElapsedSec = elapsed) }
                delay(100L)
            }
        }
    }

    fun toggleOperator(operator: Operator) {
        val current = _uiState.value.enabledOperators
        val updated = if (operator in current) {
            if (current.size <= 1) return // 至少保留一种运算
            current - operator
        } else {
            current + operator
        }

        autoAdvanceJob?.cancel()
        val nextQ = MathEngine.generateQuestion(updated)
        _uiState.update {
            it.copy(
                enabledOperators = updated,
                currentQuestion = nextQ,
                userInput = "",
                inputError = null,
                feedback = null,
                autoAdvanceProgress = 0f
            )
        }
        startQuestionTimer()
    }

    fun focusOnlyOperator(operator: Operator) {
        val updated = setOf(operator)
        autoAdvanceJob?.cancel()
        val nextQ = MathEngine.generateQuestion(updated)
        _uiState.update {
            it.copy(
                enabledOperators = updated,
                currentQuestion = nextQ,
                userInput = "",
                inputError = null,
                feedback = null,
                autoAdvanceProgress = 0f
            )
        }
        startQuestionTimer()
    }

    fun setAutoAdvanceDelay(delayMs: Long) {
        _uiState.update { it.copy(autoAdvanceDelayMs = delayMs) }
    }

    fun appendKey(key: String) {
        if (_uiState.value.feedback != null) return
        val cur = _uiState.value.userInput
        val next = when (key) {
            "-" -> {
                if (cur.startsWith("-")) cur.drop(1) else "-$cur"
            }
            "." -> {
                if (cur.contains(".")) cur
                else if (cur.isEmpty() || cur == "-") "${cur}0."
                else "$cur."
            }
            else -> {
                if (cur.length >= 12) cur else cur + key
            }
        }
        _uiState.update { it.copy(userInput = next, inputError = null) }
    }

    fun backspace() {
        if (_uiState.value.feedback != null) return
        _uiState.update {
            it.copy(
                userInput = it.userInput.dropLast(1),
                inputError = null
            )
        }
    }

    fun clearInput() {
        if (_uiState.value.feedback != null) return
        _uiState.update { it.copy(userInput = "", inputError = null) }
    }

    fun submitAnswer() {
        val state = _uiState.value
        if (state.feedback != null) return

        val trimmed = state.userInput.trim()
        val parsed = trimmed.toDoubleOrNull()
        if (parsed == null) {
            _uiState.update { it.copy(inputError = "请输入有效数字") }
            return
        }

        timerJob?.cancel()
        val elapsedMs = (System.currentTimeMillis() - questionStartMs).coerceAtLeast(50L)
        val evaluation = MathEngine.evaluateAnswer(state.currentQuestion, parsed)

        val record = AttemptRecord(
            question = state.currentQuestion,
            userAnswer = parsed,
            userAnswerText = trimmed,
            isCorrect = evaluation.isCorrect,
            relativeErrorPercent = evaluation.relativeErrorPercent,
            elapsedMs = elapsedMs,
            timestampMs = System.currentTimeMillis()
        )
        val updatedRecords = state.records + record
        storage.saveRecords(updatedRecords)

        val feedback = AnswerFeedback(
            userAnswerText = trimmed,
            correctAnswerText = state.currentQuestion.formattedCorrectAnswer(),
            evaluation = evaluation,
            elapsedSec = elapsedMs / 1000.0
        )

        _uiState.update {
            it.copy(
                feedback = feedback,
                inputError = null,
                autoAdvanceProgress = 0f,
                records = updatedRecords,
                analysis = MathEngine.analyze(updatedRecords)
            )
        }

        if (evaluation.isCorrect) {
            scheduleAutoAdvance()
        }
    }

    private fun scheduleAutoAdvance() {
        autoAdvanceJob?.cancel()
        val totalDelay = _uiState.value.autoAdvanceDelayMs
        autoAdvanceJob = viewModelScope.launch {
            val stepMs = 50L
            var elapsed = 0L
            while (elapsed < totalDelay) {
                delay(stepMs)
                elapsed += stepMs
                val progress = (elapsed.toFloat() / totalDelay.toFloat()).coerceIn(0f, 1f)
                _uiState.update { it.copy(autoAdvanceProgress = progress) }
            }
            moveToNextQuestion()
        }
    }

    fun moveToNextQuestion() {
        autoAdvanceJob?.cancel()
        val nextQ = MathEngine.generateQuestion(_uiState.value.enabledOperators)
        _uiState.update {
            it.copy(
                currentQuestion = nextQ,
                userInput = "",
                inputError = null,
                feedback = null,
                autoAdvanceProgress = 0f
            )
        }
        startQuestionTimer()
    }

    fun clearAllRecords() {
        storage.clearRecords()
        _uiState.update {
            it.copy(
                records = emptyList(),
                analysis = MathEngine.analyze(emptyList())
            )
        }
    }
}
