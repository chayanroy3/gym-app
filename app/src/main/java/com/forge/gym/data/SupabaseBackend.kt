package com.forge.gym.data

import android.content.Intent
import com.forge.gym.BuildConfig
import com.forge.gym.data.local.AttendanceEntity
import com.forge.gym.data.local.MemberEntity
import com.forge.gym.data.local.PaymentEntity
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.storage.Storage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import java.time.Instant

enum class CloudRole { Owner, Member }

@Serializable
private data class GymRoleRow(@SerialName("gym_id") val gymId: String, val role: String)

@Serializable
private data class CloudId(val id: String)

@Serializable
private data class CloudMember(
    val id: String,
    @SerialName("gym_id") val gymId: String,
    @SerialName("local_id") val localId: Long,
    @SerialName("full_name") val fullName: String,
    val age: Int,
    val phone: String,
    val whatsapp: String,
    @SerialName("plan_name") val planName: String,
    @SerialName("joined_at") val joinedAt: String,
    val active: Boolean,
    @SerialName("updated_at") val updatedAt: String = Instant.now().toString(),
)

@Serializable
internal data class CloudMemberRecord(
    val id: String,
    @SerialName("local_id") val localId: Long? = null,
    @SerialName("full_name") val fullName: String,
    val age: Int? = null,
    val phone: String,
    val whatsapp: String? = null,
    @SerialName("plan_name") val planName: String = "Monthly",
    @SerialName("joined_at") val joinedAt: String,
    val active: Boolean,
)

@Serializable
private data class CloudPayment(
    val id: String,
    @SerialName("gym_id") val gymId: String,
    @SerialName("member_id") val memberId: String,
    @SerialName("member_name") val memberName: String,
    @SerialName("local_id") val localId: Long,
    @SerialName("amount_paise") val amountPaise: Long,
    val medium: String,
    @SerialName("paid_at") val paidAt: String,
    @SerialName("updated_at") val updatedAt: String = Instant.now().toString(),
)

@Serializable
internal data class CloudPaymentRecord(
    val id: String,
    @SerialName("member_id") val memberId: String,
    @SerialName("member_name") val memberName: String,
    @SerialName("local_id") val localId: Long? = null,
    @SerialName("amount_paise") val amountPaise: Long,
    val medium: String,
    @SerialName("paid_at") val paidAt: String,
)

@Serializable
private data class CloudAttendance(
    val id: String,
    @SerialName("gym_id") val gymId: String,
    @SerialName("member_id") val memberId: String,
    @SerialName("member_name") val memberName: String,
    @SerialName("local_id") val localId: Long,
    @SerialName("check_in_at") val checkInAt: String,
    @SerialName("check_out_at") val checkOutAt: String?,
    val source: String,
    @SerialName("modification_reason") val modificationReason: String? = null,
)

@Serializable
internal data class CloudAttendanceRecord(
    val id: String,
    @SerialName("member_id") val memberId: String,
    @SerialName("member_name") val memberName: String,
    @SerialName("local_id") val localId: Long? = null,
    @SerialName("check_in_at") val checkInAt: String,
    @SerialName("check_out_at") val checkOutAt: String? = null,
    val source: String,
    @SerialName("modification_reason") val modificationReason: String? = null,
    @SerialName("modified_by") val modifiedBy: String? = null,
)

internal data class CloudSnapshot(
    val members: List<CloudMemberRecord>,
    val payments: List<CloudPaymentRecord>,
    val attendance: List<CloudAttendanceRecord>,
)

@Serializable
private data class AttendanceExitPatch(@SerialName("check_out_at") val checkOutAt: String)

@Serializable
private data class AttendanceOwnerPatch(
    @SerialName("check_in_at") val checkInAt: String,
    @SerialName("check_out_at") val checkOutAt: String?,
    @SerialName("modification_reason") val modificationReason: String,
)

class SupabaseBackend private constructor(val client: SupabaseClient?) {
    val isConfigured: Boolean get() = client != null

    val authenticated: Flow<Boolean> = client?.auth?.sessionStatus
        ?.map { it is SessionStatus.Authenticated }
        ?: flowOf(false)

    suspend fun signInWithPassword(login: String, password: String): Result<CloudRole> = runCatching {
        val activeClient = requireNotNull(client) { "Supabase is not configured" }
        val email = if ('@' in login) login.trim() else "${login.trim()}@owner.forgegym.app"
        activeClient.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        resolveRole()
    }

    suspend fun signInWithGoogle(): Result<Unit> = runCatching {
        requireNotNull(client) { "Supabase is not configured" }.auth.signInWith(Google)
    }

    suspend fun signOut() {
        client?.auth?.signOut()
    }

    fun handleDeepLink(intent: Intent) {
        client?.handleDeeplinks(intent)
    }

    suspend fun resolveRole(): CloudRole {
        val activeClient = requireNotNull(client) { "Supabase is not configured" }
        val userId = activeClient.auth.currentUserOrNull()?.id ?: error("No authenticated user")
        return when (currentGymRole(activeClient, userId).role) {
            "owner" -> CloudRole.Owner
            "member" -> CloudRole.Member
            else -> error("This account has not been assigned to a gym")
        }
    }

