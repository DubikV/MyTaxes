package com.gmail.vanyadubik.homeassistant.domen.model

import kotlinx.serialization.Serializable

/** One period of work within a day: from [startMinutes] to [endMinutes] (minutes since midnight, up to [DAY_MINUTES]). */
@Serializable
data class SchedulePeriod(
    val startMinutes: Int,
    val endMinutes: Int,
)

const val DAY_MINUTES = 24 * 60

/**
 * The schedule of a device: while it is [enabled], the device is on during the periods of the day and off outside them.
 * Every day of the [week] (1 = Monday … 7 = Sunday) has its own periods, as many as needed.
 */
@Serializable
data class DeviceSchedule(
    val enabled: Boolean = false,
    val week: Map<Int, List<SchedulePeriod>> = emptyMap(),
) {
    val hasPeriods: Boolean get() = week.values.any { it.isNotEmpty() }

    fun periodsOf(day: Int): List<SchedulePeriod> = week[day].orEmpty()

    /** True when the schedule says the device is on at [day] and [minuteOfDay]. */
    fun isOnAt(day: Int, minuteOfDay: Int): Boolean =
        periodsOf(day).any { minuteOfDay >= it.startMinutes && minuteOfDay < it.endMinutes }

    /** The schedule with [periods] on [day]; periods that overlap or touch are joined into one. */
    fun withDay(day: Int, periods: List<SchedulePeriod>): DeviceSchedule = copy(week = week + (day to merge(periods)))

    /** The schedule with the periods of [day] on every day of the week. */
    fun withDayCopiedToAll(day: Int): DeviceSchedule {
        val periods = periodsOf(day)
        return copy(week = (1..DAYS_IN_WEEK).associateWith { periods })
    }

    private fun merge(periods: List<SchedulePeriod>): List<SchedulePeriod> {
        val merged = mutableListOf<SchedulePeriod>()
        for (period in periods.filter { it.endMinutes > it.startMinutes }.sortedBy { it.startMinutes }) {
            val last = merged.lastOrNull()
            if (last != null && period.startMinutes <= last.endMinutes) {
                merged[merged.lastIndex] = last.copy(endMinutes = maxOf(last.endMinutes, period.endMinutes))
            } else {
                merged += period
            }
        }
        return merged
    }

    companion object {
        const val DAYS_IN_WEEK = 7
    }
}
