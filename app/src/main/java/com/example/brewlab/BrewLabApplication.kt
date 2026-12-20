package com.example.brewlab

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.example.brewlab.data.remote.RetrofitClient

/**
 * Runs once per app process, before any Activity. Two jobs:
 * 1. Wire the real Room + Retrofit repository (so MainActivity and the UI stay untouched).
 * 2. Give Coil our OkHttp client, so bean photos are requested with the BrewLab User-Agent
 *    (Wikimedia answers 403 to Coil's default "okhttp/x.y" User-Agent).
 */
class BrewLabApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .okHttpClient(RetrofitClient.httpClient)
            .crossfade(true)
            .build()
}