    suspend fun syncMember(member: MemberEntity): String? {
        val activeClient = client ?: return null
        val userId = activeClient.auth.currentUserOrNull()?.id ?: return null
        val gym = currentGymRole(activeClient, userId)
        if (gym.role != "owner") return null
        return activeClient.from("members").upsert(
            CloudMember(
                id = member.remoteId ?: error("Member cloud ID is missing"),
                gymId = gym.gymId,
                localId = member.id,
                fullName = member.name,
                age = member.age,
                phone = member.phone,
                whatsapp = member.whatsapp,
                planName = member.planName,
                joinedAt = Instant.ofEpochMilli(member.joinedAt).toString(),
                active = member.active,
            ),
        ) {
            onConflict = "id"
            select()
        }.decodeSingle<CloudId>().id
    }

    suspend fun syncPayment(payment: PaymentEntity, remoteMemberId: String): String? {
        val activeClient = client ?: return null
        val userId = activeClient.auth.currentUserOrNull()?.id ?: return null
        val gym = currentGymRole(activeClient, userId)
        if (gym.role != "owner") return null
        return activeClient.from("payments").upsert(
            CloudPayment(
                id = payment.remoteId ?: error("Payment cloud ID is missing"),
                gymId = gym.gymId,
                memberId = remoteMemberId,
                memberName = payment.memberName,
                localId = payment.id,
                amountPaise = payment.amountPaise,
                medium = payment.medium,
                paidAt = Instant.ofEpochMilli(payment.paidAt).toString(),
            ),
        ) {
            onConflict = "id"
            select()
        }.decodeSingle<CloudId>().id
    }

    suspend fun syncAttendance(row: AttendanceEntity, remoteMemberId: String): String? {
        val activeClient = client ?: return null
        val userId = activeClient.auth.currentUserOrNull()?.id ?: return null
        val gym = currentGymRole(activeClient, userId)
        return activeClient.from("attendance_sessions").upsert(
            CloudAttendance(
                id = row.remoteId ?: error("Attendance cloud ID is missing"),
                gymId = gym.gymId,
                memberId = remoteMemberId,
                memberName = row.memberName,
                localId = row.id,
                checkInAt = Instant.ofEpochMilli(row.checkInAt).toString(),
                checkOutAt = row.checkOutAt?.let { Instant.ofEpochMilli(it).toString() },
                source = row.source.lowercase(),
                modificationReason = row.note.takeIf(String::isNotBlank),
            ),
        ) {
            onConflict = "id"
            select()
        }.decodeSingle<CloudId>().id
    }

    suspend fun syncCheckOut(remoteId: String, checkOutAt: Long) {
        client?.from("attendance_sessions")?.update(
            AttendanceExitPatch(Instant.ofEpochMilli(checkOutAt).toString()),
        ) { filter { eq("id", remoteId) } }
    }

    suspend fun syncOwnerAttendance(remoteId: String, checkInAt: Long, checkOutAt: Long?, reason: String) {
        client?.from("attendance_sessions")?.update(
            AttendanceOwnerPatch(
                checkInAt = Instant.ofEpochMilli(checkInAt).toString(),
                checkOutAt = checkOutAt?.let { Instant.ofEpochMilli(it).toString() },
                modificationReason = reason,
            ),
        ) { filter { eq("id", remoteId) } }
    }

    internal suspend fun fetchSnapshot(): CloudSnapshot {
        val activeClient = requireNotNull(client) { "Supabase is not configured" }
        check(activeClient.auth.currentUserOrNull() != null) { "No authenticated user" }
        return CloudSnapshot(
            members = activeClient.from("members").select().decodeList(),
            payments = activeClient.from("payments").select().decodeList(),
            attendance = activeClient.from("attendance_sessions").select().decodeList(),
        )
    }

    suspend fun listenForDataChanges(onChange: suspend () -> Unit) {
        val activeClient = client ?: return
        if (activeClient.auth.currentUserOrNull() == null) return
        val channel = activeClient.channel("forge-gym-live")
        val memberChanges = channel.postgresChangeFlow<PostgresAction>("public") { table = "members" }
        val paymentChanges = channel.postgresChangeFlow<PostgresAction>("public") { table = "payments" }
        val attendanceChanges = channel.postgresChangeFlow<PostgresAction>("public") { table = "attendance_sessions" }
        channel.subscribe()
        merge(memberChanges, paymentChanges, attendanceChanges).collect { onChange() }
    }

    private suspend fun currentGymRole(activeClient: SupabaseClient, userId: String): GymRoleRow =
        activeClient.from("gym_users").select {
            filter { eq("user_id", userId) }
        }.decodeList<GymRoleRow>().firstOrNull()
            ?: error("This account has not been assigned to a gym")

    companion object {
        fun create(): SupabaseBackend {
            val url = BuildConfig.SUPABASE_URL.trim()
            val key = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
            if (url.isBlank() || key.isBlank()) return SupabaseBackend(null)
            return SupabaseBackend(
                createSupabaseClient(url, key) {
                    install(Auth) {
                        scheme = "forgegym"
                        host = "auth"
                    }
                    install(Postgrest)
                    install(Realtime)
                    install(Functions)
                    install(Storage)
                },
            )
        }
    }
}
