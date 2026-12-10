package com.example.brewlab

import com.example.brewlab.data.BrewRepository
import com.example.brewlab.data.FakeBrewRepository

object AppGraph {
    val repository: BrewRepository by lazy { FakeBrewRepository() }
}