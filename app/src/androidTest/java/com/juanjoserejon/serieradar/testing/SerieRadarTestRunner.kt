package com.juanjoserejon.serieradar.testing

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner

class SerieRadarTestRunner : AndroidJUnitRunner() {
    override fun newApplication(
        cl: ClassLoader,
        className: String,
        context: Context,
    ): Application = super.newApplication(cl, SerieRadarTestApplication::class.java.name, context)
}
