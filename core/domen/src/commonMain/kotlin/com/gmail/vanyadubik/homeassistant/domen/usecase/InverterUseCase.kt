package com.gmail.vanyadubik.homeassistant.domen.usecase

import com.gmail.vanyadubik.homeassistant.common.utils.sha256Hex
import com.gmail.vanyadubik.homeassistant.domen.model.ActiveConnection
import com.gmail.vanyadubik.homeassistant.domen.model.CloudConnection
import com.gmail.vanyadubik.homeassistant.domen.model.CloudRegion
import com.gmail.vanyadubik.homeassistant.domen.model.DailyEnergy
import com.gmail.vanyadubik.homeassistant.domen.model.EnergyBucket
import com.gmail.vanyadubik.homeassistant.domen.model.EnergyStats
import com.gmail.vanyadubik.homeassistant.domen.model.GridVoltageSample
import com.gmail.vanyadubik.homeassistant.domen.model.HourReading
import com.gmail.vanyadubik.homeassistant.domen.model.HourlyDay
import com.gmail.vanyadubik.homeassistant.domen.model.SocDay
import com.gmail.vanyadubik.homeassistant.domen.model.TodayTrace
import com.gmail.vanyadubik.homeassistant.domen.model.InverterConnection
import com.gmail.vanyadubik.homeassistant.domen.model.InverterSnapshot
import com.gmail.vanyadubik.homeassistant.domen.model.InverterSource
import com.gmail.vanyadubik.homeassistant.domen.model.PreferenceKey
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.model.StatsPeriod
import com.gmail.vanyadubik.homeassistant.domen.repository.DeyeCloudRepository
import com.gmail.vanyadubik.homeassistant.domen.repository.HistoryBackupRepository
import com.gmail.vanyadubik.homeassistant.domen.repository.InverterRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** Polls the inverter from the selected source, keeps the daily energy history and builds the statistics from it. */
@OptIn(ExperimentalTime::class, ExperimentalCoroutinesApi::class)
class InverterUseCase(
    private val inverterRepository: InverterRepository,
    private val cloudRepository: DeyeCloudRepository,
    private val dataStoreUseCase: DataStoreUseCase,
    private val authUseCase: AuthUseCase,
    private val historyBackup: HistoryBackupRepository,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var lastHistorySaveMs = 0L
    private val historyLock = Mutex()
    private var lastBackupMs = 0L

    // what is in the store, kept decoded so that a reading does not read, parse and write the whole history again
    private var historyCache: List<DailyEnergy>? = null
    private var socCache: SocDay? = null
    private var hourlyCache: HourlyDay? = null
    private var lastBackedUp: List<DailyEnergy>? = null
    private var lastBackedUpToday: TodayTrace? = null

    /** The user whose cloud copy is already merged into the local history; the copy is not written before that. */
    private var restoredFor: String? = null

    val source: Flow<InverterSource> = dataStoreUseCase.getPreference(PreferenceKey.InverterSourceKey)
        .map { name -> InverterSource.entries.firstOrNull { it.name == name } ?: InverterSource.Local }
        .distinctUntilChanged()

    val localConnection: Flow<InverterConnection?> = combine(
        dataStoreUseCase.getPreference(PreferenceKey.InverterHost),
        dataStoreUseCase.getPreference(PreferenceKey.InverterLoggerSerial),
    ) { host, serial ->
        val loggerSerial = serial?.toLongOrNull()
        if (host.isNullOrBlank() || loggerSerial == null) null else InverterConnection(host = host, loggerSerial = loggerSerial)
    }.distinctUntilChanged()

    val cloudConnection: Flow<CloudConnection?> = combine(
        dataStoreUseCase.getPreference(PreferenceKey.CloudRegionKey),
        dataStoreUseCase.getPreference(PreferenceKey.CloudEmail),
        dataStoreUseCase.getPreference(PreferenceKey.CloudPasswordHash),
    ) { region, email, passwordHash ->
        if (email.isNullOrBlank() || passwordHash.isNullOrBlank()) {
            null
        } else {
            CloudConnection(
                region = CloudRegion.entries.firstOrNull { it.name == region } ?: CloudRegion.Eu,
                email = email,
                passwordHash = passwordHash,
            )
        }
    }.distinctUntilChanged()

    /** Whether this build contains the Deye developer App ID and App Secret. */
    val isCloudAppConfigured: Boolean get() = cloudRepository.isAppConfigured

    /** Connection of the selected source, null while it is not configured. */
    val activeConnection: Flow<ActiveConnection?> = combine(source, localConnection, cloudConnection) { source, local, cloud ->
        when (source) {
            InverterSource.Local -> local?.let { ActiveConnection.Local(it) }
            InverterSource.Cloud -> cloud?.let { ActiveConnection.Cloud(it) }
        }
    }.distinctUntilChanged()

    val tariff: Flow<Double> = dataStoreUseCase.getPreference(PreferenceKey.InverterTariff).map { it ?: DEFAULT_TARIFF }

    suspend fun setSource(source: InverterSource) = dataStoreUseCase.setPreference(PreferenceKey.InverterSourceKey, source.name)

    /** Returns false when the host or the logger serial number is not valid. */
    suspend fun saveLocalConnection(host: String, loggerSerial: String): Boolean {
        val cleanHost = host.trim()
        val serial = loggerSerial.trim().toLongOrNull()
        if (cleanHost.isEmpty() || serial == null || serial <= 0) return false
        dataStoreUseCase.setPreference(PreferenceKey.InverterHost, cleanHost)
        dataStoreUseCase.setPreference(PreferenceKey.InverterLoggerSerial, serial.toString())
        return true
    }

    /**
     * Returns false when a required value is missing. A blank [password] keeps the stored one,
     * a new one is saved only as a SHA-256 hash.
     */
    suspend fun saveCloudConnection(region: CloudRegion, email: String, password: String): Boolean {
        val storedHash = dataStoreUseCase.getPreference(PreferenceKey.CloudPasswordHash).first()
        val hash = if (password.isEmpty()) storedHash else sha256Hex(password)
        if (email.isBlank() || hash.isNullOrBlank()) return false
        dataStoreUseCase.setPreference(PreferenceKey.CloudRegionKey, region.name)
        dataStoreUseCase.setPreference(PreferenceKey.CloudEmail, email.trim())
        dataStoreUseCase.setPreference(PreferenceKey.CloudPasswordHash, hash)
        return true
    }

    /** Usable capacity of the battery in kWh, entered by the user; null when not set. */
    val batteryCapacityKwh: Flow<Double?> = dataStoreUseCase.getPreference(PreferenceKey.InverterBatteryCapacity)
        .map { value -> value?.takeIf { it > 0 } }

    suspend fun setBatteryCapacity(value: Double?) {
        if (value == null || value <= 0) dataStoreUseCase.clearPreference(PreferenceKey.InverterBatteryCapacity)
        else dataStoreUseCase.setPreference(PreferenceKey.InverterBatteryCapacity, value)
    }

    /** The battery charge of today in [SOC_SLOTS] slots of two hours; null for a slot without a reading. */
    fun observeSocToday(): Flow<List<Int?>> = dataStoreUseCase.getPreference(PreferenceKey.InverterSocHistory).map { raw ->
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
        val day = decodeSocDay(raw)?.takeIf { it.date == today }
        List(SOC_SLOTS) { slot -> day?.slots?.getOrNull(slot)?.takeIf { it >= 0 } }
    }

    /** The lowest grid voltage the inverter works at, entered by the user; null when not set. */
    val minGridVoltage: Flow<Double?> = dataStoreUseCase.getPreference(PreferenceKey.InverterMinGridVoltage)
        .map { value -> value?.takeIf { it > 0 } }

    suspend fun setMinGridVoltage(value: Double?) {
        if (value == null || value <= 0) dataStoreUseCase.clearPreference(PreferenceKey.InverterMinGridVoltage)
        else dataStoreUseCase.setPreference(PreferenceKey.InverterMinGridVoltage, value)
    }

    private val _gridVoltageHistory = MutableStateFlow<List<GridVoltageSample>>(emptyList())

    /** The grid voltage of the last [VOLTAGE_WINDOW_MS]; kept in memory while the readings are polled. */
    val gridVoltageHistory: StateFlow<List<GridVoltageSample>> = _gridVoltageHistory

    private fun recordVoltage(snapshot: InverterSnapshot) {
        if (snapshot.gridVoltages.isEmpty()) return
        val now = Clock.System.now().toEpochMilliseconds()
        _gridVoltageHistory.update { samples ->
            samples.filter { now - it.timeMs <= VOLTAGE_WINDOW_MS } + GridVoltageSample(now, snapshot.gridVoltages)
        }
    }

    suspend fun setTariff(value: Double) = dataStoreUseCase.setPreference(PreferenceKey.InverterTariff, value)

    /** Emits a new result at the interval of the selected source for as long as it is collected. */
    fun observeSnapshot(): Flow<ResultState<InverterSnapshot>> = activeConnection.flatMapLatest { connection ->
        when (connection) {
            null -> flowOf<ResultState<InverterSnapshot>>(ResultState.Inactive)
            is ActiveConnection.Local -> poll(LOCAL_POLL_MS, LOCAL_RETRY_MS) { inverterRepository.readSnapshot(connection.connection) }
            // the cloud refreshes every few minutes and limits the number of requests
            is ActiveConnection.Cloud -> poll(CLOUD_POLL_MS, CLOUD_RETRY_MS) { cloudRepository.readSnapshot(connection.connection) }
        }
    }

    private fun poll(
        intervalMs: Long,
        retryMs: Long,
        read: suspend () -> ResultState<InverterSnapshot>,
    ): Flow<ResultState<InverterSnapshot>> = flow {
        emit(ResultState.Loading)
        while (true) {
            val result = read()
            emit(result)
            if (result is ResultState.Success) result.data?.let {
                recordVoltage(it)
                recordToday(it)
            }
            delay(if (result is ResultState.Success) intervalMs else retryMs)
        }
    }

    fun observeStats(period: StatsPeriod): Flow<EnergyStats> = combine(
        dataStoreUseCase.getPreference(PreferenceKey.InverterHistory).map(::decodeHistory),
        dataStoreUseCase.getPreference(PreferenceKey.InverterHourlyHistory).map(::decodeHourlyDay),
        tariff,
    ) { history, hourly, tariff -> buildStats(period, history, hourly, tariff, now()) }

    private suspend fun recordToday(snapshot: InverterSnapshot) {
        val now = Clock.System.now().toEpochMilliseconds()
        if (now - lastHistorySaveMs < HISTORY_SAVE_INTERVAL_MS) return
        lastHistorySaveMs = now
        val today = DailyEnergy(
            date = today().toString(),
            pvKwh = snapshot.dailyPvKwh,
            loadKwh = snapshot.dailyLoadKwh,
            importKwh = snapshot.dailyImportKwh,
            exportKwh = snapshot.dailyExportKwh,
        )
        val updated = historyLock.withLock {
            val history = loadHistory()
            // the counters have a step of 0.1 kWh, so most readings change nothing and nothing is written
            if (history.lastOrNull() == today) return@withLock history
            (history.filterNot { it.date == today.date } + today).sortedBy { it.date }.takeLast(MAX_HISTORY_DAYS).also {
                dataStoreUseCase.setPreference(PreferenceKey.InverterHistory, json.encodeToString(it))
                historyCache = it
            }
        }
        recordSoc(snapshot.batterySoc)
        recordHour(today)
        backupHistory(updated)
    }

    /**
     * Merges the cloud copy of a signed-in user into the local history (once for each user) and writes back what the
     * cloud misses, so the statistics survive a reinstall or a new phone. Does nothing when signed out or offline.
     */
    suspend fun restoreHistory() {
        val (userId, token) = (authUseCase.requireSession() as? ResultState.Success)?.data ?: return
        if (restoredFor == userId) return
        val remote = (historyBackup.load(userId, token) as? ResultState.Success)?.data ?: return
        val remoteToday = (historyBackup.loadToday(userId, token) as? ResultState.Success)?.data ?: return
        val today = today().toString()
        val (merged, mergedToday) = historyLock.withLock {
            val local = loadHistory()
            val days = mergeHistory(local, remote).also {
                if (it != local) dataStoreUseCase.setPreference(PreferenceKey.InverterHistory, json.encodeToString(it))
                historyCache = it
            }
            // only the copy of the current day is of use, an older one is replaced on the next write
            val localHourly = loadHourly(today)
            val hourly = mergeHourly(localHourly, remoteToday.hourly?.takeIf { it.date == today })
            if (hourly != null && hourly != localHourly) {
                hourlyCache = hourly
                dataStoreUseCase.setPreference(PreferenceKey.InverterHourlyHistory, json.encodeToString(hourly))
            }
            val localSoc = loadSoc(today)
            val soc = mergeSoc(localSoc, remoteToday.soc?.takeIf { it.date == today })
            if (soc != null && soc != localSoc) {
                socCache = soc
                dataStoreUseCase.setPreference(PreferenceKey.InverterSocHistory, json.encodeToString(soc))
            }
            days to TodayTrace(hourly, soc)
        }
        restoredFor = userId
        if (merged == remote) {
            lastBackedUp = merged
        } else if (historyBackup.save(userId, token, merged) is ResultState.Success) {
            lastBackupMs = Clock.System.now().toEpochMilliseconds()
            lastBackedUp = merged
        }
        if (mergedToday == remoteToday) {
            lastBackedUpToday = mergedToday
        } else if (mergedToday.isNotEmpty() && historyBackup.saveToday(userId, token, mergedToday) is ResultState.Success) {
            lastBackedUpToday = mergedToday
        }
    }

    private fun TodayTrace.isNotEmpty() = hourly != null || soc != null

    /** The decoded readings of the hours of [date], read from the store once; the caller holds [historyLock]. */
    private suspend fun loadHourly(date: String): HourlyDay? =
        (hourlyCache ?: decodeHourlyDay(dataStoreUseCase.getPreference(PreferenceKey.InverterHourlyHistory).first()))
            ?.also { hourlyCache = it }?.takeIf { it.date == date }

    private suspend fun loadSoc(date: String): SocDay? =
        (socCache ?: decodeSocDay(dataStoreUseCase.getPreference(PreferenceKey.InverterSocHistory).first()))
            ?.also { socCache = it }?.takeIf { it.date == date }

    /** Both are of the same day; an hour known to one side only is taken, for a known hour the larger counters win. */
    private fun mergeHourly(local: HourlyDay?, remote: HourlyDay?): HourlyDay? {
        if (local == null || remote == null) return local ?: remote
        return HourlyDay(
            local.date,
            List(HOURS_IN_DAY) { hour ->
                val l = local.hours.getOrNull(hour)
                val r = remote.hours.getOrNull(hour)
                when {
                    l == null -> r
                    r == null -> l
                    r.pv + r.load > l.pv + l.load -> r
                    else -> l
                }
            },
        )
    }

    private fun mergeSoc(local: SocDay?, remote: SocDay?): SocDay? {
        if (local == null || remote == null) return local ?: remote
        return SocDay(
            local.date,
            List(SOC_SLOTS) { slot -> local.slots.getOrNull(slot)?.takeIf { it >= 0 } ?: remote.slots.getOrNull(slot) ?: NO_SOC },
        )
    }

    /** The decoded history, read from the store once; the caller holds [historyLock]. */
    private suspend fun loadHistory(): List<DailyEnergy> =
        historyCache ?: decodeHistory(dataStoreUseCase.getPreference(PreferenceKey.InverterHistory).first()).also { historyCache = it }

    private suspend fun backupHistory(history: List<DailyEnergy>) {
        val now = Clock.System.now().toEpochMilliseconds()
        if (now - lastBackupMs < BACKUP_INTERVAL_MS) return
        val date = today().toString()
        val trace = historyLock.withLock { TodayTrace(loadHourly(date), loadSoc(date)) }
        // nothing new since the last copy, the requests are saved
        if (history == lastBackedUp && trace == lastBackedUpToday) {
            lastBackupMs = now
            return
        }
        restoreHistory()
        val (userId, token) = (authUseCase.requireSession() as? ResultState.Success)?.data ?: return
        // writing before the merge would replace a longer cloud history with the short local one
        if (restoredFor != userId) return
        if (history != lastBackedUp && historyBackup.save(userId, token, history) is ResultState.Success) lastBackedUp = history
        if (trace != lastBackedUpToday && trace.isNotEmpty() && historyBackup.saveToday(userId, token, trace) is ResultState.Success) {
            lastBackedUpToday = trace
        }
        lastBackupMs = now
    }

    /** For each date the entry with the larger generation wins: the totals of a day only grow. */
    private fun mergeHistory(local: List<DailyEnergy>, remote: List<DailyEnergy>): List<DailyEnergy> =
        (local + remote).groupBy { it.date }
            .map { (_, days) -> days.maxBy { it.pvKwh + it.loadKwh } }
            .sortedBy { it.date }
            .takeLast(MAX_HISTORY_DAYS)

    private suspend fun recordSoc(soc: Int) {
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        val date = now.date.toString()
        val slot = (now.hour / (HOURS_IN_DAY / SOC_SLOTS)).coerceIn(0, SOC_SLOTS - 1)
        historyLock.withLock {
            val current = loadSoc(date)
            if (current?.slots?.getOrNull(slot) == soc) return@withLock
            val slots = (current?.slots ?: List(SOC_SLOTS) { NO_SOC }).toMutableList()
            slots[slot] = soc
            val updated = SocDay(date, slots)
            socCache = updated
            dataStoreUseCase.setPreference(PreferenceKey.InverterSocHistory, json.encodeToString(updated))
        }
    }

    /** Keeps the last reading of the daily counters in each hour of today; the energy of an hour is the difference of two readings. */
    private suspend fun recordHour(reading: DailyEnergy) {
        val now = now()
        val date = now.date.toString()
        val hour = now.hour.coerceIn(0, HOURS_IN_DAY - 1)
        val value = HourReading(reading.pvKwh, reading.loadKwh, reading.importKwh)
        historyLock.withLock {
            val current = loadHourly(date)
            if (current?.hours?.getOrNull(hour) == value) return@withLock
            val hours = (current?.hours ?: List(HOURS_IN_DAY) { null }).toMutableList()
            hours[hour] = value
            val updated = HourlyDay(date, hours)
            hourlyCache = updated
            dataStoreUseCase.setPreference(PreferenceKey.InverterHourlyHistory, json.encodeToString(updated))
        }
    }

    private fun decodeHourlyDay(raw: String?): HourlyDay? =
        if (raw.isNullOrBlank()) null else runCatching { json.decodeFromString<HourlyDay>(raw) }.getOrNull()

    /**
     * The energy between two readings is shared evenly by the hours between them: the app reads the inverter only while
     * it is open, so there are gaps. The counters start from zero at midnight, which is the reading before the first one.
     */
    private fun hourlyBuckets(day: HourlyDay, lastHour: Int): List<EnergyBucket> {
        val generation = DoubleArray(lastHour + 1)
        val consumption = DoubleArray(lastHour + 1)
        val import = DoubleArray(lastHour + 1)
        var previousHour = -1
        var previous = HourReading(0.0, 0.0, 0.0)
        for (hour in 0..lastHour) {
            val reading = day.hours.getOrNull(hour) ?: continue
            val share = (hour - previousHour).toDouble()
            for (target in previousHour + 1..hour) {
                generation[target] = (reading.pv - previous.pv).coerceAtLeast(0.0) / share
                consumption[target] = (reading.load - previous.load).coerceAtLeast(0.0) / share
                import[target] = (reading.import - previous.import).coerceAtLeast(0.0) / share
            }
            previousHour = hour
            previous = reading
        }
        return (0..lastHour).map { hour ->
            EnergyBucket(hour.toString(), generation[hour], consumption[hour], import[hour])
        }
    }

    private fun decodeSocDay(raw: String?): SocDay? =
        if (raw.isNullOrBlank()) null else runCatching { json.decodeFromString<SocDay>(raw) }.getOrNull()

    private fun decodeHistory(raw: String?): List<DailyEnergy> =
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<DailyEnergy>>(raw) }.getOrDefault(emptyList())

    private fun now() = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())

    private fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

    private fun buildStats(
        period: StatsPeriod,
        history: List<DailyEnergy>,
        hourly: HourlyDay?,
        tariff: Double,
        now: LocalDateTime,
    ): EnergyStats {
        val today = now.date
        val byDate = history.associateBy { it.date }
        fun day(date: LocalDate) = byDate[date.toString()]
        fun bucket(label: String, days: List<DailyEnergy?>) = EnergyBucket(
            label = label,
            generationKwh = days.sumOf { it?.pvKwh ?: 0.0 },
            consumptionKwh = days.sumOf { it?.loadKwh ?: 0.0 },
            importKwh = days.sumOf { it?.importKwh ?: 0.0 },
        )

        val periodLabel: String
        val included: List<DailyEnergy>
        val buckets: List<EnergyBucket>
        when (period) {
            StatsPeriod.Day -> {
                periodLabel = "${two(today.day)}.${two(today.month.ordinal + 1)}"
                included = listOfNotNull(day(today))
                val hoursToday = hourly?.takeIf { it.date == today.toString() }
                buckets = if (hoursToday != null) hourlyBuckets(hoursToday, now.hour) else listOf(bucket(today.day.toString(), listOf(day(today))))
            }
            StatsPeriod.Week -> {
                val dates = (WEEK_DAYS - 1 downTo 0).map { today.minus(DatePeriod(days = it)) }
                periodLabel = "${dates.first().day}–${dates.last().day}.${two(today.month.ordinal + 1)}"
                included = dates.mapNotNull(::day)
                buckets = dates.map { bucket(it.day.toString(), listOf(day(it))) }
            }
            StatsPeriod.Month -> {
                val dates = (1..today.day).map { LocalDate(today.year, today.month, it) }
                periodLabel = "${two(today.month.ordinal + 1)}.${today.year}"
                included = dates.mapNotNull(::day)
                buckets = dates.chunked(MONTH_BUCKET_DAYS).map { chunk -> bucket(chunk.first().day.toString(), chunk.map(::day)) }
            }
            StatsPeriod.Year -> {
                val prefix = "${today.year}-"
                periodLabel = today.year.toString()
                included = history.filter { it.date.startsWith(prefix) }
                buckets = (1..MONTHS_IN_YEAR).map { month ->
                    bucket(month.toString(), history.filter { it.date.startsWith("$prefix${two(month)}-") })
                }
            }
        }
        val generation = included.sumOf { it.pvKwh }
        val export = included.sumOf { it.exportKwh }
        return EnergyStats(
            period = period,
            periodLabel = periodLabel,
            generationKwh = generation,
            consumptionKwh = included.sumOf { it.loadKwh },
            importKwh = included.sumOf { it.importKwh },
            exportKwh = export,
            savings = (generation - export).coerceAtLeast(0.0) * tariff,
            buckets = buckets,
        )
    }

    private fun two(value: Int) = value.toString().padStart(2, '0')


    companion object {
        const val SOC_SLOTS = 12
        const val VOLTAGE_WINDOW_MS = 30 * 60_000L
        private const val NO_SOC = -1
        private const val HOURS_IN_DAY = 24
        const val DEFAULT_TARIFF = 4.32
        private const val LOCAL_POLL_MS = 5_000L
        private const val LOCAL_RETRY_MS = 10_000L
        private const val CLOUD_POLL_MS = 120_000L
        private const val CLOUD_RETRY_MS = 60_000L
        private const val HISTORY_SAVE_INTERVAL_MS = 60_000L
        private const val BACKUP_INTERVAL_MS = 15 * 60_000L
        private const val MAX_HISTORY_DAYS = 400
        private const val WEEK_DAYS = 7
        private const val MONTH_BUCKET_DAYS = 5
        private const val MONTHS_IN_YEAR = 12
    }
}
