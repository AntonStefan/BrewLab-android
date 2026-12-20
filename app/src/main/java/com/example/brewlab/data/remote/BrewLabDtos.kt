package com.example.brewlab.data.remote

import com.example.brewlab.data.local.BrewLogEntity
import com.example.brewlab.data.local.CoffeeBeanEntity
import com.example.brewlab.data.local.GrinderProfileEntity
import kotlinx.serialization.Serializable

// DTOs = the exact JSON shape the server sends and receives.
// They are separate from Room entities and from model/* so the server format can change
// without touching the database or the UI. Sync flags (isSynced, isDeleted) are local-only
// bookkeeping, so they never travel over the network.

@Serializable
data class BrewLogDto(
    val id: Int,
    val beanName: String,
    val roastLevel: String,
    val brewMethod: String,
    val grindClicks: Int,
    val doseGrams: Double,
    val brewTimeSeconds: Int,
    val tasteProfile: String,
    val rating: Int,
    val grinderModel: String = "KINGrinder P2",
    val grindMicrons: Int = grindClicks * 33,
)

@Serializable
data class CoffeeBeanDto(
    val id: Int = 0,
    val name: String,
    val roastLevel: String,
    val baselineMicrons: Int,
    val imageUrl: String = "",
)

@Serializable
data class GrinderProfileDto(
    val id: Int = 0,
    val modelName: String,
    val micronsPerClick: Int,
)

// Server -> Room: whatever the server returns is, by definition, synced.

fun BrewLogDto.toEntity(): BrewLogEntity = BrewLogEntity(
    id = id,
    beanName = beanName,
    roastLevel = roastLevel,
    brewMethod = brewMethod,
    grindClicks = grindClicks,
    doseGrams = doseGrams,
    brewTimeSeconds = brewTimeSeconds,
    tasteProfile = tasteProfile,
    rating = rating,
    isSynced = true,
    grinderModel = grinderModel,
    grindMicrons = grindMicrons,
    isDeleted = false,
)

fun CoffeeBeanDto.toEntity(): CoffeeBeanEntity = CoffeeBeanEntity(
    id = id,
    name = name,
    roastLevel = roastLevel,
    baselineMicrons = baselineMicrons,
    imageUrl = imageUrl,
    isSynced = true,
)

fun GrinderProfileDto.toEntity(): GrinderProfileEntity = GrinderProfileEntity(
    id = id,
    modelName = modelName,
    micronsPerClick = micronsPerClick,
    isSynced = true,
)

// Room -> server: used when pushing local (offline) changes.

fun BrewLogEntity.toDto(): BrewLogDto = BrewLogDto(
    id = id,
    beanName = beanName,
    roastLevel = roastLevel,
    brewMethod = brewMethod,
    grindClicks = grindClicks,
    doseGrams = doseGrams,
    brewTimeSeconds = brewTimeSeconds,
    tasteProfile = tasteProfile,
    rating = rating,
    grinderModel = grinderModel,
    grindMicrons = grindMicrons,
)

fun CoffeeBeanEntity.toDto(): CoffeeBeanDto = CoffeeBeanDto(
    id = id,
    name = name,
    roastLevel = roastLevel,
    baselineMicrons = baselineMicrons,
    imageUrl = imageUrl,
)

fun GrinderProfileEntity.toDto(): GrinderProfileDto = GrinderProfileDto(
    id = id,
    modelName = modelName,
    micronsPerClick = micronsPerClick,
)
