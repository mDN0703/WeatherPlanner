package com.example.weathertripplanner.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weathertripplanner.data.repository.AssistantRepository
import com.example.weathertripplanner.domain.logic.LocalAnswer
import com.example.weathertripplanner.domain.model.City
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Чаттағы бір хабарлама. */
sealed interface ChatMessage {
    /** Тізімге керек бірегей нөмір. */
    val id: Int

    data class User(override val id: Int, val text: String) : ChatMessage

    /** Көмекшінің жауабы. Мәтінге оны экран айналдырады. */
    data class Answer(override val id: Int, val answer: LocalAnswer) : ChatMessage
}

data class AssistantUiState(
    val cities: List<City> = emptyList(),
    val selectedCityId: String? = null,
    val messages: List<ChatMessage> = emptyList(),
    /** Жауап дайындалып жатыр. */
    val isThinking: Boolean = false,
)

/** Офлайн көмекшімен чат. Чат телефонда сақталмайды, экран жабылса тазаланады. */
class AssistantViewModel(
    private val assistantRepository: AssistantRepository,
) : ViewModel() {

    private data class Chat(
        val selectedCityId: String? = null,
        val messages: List<ChatMessage> = emptyList(),
        val isThinking: Boolean = false,
    )

    private val chat = MutableStateFlow(Chat())
    private var lastId = 0

    val uiState: StateFlow<AssistantUiState> = combine(
        assistantRepository.observeCities(),
        chat,
    ) { cities, chat ->
        AssistantUiState(
            cities = cities,
            // Таңдалған қала жойылса, тізімдегі бірінші қала таңдалады.
            selectedCityId = cities.find { it.id == chat.selectedCityId }?.id
                ?: cities.firstOrNull()?.id,
            messages = chat.messages,
            isThinking = chat.isThinking,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), AssistantUiState())

    fun selectCity(cityId: String) {
        chat.update { it.copy(selectedCityId = cityId) }
    }

    fun clearChat() {
        chat.update { it.copy(messages = emptyList()) }
    }

    fun send(text: String) {
        val question = text.trim().take(MAX_QUESTION_LENGTH)
        if (question.isEmpty() || chat.value.isThinking) return

        addMessage(ChatMessage.User(nextId(), question))
        chat.update { it.copy(isThinking = true) }
        // Қала чаттың өзінен алынады: uiState жаңа таңдауды әлі көрсетпеуі мүмкін.
        // Қала жойылған болса, көмекші тізімдегі бірінші қаланы алады.
        val selectedCityId = chat.value.selectedCityId
        viewModelScope.launch {
            try {
                val answer = assistantRepository.answer(question, selectedCityId)
                addMessage(ChatMessage.Answer(nextId(), answer))
            } finally {
                chat.update { it.copy(isThinking = false) }
            }
        }
    }

    private fun addMessage(message: ChatMessage) {
        chat.update { it.copy(messages = it.messages + message) }
    }

    private fun nextId(): Int = ++lastId

    private companion object {
        const val MAX_QUESTION_LENGTH = 500
    }
}
