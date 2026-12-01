package com.gmail.vanyadubik.homeassistant.di

import com.gmail.vanyadubik.homeassistant.common.di.commonModule
import com.gmail.vanyadubik.homeassistant.common.di.commonPlatformModule
import com.gmail.vanyadubik.homeassistant.commonui.di.commonUiModule
import com.gmail.vanyadubik.homeassistant.commonui.di.commonUiPlatformModule
import com.gmail.vanyadubik.homeassistant.datastore.di.dataStoreModule
import com.gmail.vanyadubik.homeassistant.domen.di.domenModule
import com.gmail.vanyadubik.homeassistant.featurecameras.di.featureCamerasModule
import com.gmail.vanyadubik.homeassistant.featurehome.di.featureHomeModule
import com.gmail.vanyadubik.homeassistant.featureinverter.di.featureInverterModule
import com.gmail.vanyadubik.homeassistant.featurelogin.di.featureLoginModule
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.di.featureSmartDeviceModule
import com.gmail.vanyadubik.homeassistant.featurethermostat.di.featureThermostatModule
import com.gmail.vanyadubik.homeassistant.network.di.networkModule
import com.gmail.vanyadubik.homeassistant.viewmodel.MainViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module
import org.koin.dsl.onClose

public fun doInitKoin() {
    initKoin()
}

public fun initKoin() {
    initKoin(enableNetworkLogs = true) {}
}

public fun initKoin(
    enableNetworkLogs: Boolean = true,
    appDeclaration: KoinAppDeclaration = {}
) =
    startKoin {
        appDeclaration()
        modules(
            listOf(
                appScopeModule(),
                domenModule(),
                dataStoreModule(),
                networkModule(
                    firebaseConfig = firebaseConfig,
                    enableNetworkLogs = enableNetworkLogs
                ),
                featureLoginModule(),
                featureCamerasModule(),
                featureHomeModule(),
                featureInverterModule(),
                featureThermostatModule(),
                featureSmartDeviceModule(),
                mainModule(),
                commonUiModule(),
                commonUiPlatformModule(),
                commonModule(),
                commonPlatformModule(),
            )
        )
    }

fun mainModule() = module {
    viewModelOf(::MainViewModel)
}

fun appScopeModule() = module {
    single<CoroutineScope>(createdAtStart = true) {
        CoroutineScope(SupervisorJob() + Dispatchers.Default)
    } onClose { scope ->
        scope?.cancel()
    }
}
