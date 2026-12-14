package com.example.brewlab.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "brew_logs")
data class BrewLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val beanName: String,
    val roastLevel: String,
    val brewMethod: String,
    val grindClicks: Int,
    val doseGrams: Double,
    val brewTimeSeconds: Int,
    val tasteProfile: String,
    val rating: Int,
    val isSynced: Boolean = false,
    val grinderModel: String = "KINGrinder P2",
    val grindMicrons: Int = grindClicks * 33,
    val isDeleted: Boolean = false,
)

@Entity(tableName = "coffee_beans")
data class CoffeeBeanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val roastLevel: String,
    val baselineMicrons: Int,
    val imageUrl: String,
    val isSynced: Boolean = true,
)

@Entity(tableName = "grinder_profiles")
data class GrinderProfileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val modelName: String,
    val micronsPerClick: Int,
    val isSynced: Boolean = true,
)
