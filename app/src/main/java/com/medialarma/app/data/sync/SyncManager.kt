package com.medialarma.app.data.sync

import com.medialarma.app.data.local.TokenStore
import com.medialarma.app.data.local.db.AppDatabase
import com.medialarma.app.data.local.db.MetaEntity
import com.medialarma.app.data.local.db.SyncState
import com.medialarma.app.data.mapper.toEntity
import com.medialarma.app.data.mapper.toEntityOrNull
import com.medialarma.app.data.mapper.toRequestDto
import com.medialarma.app.data.photo.PhotoFiles
import com.medialarma.app.data.remote.MediAlarmaApi
import com.medialarma.app.data.remote.dto.IntakeDto
import com.medialarma.app.data.remote.dto.MedicationDto
import com.medialarma.app.data.remote.dto.ScheduleDto
import com.medialarma.app.domain.model.Role
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException
import java.time.Instant

enum class SyncOutcome {
    /** Todo enviado y recibido. */
    SUCCESS,

    /** Falló la red, el servidor (5xx) o el límite de peticiones: conviene reintentar más tarde. */
    RETRY,

    /** No hay sesión: no hay nada que sincronizar. */
    SKIPPED
}

/**
 * Sincroniza la base local con la API en dos fases:
 *
 * 1. **Enviar** los cambios pendientes, en un orden que respeta las referencias: medicamentos nuevos o
 *    editados → fotos → horarios → tomas → medicamentos borrados (si se borraran antes, la API rechazaría sus tomas).
 *    Si la API rechaza un cambio de forma definitiva (4xx salvo 401/408/429), se descarta el cambio local y
 *    se vuelve a descargar ese recurso completo, para quedar igual que el servidor.
 * 2. **Recibir** lo que cambió desde la última vez (updatedSince = última sincronización − 5 s, como pide
 *    el contrato, con includeDeleted=true). Una fila con cambios locales pendientes no se sobrescribe.
 *
 * La "última sincronización" es el updatedAt más reciente que devolvió la API (reloj del servidor), así no
 * depende de que la hora del teléfono esté bien.
 *
 * Solo sincroniza las cuentas de paciente: el cuidador no tiene medicamentos propios (la API le respondería 403)
 * y consulta los datos de sus pacientes en línea.
 */
