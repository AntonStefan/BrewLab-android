package com.example.brewlab.model

data class CoffeeBean (
    val id: Int,
    val name: String,
    val roastLevel: String,    // "Light" | "Medium" | "Dark"
    val baselineMicrons: Int,
    val imageUrl: String,
    val isSynced: Boolean = true,
)