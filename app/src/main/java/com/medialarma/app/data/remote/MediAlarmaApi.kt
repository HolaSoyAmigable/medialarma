package com.medialarma.app.data.remote

import com.medialarma.app.data.remote.dto.AdherenceDto
import com.medialarma.app.data.remote.dto.AuthResponseDto
import com.medialarma.app.data.remote.dto.ContactRequestDto
import com.medialarma.app.data.remote.dto.ContactResponseDto
import com.medialarma.app.data.remote.dto.DeviceRequestDto
import com.medialarma.app.data.remote.dto.LinkCodeDto
import com.medialarma.app.data.remote.dto.LinkPatientRequestDto
import com.medialarma.app.data.remote.dto.LinkedUserDto
import com.medialarma.app.data.remote.dto.PatientIntakeDto
import com.medialarma.app.data.remote.dto.IntakeDto
import com.medialarma.app.data.remote.dto.IntakePageDto
import com.medialarma.app.data.remote.dto.IntakeRequestDto
import com.medialarma.app.data.remote.dto.LoginRequestDto
import com.medialarma.app.data.remote.dto.LogoutRequestDto
import com.medialarma.app.data.remote.dto.MedicationDto
import com.medialarma.app.data.remote.dto.MedicationPageDto
import com.medialarma.app.data.remote.dto.MedicationRequestDto
import com.medialarma.app.data.remote.dto.RegisterRequestDto
import com.medialarma.app.data.remote.dto.ScheduleDto
import com.medialarma.app.data.remote.dto.SchedulePageDto
import com.medialarma.app.data.remote.dto.ScheduleRequestDto
import com.medialarma.app.data.remote.dto.UpdateProfileRequestDto
import com.medialarma.app.data.remote.dto.UserDto
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints de la API (base: .../api/v1/). En los listados, los parámetros null no se envían.
 * La sincronización pide updatedSince e includeDeleted=true para enterarse también de lo borrado.
 */
interface MediAlarmaApi {
    // ---- Autenticación ----
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequestDto): AuthResponseDto

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequestDto): AuthResponseDto

    @POST("auth/logout")
    suspend fun logout(@Body body: LogoutRequestDto)

    // ---- Perfil ----
    @GET("users/me")
    suspend fun getProfile(): UserDto

    @PUT("users/me")
    suspend fun updateProfile(@Body body: UpdateProfileRequestDto): UserDto

    @DELETE("users/me")
    suspend fun deleteAccount()

    // ---- Medicamentos ----
    @GET("medications")
    suspend fun getMedications(
        @Query("limit") limit: Int,
        @Query("cursor") cursor: String?,
        @Query("updatedSince") updatedSince: String? = null,
        @Query("includeDeleted") includeDeleted: Boolean? = null
    ): MedicationPageDto

    @POST("medications")
    suspend fun createMedication(@Body body: MedicationRequestDto): MedicationDto

    @GET("medications/{id}")
    suspend fun getMedication(@Path("id") id: String): MedicationDto

    @PUT("medications/{id}")
    suspend fun updateMedication(@Path("id") id: String, @Body body: MedicationRequestDto): MedicationDto

    @DELETE("medications/{id}")
    suspend fun deleteMedication(@Path("id") id: String)

    // ---- Horarios ----
    @GET("schedules")
    suspend fun getSchedules(
        @Query("limit") limit: Int,
        @Query("cursor") cursor: String?,
        @Query("updatedSince") updatedSince: String? = null,
        @Query("includeDeleted") includeDeleted: Boolean? = null
    ): SchedulePageDto

    @POST("schedules")
    suspend fun createSchedule(@Body body: ScheduleRequestDto): ScheduleDto

    @PUT("schedules/{id}")
    suspend fun updateSchedule(@Path("id") id: String, @Body body: ScheduleRequestDto): ScheduleDto

    @DELETE("schedules/{id}")
    suspend fun deleteSchedule(@Path("id") id: String)

    // ---- Tomas ----
    @GET("intakes")
    suspend fun getIntakes(
        @Query("limit") limit: Int,
        @Query("cursor") cursor: String?,
        @Query("updatedSince") updatedSince: String? = null,
        @Query("includeDeleted") includeDeleted: Boolean? = null
    ): IntakePageDto

    @POST("intakes")
    suspend fun createIntake(@Body body: IntakeRequestDto): IntakeDto

    @PUT("intakes/{id}")
    suspend fun updateIntake(@Path("id") id: String, @Body body: IntakeRequestDto): IntakeDto

    @DELETE("intakes/{id}")
    suspend fun deleteIntake(@Path("id") id: String)

    // ---- Estadísticas ----
    @GET("stats/adherence")
    suspend fun getAdherence(@Query("from") from: String, @Query("to") to: String): AdherenceDto

    // ---- Foto del medicamento (JPEG, máx. 2 MB) ----
    @PUT("medications/{id}/photo")
    suspend fun uploadPhoto(@Path("id") id: String, @Body body: RequestBody): MedicationDto

    @GET("medications/{id}/photo")
    suspend fun downloadPhoto(@Path("id") id: String): ResponseBody

    // ---- Vínculo paciente-cuidador (paciente) ----
    @POST("links/code")
    suspend fun createLinkCode(): LinkCodeDto

    @GET("links/caregivers")
    suspend fun getCaregivers(): List<LinkedUserDto>

    @DELETE("links/caregivers/{id}")
    suspend fun removeCaregiver(@Path("id") id: String)

    // ---- Cuidador ----
    @GET("caregiver/patients")
    suspend fun getPatients(): List<LinkedUserDto>

    @POST("caregiver/patients")
    suspend fun linkPatient(@Body body: LinkPatientRequestDto): LinkedUserDto

    @DELETE("caregiver/patients/{id}")
    suspend fun removePatient(@Path("id") id: String)

    @GET("caregiver/patients/{id}/adherence")
    suspend fun getPatientAdherence(
        @Path("id") id: String,
        @Query("from") from: String,
        @Query("to") to: String
    ): AdherenceDto

    @GET("caregiver/patients/{id}/intakes")
    suspend fun getPatientIntakes(
        @Path("id") id: String,
        @Query("from") from: String,
        @Query("to") to: String
    ): List<PatientIntakeDto>

    // ---- Dispositivos (notificaciones push) ----
    @POST("devices")
    suspend fun registerDevice(@Body body: DeviceRequestDto)

    @DELETE("devices/{token}")
    suspend fun unregisterDevice(@Path("token") token: String)

    // ---- Contacto (público) ----
    @POST("contact")
    suspend fun sendContact(@Body body: ContactRequestDto): ContactResponseDto
}
