package com.example.brewlab.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * The BrewLab REST API, described as a Kotlin interface. Retrofit generates the implementation.
 * Every function is `suspend`, so it runs off the main thread and throws on network failure
 * (IOException) or on a non-2xx answer (HttpException).
 */
interface BrewLabApiService {

    @GET("beans")
    suspend fun getBeans(): List<CoffeeBeanDto>

    /** Creates or updates a bean, matched by name. Returns the stored bean with the server's id. */
    @POST("beans")
    suspend fun upsertBean(@Body bean: CoffeeBeanDto): CoffeeBeanDto

    @GET("grinders")
    suspend fun getGrinders(): List<GrinderProfileDto>

    /** Creates or updates a grinder, matched by model name. Returns it with the server's id. */
    @POST("grinders")
    suspend fun upsertGrinder(@Body grinder: GrinderProfileDto): GrinderProfileDto

    @GET("brews")
    suspend fun getBrews(): List<BrewLogDto>

    /** Creates or replaces the brew with this id. PUT is idempotent, so a retry never duplicates it. */
    @PUT("brews/{id}")
    suspend fun putBrew(@Path("id") id: Int, @Body brew: BrewLogDto): BrewLogDto

    /**
     * Returns the raw [Response] instead of throwing, because 404 is an expected answer here:
     * a brew created and deleted while offline was never on the server.
     */
    @DELETE("brews/{id}")
    suspend fun deleteBrew(@Path("id") id: Int): Response<Unit>
}
