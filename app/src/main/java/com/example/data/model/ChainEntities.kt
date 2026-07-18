package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ChainStep(
    val stepNumber: Int,
    val title: String,
    val systemInstruction: String? = null,
    val promptTemplate: String,
    val temperature: Float = 0.7f
)

@JsonClass(generateAdapter = true)
data class StepOutput(
    val stepNumber: Int,
    val stepTitle: String,
    val promptSent: String,
    val rawOutput: String
)

@Entity(tableName = "chains")
data class ChainEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val inputs: List<String>, // list of input variable names, e.g. ["product_name", "target_audience"]
    val steps: List<ChainStep>,
    val isPrebuilt: Boolean = false
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val chainId: Int,
    val chainTitle: String,
    val timestamp: Long = System.currentTimeMillis(),
    val inputs: Map<String, String>, // map of inputs used
    val outputs: List<StepOutput>,
    val isSuccess: Boolean = true,
    val errorMessage: String? = null
)
