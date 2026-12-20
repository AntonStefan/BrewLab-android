package com.example.brewlab

import com.example.brewlab.data.remote.BrewLabApiService
import com.example.brewlab.data.remote.BrewLogDto
import com.example.brewlab.data.remote.CoffeeBeanDto
import com.example.brewlab.data.remote.GrinderProfileDto
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.io.IOException

/**
 * In-memory stand-in for the server, behaving like server/server.js:
 * beans/grinders are matched by name, brews by id, DELETE of an unknown brew answers 404.
 * Set [offline] = true to make every call throw IOException, like Airplane mode does.
 */
internal class FakeBrewLabApi(
    val beans: MutableList<CoffeeBeanDto> = mutableListOf(),
    val grinders: MutableList<GrinderProfileDto> = mutableListOf(),
    val brews: MutableList<BrewLogDto> = mutableListOf(),
) : BrewLabApiService {

    var offline = false
    var deleteStatusOverride: Int? = null
    val deleteRequests = mutableListOf<Int>()

    private fun checkOnline() {
        if (offline) throw IOException("Simulated: no internet")
    }

    override suspend fun getBeans(): List<CoffeeBeanDto> {
        checkOnline()
        return beans.toList()
    }

    override suspend fun upsertBean(bean: CoffeeBeanDto): CoffeeBeanDto {
        checkOnline()
        val index = beans.indexOfFirst { it.name.equals(bean.name, ignoreCase = true) }
        val stored = if (index >= 0) bean.copy(id = beans[index].id) else bean.copy(id = (beans.maxOfOrNull { it.id } ?: 0) + 1)
        if (index >= 0) beans[index] = stored else beans += stored
        return stored
    }

    override suspend fun getGrinders(): List<GrinderProfileDto> {
        checkOnline()
        return grinders.toList()
    }

    override suspend fun upsertGrinder(grinder: GrinderProfileDto): GrinderProfileDto {
        checkOnline()
        val index = grinders.indexOfFirst { it.modelName.equals(grinder.modelName, ignoreCase = true) }
        val stored = if (index >= 0) grinder.copy(id = grinders[index].id) else grinder.copy(id = (grinders.maxOfOrNull { it.id } ?: 0) + 1)
        if (index >= 0) grinders[index] = stored else grinders += stored
        return stored
    }

    override suspend fun getBrews(): List<BrewLogDto> {
        checkOnline()
        return brews.toList()
    }

    override suspend fun putBrew(id: Int, brew: BrewLogDto): BrewLogDto {
        checkOnline()
        val stored = brew.copy(id = id)
        brews.removeAll { it.id == id }
        brews += stored
        return stored
    }

    override suspend fun deleteBrew(id: Int): Response<Unit> {
        checkOnline()
        deleteRequests += id
        deleteStatusOverride?.let { return Response.error(it, "".toResponseBody()) }
        return if (brews.removeAll { it.id == id }) Response.success(Unit) else Response.error(404, "".toResponseBody())
    }
}
