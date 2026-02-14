package com.example.privypoc

import android.app.Application
import com.example.privypoc.di.AppContainer
import io.privy.logging.PrivyLogLevel
import io.privy.sdk.Privy
import io.privy.sdk.PrivyConfig

class PrivyPOCApplication : Application() {

    lateinit var appContainer: AppContainer
        private set

    companion object {
        lateinit var instance: PrivyPOCApplication
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this

        // Initialize Privy SDK (must be on main thread)
        val privy = Privy.init(
            context = applicationContext,
            config = PrivyConfig(
                appId = "cmlhnhfy3019mi80btot31if7",
                appClientId = "client-WY6W1SiSt5ingdi7kwQ2D4Yh3Vn3nrfRDHMqfnK3XwpZ4",
                logLevel = PrivyLogLevel.VERBOSE
            )
        )

        // Initialize app container with dependencies
        appContainer = AppContainer(
            context = applicationContext,
            privy = privy
        )
    }
}