package com.gmail.vanyadubik.homeassistant.domen.repository

import com.gmail.vanyadubik.homeassistant.domen.model.CloudConnection
import com.gmail.vanyadubik.homeassistant.domen.model.InverterSnapshot
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState

interface DeyeCloudRepository {
    /** False when this build has no Deye developer App ID / App Secret, then the cloud source cannot be used. */
    val isAppConfigured: Boolean

    suspend fun readSnapshot(connection: CloudConnection): ResultState<InverterSnapshot>
}
