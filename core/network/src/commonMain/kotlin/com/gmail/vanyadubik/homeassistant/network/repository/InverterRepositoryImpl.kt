package com.gmail.vanyadubik.homeassistant.network.repository

import com.gmail.vanyadubik.homeassistant.common.logger.LogE
import com.gmail.vanyadubik.homeassistant.domen.model.ErrorCode
import com.gmail.vanyadubik.homeassistant.domen.model.InverterConnection
import com.gmail.vanyadubik.homeassistant.domen.model.InverterSnapshot
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.repository.InverterRepository
import com.gmail.vanyadubik.homeassistant.network.inverter.SolarmanV5Client
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Register map of the Deye three-phase hybrid inverters (SUN-xK-SG04LP3).
 * Addresses follow the manufacturer's Modbus protocol; they were not checked against a physical device yet.
 * The registers are read in small blocks because some data loggers drop the connection on big requests.
 */
class InverterRepositoryImpl : InverterRepository {

    /** The logger serves one request at a time. */
    private val mutex = Mutex()

    override suspend fun readSnapshot(connection: InverterConnection): ResultState<InverterSnapshot> = mutex.withLock {
        // the caller may be on the main thread, sockets must not be opened there
        withContext(Dispatchers.IO) { read(connection) }
    }

    private suspend fun read(connection: InverterConnection): ResultState<InverterSnapshot> {
        return try {
            val client = SolarmanV5Client(connection.host, connection.port, connection.loggerSerial, connection.slaveId)
            val snapshot = client.connect { session ->
                val registers = HashMap<Int, Int>()
                for ((start, count) in BLOCKS) {
                    val values = try {
                        session.readHoldingRegisters(start, count)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        throw IllegalStateException("Registers $start-${start + count - 1}: ${describe(e)}", e)
                    }
                    values.forEachIndexed { index, value -> registers[start + index] = value }
                }
                mapSnapshot(registers)
            }
            ResultState.Success(snapshot)
        } catch (e: TimeoutCancellationException) {
            fail("Connection timed out. Check the logger IP address and that the phone is in the same network", e, ErrorCode.InverterTimeout)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            fail(describe(e), e, if (isClosed(e)) ErrorCode.InverterConnectionClosed else null)
        }
    }

    private fun fail(message: String, cause: Throwable, code: ErrorCode? = null): ResultState<InverterSnapshot> {
        LogE("InverterRepository", "Read failed: $message")
        return ResultState.Error(message = message, throwable = cause, code = code)
    }

    /** The logger shut the connection; the exception may be wrapped, so the whole chain is looked at. */
    private fun isClosed(e: Throwable): Boolean = generateSequence(e) { it.cause }.any { error ->
        val name = error::class.simpleName.orEmpty()
        name.contains("Closed") || name.contains("EOF") || name.contains("Reset")
    }

    /** Exceptions of the socket layer often have no message at all. */
    private fun describe(e: Throwable): String {
        val name = e::class.simpleName.orEmpty()
        return when {
            isClosed(e) -> "The logger closed the connection (check the serial number, or another app may be connected to the logger)"
            !e.message.isNullOrBlank() -> e.message!!
            else -> name.ifBlank { "Unknown error" }
        }
    }

    private fun mapSnapshot(registers: Map<Int, Int>): InverterSnapshot {
        fun r(register: Int) = registers.getValue(register)
        fun signed(value: Int) = if (value > Short.MAX_VALUE) value - 0x10000 else value

        val pv = (REG_PV_POWER_FIRST..REG_PV_POWER_LAST).sumOf { r(it) }
        return InverterSnapshot(
            pvPowerW = pv,
            gridPowerW = signed(r(REG_GRID_POWER)),
            loadPowerW = signed(r(REG_LOAD_POWER)),
            // the inverter reports a positive value while discharging
            batteryPowerW = -signed(r(REG_BATTERY_POWER)),
            batterySoc = r(REG_BATTERY_SOC).coerceIn(0, 100),
            batteryVoltage = r(REG_BATTERY_VOLTAGE) / 100.0,
            batteryCurrent = -signed(r(REG_BATTERY_CURRENT)) / 100.0,
            batteryTempC = (r(REG_BATTERY_TEMPERATURE) - TEMPERATURE_OFFSET) / 10.0,
            gridVoltages = listOf(r(REG_GRID_VOLTAGE_L1), r(REG_GRID_VOLTAGE_L2), r(REG_GRID_VOLTAGE_L3)).map { it / 10.0 },
            dailyPvKwh = r(REG_DAILY_PV) / 10.0,
            dailyLoadKwh = r(REG_DAILY_LOAD) / 10.0,
            dailyImportKwh = r(REG_DAILY_IMPORT) / 10.0,
            dailyExportKwh = r(REG_DAILY_EXPORT) / 10.0,
            // 0 would mean the register is not used by this firmware, then the value entered by the user is taken
            minGridVoltage = r(REG_MIN_GRID_VOLTAGE).takeIf { it > 0 }?.let { it / 10.0 },
            maxGridVoltage = r(REG_MAX_GRID_VOLTAGE).takeIf { it > 0 }?.let { it / 10.0 },
        )
    }

    private companion object {
        // daily energy counters, 0.1 kWh
        const val REG_DAILY_IMPORT = 520
        const val REG_DAILY_EXPORT = 521
        const val REG_DAILY_LOAD = 526
        const val REG_DAILY_PV = 529

        // grid protection settings, 0.1 V; found by comparing a dump of the registers with the display (180 V and
        // 265 V), the same values are also in 354-357, which are probably the protection stages
        const val REG_MAX_GRID_VOLTAGE = 185
        const val REG_MIN_GRID_VOLTAGE = 186

        // live values
        const val REG_BATTERY_TEMPERATURE = 586
        const val REG_BATTERY_VOLTAGE = 587
        const val REG_BATTERY_SOC = 588
        const val REG_BATTERY_POWER = 590
        const val REG_BATTERY_CURRENT = 591
        const val REG_GRID_VOLTAGE_L1 = 598
        const val REG_GRID_VOLTAGE_L2 = 599
        const val REG_GRID_VOLTAGE_L3 = 600
        const val REG_GRID_POWER = 625
        const val REG_LOAD_POWER = 653
        const val REG_PV_POWER_FIRST = 672
        const val REG_PV_POWER_LAST = 675
        const val TEMPERATURE_OFFSET = 1000

        /** (first register, count) */
        val BLOCKS = listOf(
            520 to 7,
            185 to 2,
            529 to 1,
            586 to 6,
            598 to 3,
            625 to 1,
            653 to 1,
            672 to 4,
        )
    }
}
