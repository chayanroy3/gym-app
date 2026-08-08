package com.forge.gym.data

import com.forge.gym.data.local.GymDao
import com.forge.gym.data.local.MemberEntity
import com.forge.gym.data.local.PaymentEntity
import com.forge.gym.data.local.AttendanceEntity
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class GymRepository(
    private val dao: GymDao,
    private val preferences: GymPreferences,
    private val supabase: SupabaseBackend,
) {
    val members: Flow<List<MemberEntity>> = dao.observeMembers()
    val payments: Flow<List<PaymentEntity>> = dao.observePayments()
    val attendance: Flow<List<AttendanceEntity>> = dao.observeAttendance()
    val settings: Flow<GymSettings> = preferences.settings

    suspend fun seedDemoDataIfEmpty() {
        if (dao.memberCount() == 0) {
            val now = System.currentTimeMillis()
            val day = 86_400_000L
            dao.insertMembers(
                listOf(
                    MemberEntity(name = "Aarav Mehta", age = 27, phone = "9876543210", planName = "Quarterly", joinedAt = now - day * 4, syncPending = false),
                    MemberEntity(name = "Diya Sharma", age = 24, phone = "9820012388", planName = "Monthly", joinedAt = now - day * 12, syncPending = false),
                    MemberEntity(name = "Kabir Singh", age = 31, phone = "9988776655", planName = "Annual", joinedAt = now - day * 41, syncPending = false),
                    MemberEntity(name = "Meera Nair", age = 29, phone = "9765432109", planName = "Quarterly", joinedAt = now - day * 63, syncPending = false),
                    MemberEntity(name = "Rohan Iyer", age = 35, phone = "9898989898", planName = "Monthly", joinedAt = now - day * 90, active = false, syncPending = false),
                    MemberEntity(name = "Zoya Khan", age = 26, phone = "9000011111", planName = "Monthly", joinedAt = now - day * 2, syncPending = false),
                ),
            )
        }
        if (dao.paymentCount() == 0) {
            val now = System.currentTimeMillis()
            val day = 86_400_000L
            dao.insertPayments(
                listOf(
                    PaymentEntity(memberName = "Aarav Mehta", amountPaise = 400_000, medium = "UPI", paidAt = now - 45 * 60_000, syncPending = false),
                    PaymentEntity(memberName = "Zoya Khan", amountPaise = 150_000, medium = "Cash", paidAt = now - 3 * 60 * 60_000, syncPending = false),
                    PaymentEntity(memberName = "Diya Sharma", amountPaise = 150_000, medium = "Card", paidAt = now - day, syncPending = false),
                    PaymentEntity(memberName = "Meera Nair", amountPaise = 400_000, medium = "UPI", paidAt = now - day * 2, syncPending = false),
                    PaymentEntity(memberName = "Kabir Singh", amountPaise = 1200_000, medium = "Bank", paidAt = now - day * 9, syncPending = false),
                    PaymentEntity(memberName = "Aarav Mehta", amountPaise = 400_000, medium = "UPI", paidAt = now - day * 34, syncPending = false),
                ),
            )
        }
        if (dao.attendanceCount() == 0) {
            val now = System.currentTimeMillis()
            val hour = 3_600_000L
            val day = 86_400_000L
            dao.insertAttendance(
                listOf(
                    AttendanceEntity(memberName = "Aarav Mehta", checkInAt = now - hour * 2, checkOutAt = null, syncPending = false),
                    AttendanceEntity(memberName = "Diya Sharma", checkInAt = now - hour * 4, checkOutAt = now - hour, syncPending = false),
                    AttendanceEntity(memberName = "Zoya Khan", checkInAt = now - hour * 3, checkOutAt = now - hour * 2, syncPending = false),
                    AttendanceEntity(memberName = "Meera Nair", checkInAt = now - day - hour * 4, checkOutAt = now - day - hour * 2, syncPending = false),
                ),
            )
        }
    }

    suspend fun addMember(name: String, age: Int, phone: String, plan: String) {
        val row = MemberEntity(remoteId = UUID.randomUUID().toString(), name = name.trim(), age = age, phone = phone.trim(), planName = plan)
        val id = dao.insertMember(row)
        syncMember(row.copy(id = id))
    }

    suspend fun addPayment(memberName: String, amountRupees: Long, medium: String) {
        val member = dao.memberByName(memberName.trim())
        val row = PaymentEntity(
                remoteId = UUID.randomUUID().toString(),
                memberId = member?.id,
                memberName = memberName.trim(),
                amountPaise = amountRupees * 100,
                medium = medium,
            )
        val id = dao.insertPayment(row)
        syncPayment(row.copy(id = id), member)
    }

    suspend fun saveReminder(value: String) = preferences.updateReminder(value)
    suspend fun savePlans(monthly: String, quarterly: String) = preferences.updatePlans(monthly, quarterly)
    suspend fun setDarkMode(enabled: Boolean) = preferences.updateDarkMode(enabled)

    suspend fun checkIn(member: MemberEntity) {
        val row = AttendanceEntity(
                remoteId = UUID.randomUUID().toString(),
                memberId = member.id,
                memberName = member.name,
                checkInAt = System.currentTimeMillis(),
                source = "MEMBER",
            )
        val id = dao.insertAttendance(row)
        syncAttendance(row.copy(id = id), member)
    }

    suspend fun checkOut(attendanceId: Long) {
        val time = System.currentTimeMillis()
        val row = dao.attendanceById(attendanceId)
        dao.closeAttendance(attendanceId, time)
        row?.remoteId?.let { remoteId -> runCatching { supabase.syncCheckOut(remoteId, time) } }
    }

    suspend fun ownerUpdateAttendance(id: Long, checkInAt: Long, checkOutAt: Long?, note: String) {
        dao.ownerUpdateAttendance(id, checkInAt, checkOutAt, note.trim())
        dao.attendanceById(id)?.let { row ->
            if (row.remoteId != null) {
                runCatching { supabase.syncOwnerAttendance(row.remoteId, checkInAt, checkOutAt, note.trim()) }
            } else {
                dao.memberById(row.memberId ?: -1)?.let { syncAttendance(row, it) }
            }
        }
    }

    suspend fun syncPending() {
        dao.pendingMembers().forEach { syncMember(it) }
        dao.pendingPayments().forEach { row -> syncPayment(row, row.memberId?.let { dao.memberById(it) } ?: dao.memberByName(row.memberName)) }
        dao.pendingAttendance().forEach { row ->
            val member = row.memberId?.let { dao.memberById(it) } ?: dao.memberByName(row.memberName)
            member?.let { syncAttendance(row, it) }
        }
    }

    suspend fun refreshFromCloud() {
        val snapshot = runCatching { supabase.fetchSnapshot() }.getOrNull() ?: return
        snapshot.members.forEach { cloud ->
            val existing = dao.memberByRemoteId(cloud.id)
            val row = MemberEntity(
                id = existing?.id ?: 0,
                remoteId = cloud.id,
                name = cloud.fullName,
                age = cloud.age ?: 18,
                phone = cloud.phone,
                whatsapp = cloud.whatsapp ?: cloud.phone,
                planName = cloud.planName,
                joinedAt = Instant.parse(cloud.joinedAt).toEpochMilli(),
                active = cloud.active,
                syncPending = false,
            )
            dao.insertMember(row)
        }
        snapshot.payments.forEach { cloud ->
            val existing = dao.paymentByRemoteId(cloud.id)
            val member = dao.memberByRemoteId(cloud.memberId)
            dao.insertPayment(
                PaymentEntity(
                    id = existing?.id ?: 0,
                    remoteId = cloud.id,
                    memberId = member?.id,
                    memberName = cloud.memberName,
                    amountPaise = cloud.amountPaise,
                    medium = cloud.medium,
                    paidAt = Instant.parse(cloud.paidAt).toEpochMilli(),
                    syncPending = false,
                ),
            )
        }
        snapshot.attendance.forEach { cloud ->
            val existing = dao.attendanceByRemoteId(cloud.id)
            val member = dao.memberByRemoteId(cloud.memberId)
            dao.insertAttendance(
                AttendanceEntity(
                    id = existing?.id ?: 0,
                    remoteId = cloud.id,
                    memberId = member?.id,
                    memberName = cloud.memberName,
                    checkInAt = Instant.parse(cloud.checkInAt).toEpochMilli(),
                    checkOutAt = cloud.checkOutAt?.let { Instant.parse(it).toEpochMilli() },
                    source = cloud.source.uppercase(),
                    note = cloud.modificationReason.orEmpty(),
                    modifiedByOwner = cloud.modifiedBy != null,
                    syncPending = false,
                ),
            )
        }
    }

    private suspend fun syncMember(row: MemberEntity): MemberEntity {
        if (!row.syncPending && row.remoteId != null) return row
        val remote = runCatching { supabase.syncMember(row) }.getOrNull()
        if (remote != null) dao.markMemberSynced(row.id, remote)
        return row.copy(remoteId = remote ?: row.remoteId, syncPending = remote == null)
    }

    private suspend fun syncPayment(row: PaymentEntity, localMember: MemberEntity?) {
        val member = localMember?.let { syncMember(it) } ?: return
        val remoteMember = member.remoteId ?: return
        val remote = runCatching { supabase.syncPayment(row, remoteMember) }.getOrNull()
        if (remote != null) dao.markPaymentSynced(row.id, remote)
    }

    private suspend fun syncAttendance(row: AttendanceEntity, localMember: MemberEntity) {
        val member = syncMember(localMember)
        val remoteMember = member.remoteId ?: return
        val remote = runCatching { supabase.syncAttendance(row, remoteMember) }.getOrNull()
        if (remote != null) dao.markAttendanceSynced(row.id, remote)
    }

    fun attendanceToday(sessions: List<AttendanceEntity>): List<AttendancePoint> {
        val zone = ZoneId.systemDefault()
        val today = java.time.LocalDate.now(zone)
        return (0..30).map { index ->
            val minutes = 7 * 60 + index * 30
            val instant = today.atTime(minutes / 60, minutes % 60).atZone(zone).toInstant().toEpochMilli()
            val count = sessions.count { row -> row.checkInAt <= instant && (row.checkOutAt == null || row.checkOutAt > instant) }
            AttendancePoint(minutes / 60, minutes % 60, count)
        }
    }

    fun monthlyRevenue(payments: List<PaymentEntity>): List<MonthlyRevenue> {
        val year = LocalDateTime.now(ZoneId.systemDefault()).year
        return (1..12).map { month ->
            val amount = payments.filter { row ->
                val paid = Instant.ofEpochMilli(row.paidAt).atZone(ZoneId.systemDefault())
                paid.year == year && paid.monthValue == month
            }.sumOf { it.amountPaise }
            MonthlyRevenue(year, month, amount)
        }
    }
}

data class AttendancePoint(val hour: Int, val minute: Int, val count: Int) {
    val label: String get() = "%d:%02d".format(hour, minute)
}

data class MonthlyRevenue(val year: Int, val month: Int, val amountPaise: Long)
