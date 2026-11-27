package com.medialarma.app.data.mapper

import com.medialarma.app.data.local.db.ScheduleEntity
import com.medialarma.app.data.local.db.SyncState
import com.medialarma.app.data.remote.dto.ScheduleDto
import com.medialarma.app.data.remote.dto.ScheduleRequestDto
import com.medialarma.app.domain.model.Schedule
import com.medialarma.app.domain.schedule.DaysOfWeekCodec
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

fun LocalTime.toApiTime(): String = format(TIME_FORMAT)

/** Una hora mal guardada (no debería pasar) se lee como medianoche en lugar de cerrar la app. */
private fun parseTime(text: String): LocalTime = runCatching { LocalTime.parse(text) }.getOrDefault(LocalTime.MIDNIGHT)

fun ScheduleEntity.toDomain() = Schedule(
    id = id,
    medicationId = medicationId,
    time = parseTime(timeOfDay),
    days = DaysOfWeekCodec.fromStorage(daysOfWeek)
)

fun Schedule.toEntity(syncState: String) = ScheduleEntity(
    id = id,
    medicationId = medicationId,
    timeOfDay = time.toApiTime(),
    daysOfWeek = DaysOfWeekCodec.toStorage(days),
    syncState = syncState
)

fun ScheduleDto.toEntity() = ScheduleEntity(
    id = id,
    medicationId = medicationId,
    timeOfDay = timeOfDay,
    daysOfWeek = daysOfWeek.sorted().joinToString(","),
    syncState = SyncState.SYNCED
)

fun ScheduleEntity.toRequestDto() = ScheduleRequestDto(
    id = id,
    medicationId = medicationId,
    timeOfDay = timeOfDay,
    daysOfWeek = DaysOfWeekCodec.toIso(DaysOfWeekCodec.fromStorage(daysOfWeek))
)
