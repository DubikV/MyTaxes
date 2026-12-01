package com.gmail.vanyadubik.homeassistant.domen.repository

import com.gmail.vanyadubik.homeassistant.domen.model.InverterConnection
import com.gmail.vanyadubik.homeassistant.domen.model.InverterSnapshot
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState

interface InverterRepository {
    suspend fun readSnapshot(connection: InverterConnection): ResultState<InverterSnapshot>
}
