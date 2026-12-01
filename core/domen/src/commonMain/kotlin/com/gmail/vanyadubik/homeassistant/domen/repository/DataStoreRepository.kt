package com.gmail.vanyadubik.homeassistant.domen.repository


import com.gmail.vanyadubik.homeassistant.domen.model.PreferenceKey
import kotlinx.coroutines.flow.Flow

interface DataStoreRepository {
    suspend fun <T> setPreference(key: PreferenceKey<T>, value: T)
    fun <T> getPreference(key: PreferenceKey<T>): Flow<T?>
    suspend fun <T> clearPreference(key: PreferenceKey<T>)
    suspend fun clearAllPreference()
    suspend fun logout()
}