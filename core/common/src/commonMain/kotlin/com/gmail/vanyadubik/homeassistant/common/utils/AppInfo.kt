package com.gmail.vanyadubik.homeassistant.common.utils

expect class AppInfo {
    fun getAppVersion(): String
    fun getAppCodeVersion(): Long
}