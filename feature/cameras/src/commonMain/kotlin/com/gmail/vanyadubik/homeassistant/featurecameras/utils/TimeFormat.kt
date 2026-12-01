package com.gmail.vanyadubik.homeassistant.featurecameras.utils

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** The time of the day in the time zone of the phone: 08:30:05 */
@OptIn(ExperimentalTime::class)
fun Long.formatClock(): String {
    val time = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.currentSystemDefault())
    fun two(value: Int) = value.toString().padStart(2, '0')
    return "${two(time.hour)}:${two(time.minute)}:${two(time.second)}"
}
