package com.gmail.vanyadubik.homeassistant.domen.model

import kotlinx.serialization.Serializable

/** Where the inverter data comes from. */
enum class InverterSource {
    /** The inverter's Wi-Fi data logger in the local network (Solarman V5 over TCP). */
    Local,

    /** Deye Cloud OpenAPI. */
    Cloud,
}

/** Local connection to the inverter's Wi-Fi data logger. */
data class InverterConnection(
    val host: String,
    val loggerSerial: Long,
    val port: Int = DEFAULT_PORT,
    val slaveId: Int = 1,
) {
    companion object {
        const val DEFAULT_PORT = 8899
    }
}

/** Data center of the Deye Cloud account. */
enum class CloudRegion(val baseUrl: String) {
    Eu("https://eu1-developer.deyecloud.com/v1.0"),
    Us("https://us1-developer.deyecloud.com/v1.0"),
}

/**
 * The user's Deye Cloud account; the password is stored only as a SHA-256 hash.
 * The App ID and App Secret of the developer application are not part of it, they are set at build time.
 */
data class CloudConnection(
    val region: CloudRegion,
    val email: String,
    val passwordHash: String,
)

/** The connection of the currently selected [InverterSource]. */
sealed interface ActiveConnection {
    data class Local(val connection: InverterConnection) : ActiveConnection
    data class Cloud(val connection: CloudConnection) : ActiveConnection
}

/**
 * One reading of the inverter. Powers are in watts, energies in kWh for the current day.
 * Values the source does not provide are null or empty.
 */
data class InverterSnapshot(
    val pvPowerW: Int,
    /** Positive while importing from the grid, negative while exporting. */
    val gridPowerW: Int,
    val loadPowerW: Int,
    /** Positive while the battery is charging, negative while discharging. */
    val batteryPowerW: Int,
    val batterySoc: Int,
    val batteryVoltage: Double?,
    val batteryCurrent: Double?,
    val batteryTempC: Double?,
    /** Voltages of the phases L1, L2, L3; empty when unknown. */
    val gridVoltages: List<Double>,
    val dailyPvKwh: Double,
    val dailyLoadKwh: Double,
    val dailyImportKwh: Double,
    val dailyExportKwh: Double,
    /** Power of the generator in watts; null when no generator is connected or the source does not report it. */
    val generatorPowerW: Int? = null,
    /** The grid voltage below which the inverter disconnects from the grid; null when the source does not report it. */
    val minGridVoltage: Double? = null,
    /** The grid voltage above which the inverter disconnects from the grid; null when the source does not report it. */
    val maxGridVoltage: Double? = null,
) {
    /** null when the source does not report the grid voltage. */
    val isGridPresent: Boolean?
        get() = if (gridVoltages.isEmpty()) null else gridVoltages.any { it > GRID_PRESENT_MIN_VOLTAGE }
    val isBatteryCharging: Boolean get() = batteryPowerW > POWER_IDLE_W
    val isBatteryDischarging: Boolean get() = batteryPowerW < -POWER_IDLE_W

    private companion object {
        const val GRID_PRESENT_MIN_VOLTAGE = 100.0
        const val POWER_IDLE_W = 20
    }
}

/** Energy totals of one calendar day, kept locally so the statistics can cover longer periods. */
@Serializable
data class DailyEnergy(
    /** ISO date, e.g. 2026-11-24 */
    val date: String,
    val pvKwh: Double,
    val loadKwh: Double,
    val importKwh: Double,
    val exportKwh: Double,
)

enum class StatsPeriod { Day, Week, Month, Year }

/** The voltage of each phase of the grid at the moment [timeMs] (epoch milliseconds). */
data class GridVoltageSample(val timeMs: Long, val voltages: List<Double>)

data class EnergyBucket(val label: String, val generationKwh: Double, val consumptionKwh: Double, val importKwh: Double)

data class EnergyStats(
    val period: StatsPeriod,
    val periodLabel: String,
    val generationKwh: Double,
    val consumptionKwh: Double,
    val importKwh: Double,
    val exportKwh: Double,
    val savings: Double,
    val buckets: List<EnergyBucket>,
)
