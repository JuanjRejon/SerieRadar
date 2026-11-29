package com.juanjoserejon.serieradar.testing

import android.app.Application
import com.juanjoserejon.serieradar.di.appModule
import com.juanjoserejon.serieradar.domain.repository.TvShowRepository
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

class SerieRadarTestApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val testModule = module {
            single { create(::FakeTvShowRepository) } bind TvShowRepository::class
        }
        startKoin {
            androidContext(this@SerieRadarTestApplication)
            allowOverride(true)
            modules(appModule, testModule)
        }
    }
}
