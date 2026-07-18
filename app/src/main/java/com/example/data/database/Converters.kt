package com.example.data.database

import androidx.room.TypeConverter
import com.example.data.model.ChainStep
import com.example.data.model.StepOutput
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class Converters {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stringListType = Types.newParameterizedType(List::class.java, String::class.java)
    private val stepListType = Types.newParameterizedType(List::class.java, ChainStep::class.java)
    private val outputListType = Types.newParameterizedType(List::class.java, StepOutput::class.java)
    private val stringMapType = Types.newParameterizedType(Map::class.java, String::class.java, String::class.java)

    private val stringListAdapter = moshi.adapter<List<String>>(stringListType)
    private val stepListAdapter = moshi.adapter<List<ChainStep>>(stepListType)
    private val outputListAdapter = moshi.adapter<List<StepOutput>>(outputListType)
    private val stringMapAdapter = moshi.adapter<Map<String, String>>(stringMapType)

    @TypeConverter
    fun fromStringList(value: List<String>?): String? {
        return stringListAdapter.toJson(value)
    }

    @TypeConverter
    fun toStringList(value: String?): List<String>? {
        return value?.let { stringListAdapter.fromJson(it) }
    }

    @TypeConverter
    fun fromStepList(value: List<ChainStep>?): String? {
        return stepListAdapter.toJson(value)
    }

    @TypeConverter
    fun toStepList(value: String?): List<ChainStep>? {
        return value?.let { stepListAdapter.fromJson(it) }
    }

    @TypeConverter
    fun fromOutputList(value: List<StepOutput>?): String? {
        return outputListAdapter.toJson(value)
    }

    @TypeConverter
    fun toOutputList(value: String?): List<StepOutput>? {
        return value?.let { outputListAdapter.fromJson(it) }
    }

    @TypeConverter
    fun fromStringMap(value: Map<String, String>?): String? {
        return stringMapAdapter.toJson(value)
    }

    @TypeConverter
    fun toStringMap(value: String?): Map<String, String>? {
        return value?.let { stringMapAdapter.fromJson(it) }
    }
}
