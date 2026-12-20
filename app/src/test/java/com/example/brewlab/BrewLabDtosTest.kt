package com.example.brewlab

import com.example.brewlab.data.local.BrewLogEntity
import com.example.brewlab.data.remote.CoffeeBeanDto
import com.example.brewlab.data.remote.RetrofitClient
import com.example.brewlab.data.remote.toDto
import com.example.brewlab.data.remote.toEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrewLabDtosTest {

    @Test
    fun brewEntity_toDtoAndBack_keepsAllFields_andServerCopyIsSynced() {
        val local = BrewLogEntity(
            id = 12,
            beanName = "Kimbo Espresso Napoletano",
            roastLevel = "Dark",
            brewMethod = "Espresso",
            grindClicks = 9,
            doseGrams = 18.5,
            brewTimeSeconds = 27,
            tasteProfile = "Bitter",
            rating = 3,
            isSynced = false,
            grinderModel = "Comandante C40",
            grindMicrons = 270,
            isDeleted = false,
        )

        val fromServer = local.toDto().toEntity()

        assertEquals(local.copy(isSynced = true), fromServer)
        assertFalse(fromServer.isDeleted)
    }

    @Test
    fun json_ignoresUnknownServerFields_andFillsDefaults() {
        val body = """
            [{"id":3,"name":"illy Classico Espresso","roastLevel":"Medium","baselineMicrons":300,
              "origin":"Blend","pricePerKg":42.5}]
        """.trimIndent()

        val beans = RetrofitClient.json.decodeFromString<List<CoffeeBeanDto>>(body)

        assertEquals("illy Classico Espresso", beans.single().name)
        assertEquals("", beans.single().imageUrl) // missing field -> default, no crash
        assertTrue(beans.single().toEntity().isSynced)
    }
}
