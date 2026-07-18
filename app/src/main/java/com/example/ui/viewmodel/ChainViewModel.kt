package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.ChainEntity
import com.example.data.model.ChainStep
import com.example.data.model.HistoryEntity
import com.example.data.repository.ChainExecutionState
import com.example.data.repository.ChainRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChainViewModel(private val repository: ChainRepository) : ViewModel() {

    val allChains: StateFlow<List<ChainEntity>> = repository.allChains
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allHistory: StateFlow<List<HistoryEntity>> = repository.allHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _executionState = MutableStateFlow<ChainExecutionState>(ChainExecutionState.Idle)
    val executionState: StateFlow<ChainExecutionState> = _executionState.asStateFlow()

    init {
        // Automatically pre-populate default templates if none exist
        viewModelScope.launch {
            repository.allChains.collect { chains ->
                if (chains.isEmpty()) {
                    prepopulateDefaultChains()
                }
            }
        }
    }

    private suspend fun prepopulateDefaultChains() {
        val prebuiltChains = listOf(
            ChainEntity(
                title = "Marketing Copy Blueprint",
                description = "Formulates a business position, writes target social copy, and drafts an email campaign.",
                inputs = listOf("product_name", "target_audience"),
                isPrebuilt = true,
                steps = listOf(
                    ChainStep(
                        stepNumber = 1,
                        title = "Brand Positioning",
                        systemInstruction = "You are a senior brand strategist.",
                        promptTemplate = "Draft a high-impact positioning statement and target core message for a product called {product_name} that solves problems for {target_audience}."
                    ),
                    ChainStep(
                        stepNumber = 2,
                        title = "Social Media Campaign",
                        systemInstruction = "You are an expert social media manager.",
                        promptTemplate = "Using the positioning statement:\n{step1_output}\n\nWrite a campaign of 3 short tweets and 2 Instagram captions with targeted hashtags."
                    ),
                    ChainStep(
                        stepNumber = 3,
                        title = "Email Launch Newsletter",
                        systemInstruction = "You are a premium copywriter.",
                        promptTemplate = "Using the social copies:\n{step2_output}\n\nAnd the brand positioning:\n{step1_output}\n\nWrite an exciting launch email to convert early interest into paid customers."
                    )
                )
            ),
            ChainEntity(
                title = "Interactive Narrative Suite",
                description = "Develops a character backstory, crafts a story hook, and critiques the style.",
                inputs = listOf("genre", "character_name"),
                isPrebuilt = true,
                steps = listOf(
                    ChainStep(
                        stepNumber = 1,
                        title = "Character Backstory",
                        systemInstruction = "You are a creative novelist.",
                        promptTemplate = "Create a detailed 150-word backstory for a character named {character_name} in a {genre} story, including their background and fatal flaw."
                    ),
                    ChainStep(
                        stepNumber = 2,
                        title = "First Chapter Hook",
                        systemInstruction = "You are a creative novelist.",
                        promptTemplate = "Using the character backstory:\n{step1_output}\n\nWrite a dramatic first paragraph of the first chapter that hooks the reader instantly."
                    ),
                    ChainStep(
                        stepNumber = 3,
                        title = "Literary Critique",
                        systemInstruction = "You are an objective book critic.",
                        promptTemplate = "Analyze the backstory:\n{step1_output}\n\nAnd the hook paragraph:\n{step2_output}\n\nProvide 2 helpful, constructive pointers to improve style, pacing, or dramatic tension."
                    )
                )
            ),
            ChainEntity(
                title = "Smart Code Architect",
                description = "Drafts technical design specs, implements clean code, and generates test suites.",
                inputs = listOf("feature_request", "programming_language"),
                isPrebuilt = true,
                steps = listOf(
                    ChainStep(
                        stepNumber = 1,
                        title = "Technical Design Spec",
                        systemInstruction = "You are a principal software architect.",
                        promptTemplate = "Outline a clear technical design and step-by-step logic for implementing: {feature_request} in {programming_language}."
                    ),
                    ChainStep(
                        stepNumber = 2,
                        title = "Code Implementation",
                        systemInstruction = "You are an expert developer.",
                        promptTemplate = "Based on the technical design plan:\n{step1_output}\n\nWrite the actual complete implementation code in {programming_language}. Ensure it is clean, well-structured, and includes helpful comments."
                    ),
                    ChainStep(
                        stepNumber = 3,
                        title = "Unit Test Suite",
                        systemInstruction = "You are a rigorous QA engineer.",
                        promptTemplate = "Examine the implementation code:\n{step2_output}\n\nWrite comprehensive unit tests covering the happy path and critical edge cases."
                    )
                )
            )
        )

        prebuiltChains.forEach {
            repository.insertChain(it)
        }
    }

    fun runChain(chain: ChainEntity, inputs: Map<String, String>, modelName: String = "gemini-3.5-flash") {
        viewModelScope.launch {
            repository.executeSequentialChain(chain, inputs, modelName).collect { state ->
                _executionState.value = state
            }
        }
    }

    fun resetExecutionState() {
        _executionState.value = ChainExecutionState.Idle
    }

    fun saveCustomChain(title: String, description: String, inputs: List<String>, steps: List<ChainStep>) {
        viewModelScope.launch {
            val customChain = ChainEntity(
                title = title,
                description = description,
                inputs = inputs,
                steps = steps,
                isPrebuilt = false
            )
            repository.insertChain(customChain)
        }
    }

    fun deleteChain(chainId: Int) {
        viewModelScope.launch {
            repository.deleteChainById(chainId)
        }
    }

    fun deleteHistory(historyId: Int) {
        viewModelScope.launch {
            repository.deleteHistoryById(historyId)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllHistory()
        }
    }
}

class ChainViewModelFactory(private val repository: ChainRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ChainViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
