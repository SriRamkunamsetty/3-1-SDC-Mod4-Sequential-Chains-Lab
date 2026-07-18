package com.example.data.repository

import com.example.BuildConfig
import com.example.data.api.Content
import com.example.data.api.GenerateContentRequest
import com.example.data.api.GeminiApiService
import com.example.data.api.GenerationConfig
import com.example.data.api.Part
import com.example.data.database.ChainDao
import com.example.data.database.HistoryDao
import com.example.data.model.ChainEntity
import com.example.data.model.ChainStep
import com.example.data.model.HistoryEntity
import com.example.data.model.StepOutput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

sealed interface ChainExecutionState {
    object Idle : ChainExecutionState
    data class Running(
        val currentStepNumber: Int,
        val totalSteps: Int,
        val currentStepTitle: String,
        val completedSteps: List<StepOutput>
    ) : ChainExecutionState
    data class Success(val finalOutputs: List<StepOutput>) : ChainExecutionState
    data class Failure(val error: String, val completedSteps: List<StepOutput>) : ChainExecutionState
}

class ChainRepository(
    private val chainDao: ChainDao,
    private val historyDao: HistoryDao,
    private val apiService: GeminiApiService
) {
    val allChains: Flow<List<ChainEntity>> = chainDao.getAllChains()
    val allHistory: Flow<List<HistoryEntity>> = historyDao.getAllHistory()

    suspend fun insertChain(chain: ChainEntity): Long {
        return chainDao.insertChain(chain)
    }

    suspend fun deleteChainById(id: Int) {
        chainDao.deleteChainById(id)
    }

    suspend fun insertHistory(history: HistoryEntity): Long {
        return historyDao.insertHistory(history)
    }

    suspend fun deleteHistoryById(id: Int) {
        historyDao.deleteHistoryById(id)
    }

    suspend fun clearAllHistory() {
        historyDao.clearAllHistory()
    }

    fun executeSequentialChain(
        chain: ChainEntity,
        initialInputs: Map<String, String>,
        modelName: String = "gemini-3.5-flash"
    ): Flow<ChainExecutionState> = flow {
        val completedSteps = mutableListOf<StepOutput>()
        val variables = initialInputs.toMutableMap()

        val steps = chain.steps.sortedBy { it.stepNumber }
        val totalSteps = steps.size

        for (step in steps) {
            emit(ChainExecutionState.Running(
                currentStepNumber = step.stepNumber,
                totalSteps = totalSteps,
                currentStepTitle = step.title,
                completedSteps = completedSteps.toList()
            ))

            // Format the prompt template with accumulating variables
            val formattedPrompt = formatPrompt(step.promptTemplate, variables)

            try {
                // Call Gemini API
                val apiKey = BuildConfig.GEMINI_API_KEY
                if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
                    throw IllegalStateException("Gemini API key is not configured. Please add your key in the AI Studio Secrets panel.")
                }

                val systemInstructionContent = step.systemInstruction?.let {
                    if (it.isNotBlank()) Content(parts = listOf(Part(text = it))) else null
                }

                val request = GenerateContentRequest(
                    contents = listOf(Content(parts = listOf(Part(text = formattedPrompt)))),
                    generationConfig = GenerationConfig(temperature = step.temperature),
                    systemInstruction = systemInstructionContent
                )

                val response = apiService.generateContent(
                    model = modelName,
                    apiKey = apiKey,
                    request = request
                )

                val outputText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    ?: throw IllegalStateException("Received an empty response from Gemini API for step '${step.title}'.")

                val stepOutput = StepOutput(
                    stepNumber = step.stepNumber,
                    stepTitle = step.title,
                    promptSent = formattedPrompt,
                    rawOutput = outputText
                )

                completedSteps.add(stepOutput)

                // Add to variables so subsequent steps can refer to this output
                // E.g., {step1_output}
                variables["step${step.stepNumber}_output"] = outputText

            } catch (e: Exception) {
                val errorMessage = e.message ?: "Unknown error"
                // Save failed run to history
                val historyEntry = HistoryEntity(
                    chainId = chain.id,
                    chainTitle = chain.title,
                    inputs = initialInputs,
                    outputs = completedSteps.toList(),
                    isSuccess = false,
                    errorMessage = errorMessage
                )
                historyDao.insertHistory(historyEntry)

                emit(ChainExecutionState.Failure(errorMessage, completedSteps.toList()))
                return@flow
            }
        }

        // Save successful run to history
        val historyEntry = HistoryEntity(
            chainId = chain.id,
            chainTitle = chain.title,
            inputs = initialInputs,
            outputs = completedSteps.toList(),
            isSuccess = true
        )
        historyDao.insertHistory(historyEntry)

        emit(ChainExecutionState.Success(completedSteps.toList()))
    }

    private fun formatPrompt(template: String, variables: Map<String, String>): String {
        var formatted = template
        variables.forEach { (key, value) ->
            formatted = formatted.replace("{$key}", value, ignoreCase = true)
        }
        return formatted
    }
}
