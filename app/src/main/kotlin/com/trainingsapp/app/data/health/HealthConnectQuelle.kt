package com.trainingsapp.app.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.trainingsapp.app.domain.health.GesundheitsAbgleich
import com.trainingsapp.app.domain.health.GesundheitsDaten
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import javax.inject.Inject

class HealthConnectQuelle @Inject constructor(
    @ApplicationContext private val context: Context,
) : GesundheitsQuelle {

    override fun status(): GesundheitsStatus = when (HealthConnectClient.getSdkStatus(context)) {
        HealthConnectClient.SDK_AVAILABLE -> GesundheitsStatus.BEREIT
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> GesundheitsStatus.UPDATE_NOETIG
        else -> GesundheitsStatus.NICHT_VERFUEGBAR
    }

    override val benoetigteBerechtigungen: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
    )

    private val client get() = HealthConnectClient.getOrCreate(context)

    override suspend fun gewaehrteBerechtigungen(): Set<String> =
        client.permissionController.getGrantedPermissions()

    override suspend fun lese(tage: Int): GesundheitsDaten {
        val granted = gewaehrteBerechtigungen()
        val zone = ZoneId.systemDefault()
        val heute = LocalDate.now(zone)
        val von = heute.minusDays(tage.toLong())

        // Heute fehlt bewusst: ein halber Tag würde den Schnitt nach unten ziehen.
        val schritte = if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
            client.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(von.atStartOfDay(), heute.atStartOfDay()),
                    timeRangeSlicer = Period.ofDays(1),
                ),
            ).mapNotNull { gruppe ->
                gruppe.result[StepsRecord.COUNT_TOTAL]?.let { gruppe.startTime.toLocalDate() to it }
            }.toMap()
        } else {
            emptyMap()
        }

        val schlaf = if (HealthPermission.getReadPermission(SleepSessionRecord::class) in granted) {
            val sitzungen = client.readRecords(
                ReadRecordsRequest(
                    SleepSessionRecord::class,
                    TimeRangeFilter.between(von.atStartOfDay(zone).toInstant(), Instant.now()),
                    pageSize = 500,
                ),
            ).records
            GesundheitsAbgleich.schlafStunden(
                sitzungen.map { sitzung ->
                    // Eine Nacht gehört zu dem Tag, an dem man aufwacht.
                    val nacht = sitzung.endTime.atOffset(sitzung.endZoneOffset ?: zone.rules.getOffset(sitzung.endTime)).toLocalDate()
                    Triple(nacht, sitzung.metadata.dataOrigin.packageName, schlafMinuten(sitzung))
                },
            )
        } else {
            emptyMap()
        }

        val gewichte = if (HealthPermission.getReadPermission(WeightRecord::class) in granted) {
            client.readRecords(
                ReadRecordsRequest(
                    WeightRecord::class,
                    TimeRangeFilter.between(heute.minusDays(30).atStartOfDay(zone).toInstant(), Instant.now()),
                    pageSize = 500,
                ),
            ).records
                .sortedBy { it.time }
                .associate { messung ->
                    // sortiert → bei mehreren Messungen eines Tages gewinnt die letzte
                    messung.time.atOffset(messung.zoneOffset ?: zone.rules.getOffset(messung.time)).toLocalDate() to
                        messung.weight.inKilograms
                }
        } else {
            emptyMap()
        }

        return GesundheitsDaten(schritteProTag = schritte, schlafStundenProNacht = schlaf, gewichte = gewichte)
    }

    /** Schlafdauer ohne Wachphasen, soweit die Quelle Phasen liefert; sonst die ganze Sitzung. */
    private fun schlafMinuten(sitzung: SleepSessionRecord): Long {
        val gesamt = Duration.between(sitzung.startTime, sitzung.endTime).toMinutes()
        val wach = sitzung.stages
            .filter {
                it.stage == SleepSessionRecord.STAGE_TYPE_AWAKE ||
                    it.stage == SleepSessionRecord.STAGE_TYPE_OUT_OF_BED ||
                    it.stage == SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED
            }
            .sumOf { Duration.between(it.startTime, it.endTime).toMinutes() }
        return (gesamt - wach).coerceAtLeast(0)
    }
}
