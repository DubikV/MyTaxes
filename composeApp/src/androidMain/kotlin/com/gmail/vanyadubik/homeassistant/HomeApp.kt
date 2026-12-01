package com.gmail.vanyadubik.homeassistant

import android.app.Application
import com.gmail.vanyadubik.homeassistant.di.initKoin
import org.koin.android.ext.koin.androidContext

class HomeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@HomeApp)
        }
    }
}
