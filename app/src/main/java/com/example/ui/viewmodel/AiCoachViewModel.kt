package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AiAdvisorRepository
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "AiCoachVM"

class AiCoachViewModel(
    private val aiRepository: AiAdvisorRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _reportState = MutableStateFlow<AiReportState>(AiReportState.Idle)
    val reportState: StateFlow<AiReportState> = _reportState.asStateFlow()

    private val _messages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val conversationHistory = mutableListOf<Content>()

    fun generateReport(focusTopic: String, healthSnapshot: String) {
        viewModelScope.launch {
            _reportState.value = AiReportState.Loading
            try {
                val report = aiRepository.generateHealthReport(focusTopic, healthSnapshot)
                _reportState.value = AiReportState.Success(report, focusTopic)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI report generation timed out", e)
                _reportState.value = AiReportState.Error(
                    "ИИ-анализ занял слишком много времени. Проверьте сеть и попробуйте ещё раз."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI report generation failed for user $currentUserId", e)
                _reportState.value = AiReportState.Error(
                    e.localizedMessage ?: "Не удалось сформировать ИИ-отчёт."
                )
            }
        }
    }

    fun sendQuestion(question: String, healthSnapshot: String) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isEmpty() || _isChatLoading.value) return

        _chatError.value = null
        val userMsg = AiChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = cleanQuestion
        )
        _messages.value = _messages.value + userMsg
        _isChatLoading.value = true
        _streamingReply.value = ""

        viewModelScope.launch {
            try {
                val fullReply = aiRepository.streamAdvisorChat(
                    history = conversationHistory.toList(),
                    healthContext = healthSnapshot,
                    userQuestion = cleanQuestion,
                    onChunk = { partial -> _streamingReply.value = partial }
                )
                if (fullReply.isNotBlank()) {
                    val userContentText = if (conversationHistory.isEmpty()) {
                        "Контекст моих показателей здоровья:\n$healthSnapshot\n\nМой вопрос: $cleanQuestion"
                    } else {
                        cleanQuestion
                    }
                    conversationHistory.add(content("user") { text(userContentText) })
                    conversationHistory.add(content("model") { text(fullReply) })
                    _messages.value = _messages.value + AiChatMessage(
                        id = "m_${System.currentTimeMillis()}",
                        isUser = false,
                        text = fullReply
                    )
                } else {
                    _chatError.value = "ИИ вернул пустой ответ. Попробуйте переформулировать вопрос."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _chatError.value = "Время ожидания ответа истекло. Попробуйте ещё раз."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _chatError.value = e.localizedMessage ?: "Ошибка обращения к ИИ-помощнику."
            } finally {
                _streamingReply.value = null
                _isChatLoading.value = false
            }
        }
    }

    fun clearChat() {
        conversationHistory.clear()
        _messages.value = emptyList()
        _chatError.value = null
        _streamingReply.value = null
    }
}
