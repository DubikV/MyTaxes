package com.gmail.vanyadubik.homeassistant.domen

import com.gmail.vanyadubik.homeassistant.domen.model.DeviceSchedule
import com.gmail.vanyadubik.homeassistant.domen.model.SchedulePeriod
import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceScheduleTest {

    private fun minutes(hour: Int, minute: Int = 0) = hour * 60 + minute

    private fun period(from: Int, to: Int) = SchedulePeriod(minutes(from), minutes(to))

    @Test
    fun deviceIsOnOnlyInsideThePeriodsOfTheDay() {
        val schedule = DeviceSchedule(enabled = true).withDay(1, listOf(period(8, 12), period(18, 22)))
        assertEquals(false, schedule.isOnAt(1, minutes(7, 59)))
        assertEquals(true, schedule.isOnAt(1, minutes(8)))
        assertEquals(true, schedule.isOnAt(1, minutes(11, 59)))
        // the end itself is already off
        assertEquals(false, schedule.isOnAt(1, minutes(12)))
        assertEquals(false, schedule.isOnAt(1, minutes(15)))
        assertEquals(true, schedule.isOnAt(1, minutes(20)))
        // the other days have their own periods
        assertEquals(false, schedule.isOnAt(2, minutes(9)))
    }

    @Test
    fun periodCanReachTheEndOfTheDay() {
        val schedule = DeviceSchedule(enabled = true).withDay(5, listOf(SchedulePeriod(minutes(22), 24 * 60)))
        assertEquals(true, schedule.isOnAt(5, minutes(23, 59)))
        assertEquals(false, schedule.isOnAt(6, minutes(0)))
    }

    @Test
    fun overlappingAndTouchingPeriodsAreJoined() {
        val schedule = DeviceSchedule().withDay(3, listOf(period(10, 14), period(6, 8), period(12, 16), period(8, 9)))
        assertEquals(listOf(period(6, 9), period(10, 16)), schedule.periodsOf(3))
    }

    @Test
    fun emptyPeriodsAreDropped() {
        val schedule = DeviceSchedule().withDay(1, listOf(period(8, 8), period(9, 10)))
        assertEquals(listOf(period(9, 10)), schedule.periodsOf(1))
    }

    @Test
    fun dayCanBeCopiedToAllDays() {
        val schedule = DeviceSchedule(enabled = true)
            .withDay(1, listOf(period(7, 9), period(19, 23)))
            .withDay(2, listOf(period(1, 2)))
            .withDayCopiedToAll(1)
        for (day in 1..7) assertEquals(listOf(period(7, 9), period(19, 23)), schedule.periodsOf(day))
    }

    @Test
    fun scheduleWithoutPeriodsHasNone() {
        assertEquals(false, DeviceSchedule(enabled = true).hasPeriods)
        assertEquals(true, DeviceSchedule().withDay(4, listOf(period(1, 2))).hasPeriods)
    }
}
