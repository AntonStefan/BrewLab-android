package com.example.brewlab.model

data class GrinderProfile (
    val id: Int,
    val modelName: String,
    val micronsPerClick: Int,
    val isSynced: Boolean = true,
)