package com.gmail.vanyadubik.homeassistant.domen.model

import kotlinx.serialization.Serializable

/** The daily counters of the inverter read at some moment of an hour. */
@Serializable
data class HourReading(val pv: Double, val load: Double, val import: Double)

/** The last reading of each hour of [date] (24 entries, null for an hour without a reading). */
@Serializable
data class HourlyDay(val date: String, val hours: List<HourReading?>)

/** The battery charge of [date] in slots of two hours, a negative value for a slot without a reading. */
@Serializable
data class SocDay(val date: String, val slots: List<Int>)

/** What is recorded during the current day besides the totals of the days; either part is null when it has no data. */
data class TodayTrace(val hourly: HourlyDay?, val soc: SocDay?)
