package com.example.brewlab.data.local

import com.example.brewlab.model.BrewLog
import com.example.brewlab.model.CoffeeBean
import com.example.brewlab.model.GrinderProfile

fun BrewLogEntity.toDomain(): BrewLog = BrewLog(
    id = id,
    beanName = beanName,
    roastLevel = roastLevel,
    brewMethod = brewMethod,
    grindClicks = grindClicks,
    doseGrams = doseGrams,
    brewTimeSeconds = brewTimeSeconds,
    tasteProfile = tasteProfile,
    rating = rating,
    isSynced = isSynced,
    grinderModel = grinderModel,
    grindMicrons = grindMicrons,
)

fun BrewLog.toEntity(isDeleted: Boolean = false): BrewLogEntity = BrewLogEntity(
    id = id,
    beanName = beanName,
    roastLevel = roastLevel,
    brewMethod = brewMethod,
    grindClicks = grindClicks,
    doseGrams = doseGrams,
    brewTimeSeconds = brewTimeSeconds,
    tasteProfile = tasteProfile,
    rating = rating,
    isSynced = isSynced,
    grinderModel = grinderModel,
    grindMicrons = grindMicrons,
    isDeleted = isDeleted,
)

fun CoffeeBeanEntity.toDomain(): CoffeeBean = CoffeeBean(
    id = id,
    name = name,
    roastLevel = roastLevel,
    baselineMicrons = baselineMicrons,
    imageUrl = imageUrl,
    isSynced = isSynced,
)

fun CoffeeBean.toEntity(): CoffeeBeanEntity = CoffeeBeanEntity(
    id = id,
    name = name,
    roastLevel = roastLevel,
    baselineMicrons = baselineMicrons,
    imageUrl = imageUrl,
    isSynced = isSynced,
)

fun GrinderProfileEntity.toDomain(): GrinderProfile = GrinderProfile(
    id = id,
    modelName = modelName,
    micronsPerClick = micronsPerClick,
    isSynced = isSynced,
)

fun GrinderProfile.toEntity(): GrinderProfileEntity = GrinderProfileEntity(
    id = id,
    modelName = modelName,
    micronsPerClick = micronsPerClick,
    isSynced = isSynced,
)