class SyncManager(
    private val api: MediAlarmaApi,
    private val database: AppDatabase,
    private val tokenStore: TokenStore,
    private val photos: PhotoFiles
) {
    private val medications = database.medicationDao()
    private val schedules = database.scheduleDao()
    private val intakes = database.intakeDao()
    private val meta = database.metaDao()
    private val mutex = Mutex()

    suspend fun sync(): SyncOutcome {
        if (tokenStore.refreshToken() == null || tokenStore.role.value != Role.PATIENT) return SyncOutcome.SKIPPED
        return mutex.withLock { syncLocked() }
    }

    private suspend fun syncLocked(): SyncOutcome {
        return try {
            pushMedications(deletes = false)
            pushPhotos()
            pushSchedules()
            pushIntakes()
            pushMedications(deletes = true)

            pullMedications()
            pullSchedules()
            pullIntakes()
            SyncOutcome.SUCCESS
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            SyncOutcome.RETRY
        } catch (e: HttpException) {
            SyncOutcome.RETRY
        }
    }

    // ---------------------------------------------------------------- envío

    private suspend fun pushMedications(deletes: Boolean) {
        for (m in medications.getPending()) {
            when (m.syncState) {
                SyncState.PENDING_CREATE -> if (!deletes) push(onRejected = { discardMedication(m.id) }) {
                    api.createMedication(m.toRequestDto())
                    medications.markSynced(m.id, SyncState.PENDING_CREATE)
                }
                SyncState.PENDING_UPDATE -> if (!deletes) push(onRejected = { discardMedication(m.id) }) {
                    api.updateMedication(m.id, m.toRequestDto())
                    medications.markSynced(m.id, SyncState.PENDING_UPDATE)
                }
                SyncState.PENDING_DELETE -> if (deletes) push(onRejected = { medications.deleteById(m.id) }) {
                    api.deleteMedication(m.id)
                    medications.deleteById(m.id)
                }
            }
        }
    }

    /** Fotos tomadas en el teléfono que aún no se suben (PUT /medications/{id}/photo). */
    private suspend fun pushPhotos() {
        for (id in withContext(Dispatchers.IO) { photos.pendingIds() }) {
            val medication = medications.getById(id)
            when {
                // El medicamento ya no existe o se va a borrar: la foto no sirve.
                medication == null || medication.syncState == SyncState.PENDING_DELETE -> photos.delete(id)
                // Aún no existe en la API (falló su envío): se intenta en la siguiente sincronización.
                medication.syncState == SyncState.PENDING_CREATE -> Unit
                else -> {
                    val bytes = withContext(Dispatchers.IO) { photos.read(id) }
                    if (bytes == null) {
                        photos.markUploaded(id)
                        continue
                    }
                    // Una foto rechazada (demasiado grande o formato inválido) se descarta: no se arregla reintentando.
                    push(onRejected = { photos.delete(id) }) {
                        val dto = api.uploadPhoto(id, bytes.toRequestBody(JPEG))
                        medications.setPhotoUpdatedAt(id, dto.photoUpdatedAt)
                        photos.markUploaded(id)
                    }
                }
            }
        }
    }

    private suspend fun pushSchedules() {
        for (s in schedules.getPending()) {
            when (s.syncState) {
                SyncState.PENDING_CREATE -> push(onRejected = { discardSchedule(s.id) }) {
                    api.createSchedule(s.toRequestDto())
                    schedules.markSynced(s.id, SyncState.PENDING_CREATE)
                }
                SyncState.PENDING_UPDATE -> push(onRejected = { discardSchedule(s.id) }) {
                    api.updateSchedule(s.id, s.toRequestDto())
                    schedules.markSynced(s.id, SyncState.PENDING_UPDATE)
                }
                SyncState.PENDING_DELETE -> push(onRejected = { schedules.deleteById(s.id) }) {
                    api.deleteSchedule(s.id)
                    schedules.deleteById(s.id)
                }
            }
        }
    }

    private suspend fun pushIntakes() {
        // Primero los borrados: liberan la ranura (medicamento + hora) para una toma nueva en ese mismo lugar.
        val pending = intakes.getPending().sortedBy { if (it.syncState == SyncState.PENDING_DELETE) 0 else 1 }
        for (i in pending) {
            when (i.syncState) {
                SyncState.PENDING_DELETE -> push(onRejected = { intakes.deleteById(i.id) }) {
                    api.deleteIntake(i.id)
                    intakes.deleteById(i.id)
                }
                SyncState.PENDING_CREATE -> push(onRejected = { discardIntake(i.id) }) {
                    api.createIntake(i.toRequestDto())
                    intakes.markSynced(i.id, SyncState.PENDING_CREATE)
                }
                SyncState.PENDING_UPDATE -> push(onRejected = { discardIntake(i.id) }) {
                    api.updateIntake(i.id, i.toRequestDto())
                    intakes.markSynced(i.id, SyncState.PENDING_UPDATE)
                }
            }
        }
    }

    /** Ejecuta [block]; si la API lo rechaza de forma definitiva, llama a [onRejected]. Lo demás se propaga. */
    private suspend fun push(onRejected: suspend () -> Unit, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: HttpException) {
            if (e.isPermanent()) onRejected() else throw e
        }
    }

    private fun HttpException.isPermanent(): Boolean =
        code() in 400..499 && code() != 401 && code() != 408 && code() != 429

    private suspend fun discardMedication(id: String) {
        medications.deleteById(id)
        forceFullPull(MEDICATIONS)
    }

    private suspend fun discardSchedule(id: String) {
        schedules.deleteById(id)
        forceFullPull(SCHEDULES)
    }

    private suspend fun discardIntake(id: String) {
        intakes.deleteById(id)
        forceFullPull(INTAKES) // por ejemplo, otra sesión ya registró esa toma (DUPLICATE_INTAKE)
    }

    private suspend fun forceFullPull(resource: String) = meta.delete(syncKey(resource))

    // ---------------------------------------------------------------- recepción

    private suspend fun pullMedications() = pull<MedicationDto>(
        resource = MEDICATIONS,
        fetch = { since, cursor ->
            api.getMedications(PAGE_SIZE, cursor, since, true).let { PageOf(it.items, it.nextCursor) }
        },
        updatedAtOf = { it.updatedAt },
        apply = { dto ->
            val local = medications.getById(dto.id)
            if (local == null || local.syncState == SyncState.SYNCED) {
                if (dto.deletedAt != null) {
                    medications.deleteById(dto.id)
                    schedules.deleteByMedication(dto.id)
                    photos.delete(dto.id)
                } else {
                    // Si la foto cambió en el servidor (otro teléfono), se borra la copia local para descargarla.
                    if (local?.photoUpdatedAt != dto.photoUpdatedAt) photos.dropCached(dto.id)
                    medications.upsert(dto.toEntity())
                }
            }
        }
    )

    private suspend fun pullSchedules() = pull<ScheduleDto>(
        resource = SCHEDULES,
        fetch = { since, cursor ->
            api.getSchedules(PAGE_SIZE, cursor, since, true).let { PageOf(it.items, it.nextCursor) }
        },
        updatedAtOf = { it.updatedAt },
        apply = { dto ->
            val local = schedules.getById(dto.id)
            if (local == null || local.syncState == SyncState.SYNCED) {
                // Un horario de un medicamento que ya no está en el teléfono no sirve para nada.
                val medicationExists = medications.getById(dto.medicationId)
                    ?.let { it.syncState != SyncState.PENDING_DELETE } ?: false
                if (dto.deletedAt != null || !medicationExists) {
                    schedules.deleteById(dto.id)
                } else {
                    schedules.upsert(dto.toEntity())
                }
            }
        }
    )

    private suspend fun pullIntakes() = pull<IntakeDto>(
        resource = INTAKES,
        fetch = { since, cursor ->
            api.getIntakes(PAGE_SIZE, cursor, since, true).let { PageOf(it.items, it.nextCursor) }
        },
        updatedAtOf = { it.updatedAt },
        apply = { dto ->
            val local = intakes.getById(dto.id)
            if (local == null || local.syncState == SyncState.SYNCED) {
                val entity = dto.toEntityOrNull()
                if (dto.deletedAt != null || entity == null) intakes.deleteById(dto.id) else intakes.upsert(entity)
            }
        }
    )

    private class PageOf<T>(val items: List<T>, val nextCursor: String?)

    private suspend fun <T> pull(
        resource: String,
        fetch: suspend (since: String?, cursor: String?) -> PageOf<T>,
        updatedAtOf: (T) -> String?,
        apply: suspend (T) -> Unit
    ) {
        val key = syncKey(resource)
        val last = meta.get(key)?.let { parseInstant(it) }
        val since = last?.minusSeconds(OVERLAP_SECONDS)?.toString()
        var newest = last
        var cursor: String? = null
        do {
            val page = fetch(since, cursor)
            for (item in page.items) {
                apply(item)
                val updatedAt = updatedAtOf(item)?.let { parseInstant(it) }
                if (updatedAt != null && (newest == null || updatedAt.isAfter(newest))) newest = updatedAt
            }
            cursor = page.nextCursor
        } while (cursor != null)
        newest?.let { meta.set(MetaEntity(key, it.toString())) }
    }

    private fun parseInstant(text: String): Instant? = runCatching { Instant.parse(text) }.getOrNull()

    private fun syncKey(resource: String) = "sync.$resource"

    private companion object {
        const val MEDICATIONS = "medications"
        const val SCHEDULES = "schedules"
        const val INTAKES = "intakes"
        const val PAGE_SIZE = 100
        val JPEG = "image/jpeg".toMediaType()
        /** El contrato pide pedir updatedSince con 5 s de traslape. */
        const val OVERLAP_SECONDS = 5L
    }
}
