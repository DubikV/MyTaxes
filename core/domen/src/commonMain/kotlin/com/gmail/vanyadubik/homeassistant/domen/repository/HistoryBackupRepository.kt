package com.gmail.vanyadubik.homeassistant.domen.repository

import com.gmail.vanyadubik.homeassistant.domen.model.DailyEnergy
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.model.TodayTrace

/** Copy of the inverter history of a signed-in user in the cloud; the data of one user is private to that user. */
interface HistoryBackupRepository {
    /** An empty list when the user has no copy yet. */
    suspend fun load(userId: String, idToken: String): ResultState<List<DailyEnergy>>
    suspend fun save(userId: String, idToken: String, days: List<DailyEnergy>): ResultState<Unit>

    /** Hourly readings and battery charge of the day; both parts are null when the user has no copy yet. */
    suspend fun loadToday(userId: String, idToken: String): ResultState<TodayTrace>
    suspend fun saveToday(userId: String, idToken: String, trace: TodayTrace): ResultState<Unit>
}
