package com.forge.gym.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GymDao {
    @Query("SELECT * FROM members ORDER BY active DESC, name COLLATE NOCASE ASC")
    fun observeMembers(): Flow<List<MemberEntity>>

    @Query("SELECT * FROM payments ORDER BY paidAt DESC")
    fun observePayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM attendance ORDER BY checkInAt DESC")
    fun observeAttendance(): Flow<List<AttendanceEntity>>

    @Query("SELECT COUNT(*) FROM members")
    suspend fun memberCount(): Int

    @Query("SELECT COUNT(*) FROM payments")
    suspend fun paymentCount(): Int

    @Query("SELECT COUNT(*) FROM attendance")
    suspend fun attendanceCount(): Int

    @Query("SELECT * FROM members WHERE id = :id LIMIT 1")
    suspend fun memberById(id: Long): MemberEntity?

    @Query("SELECT * FROM members WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun memberByName(name: String): MemberEntity?

    @Query("SELECT * FROM members WHERE remoteId = :remoteId LIMIT 1")
    suspend fun memberByRemoteId(remoteId: String): MemberEntity?

    @Query("SELECT * FROM payments WHERE remoteId = :remoteId LIMIT 1")
    suspend fun paymentByRemoteId(remoteId: String): PaymentEntity?

    @Query("SELECT * FROM attendance WHERE remoteId = :remoteId LIMIT 1")
    suspend fun attendanceByRemoteId(remoteId: String): AttendanceEntity?

    @Query("SELECT * FROM attendance WHERE id = :id LIMIT 1")
    suspend fun attendanceById(id: Long): AttendanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: MemberEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(members: List<MemberEntity>)

    @Update
    suspend fun updateMember(member: MemberEntity)

    @Query("UPDATE members SET remoteId = :remoteId, syncPending = 0 WHERE id = :localId")
    suspend fun markMemberSynced(localId: Long, remoteId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<PaymentEntity>)

    @Query("UPDATE payments SET remoteId = :remoteId, syncPending = 0 WHERE id = :localId")
    suspend fun markPaymentSynced(localId: Long, remoteId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(row: AttendanceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(rows: List<AttendanceEntity>)

    @Query("UPDATE attendance SET remoteId = :remoteId, syncPending = 0 WHERE id = :localId")
    suspend fun markAttendanceSynced(localId: Long, remoteId: String)

    @Query("UPDATE attendance SET checkOutAt = :checkOutAt, updatedAt = :updatedAt, syncPending = 1 WHERE id = :id AND checkOutAt IS NULL")
    suspend fun closeAttendance(id: Long, checkOutAt: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE attendance SET checkInAt = :checkInAt, checkOutAt = :checkOutAt, note = :note, modifiedByOwner = 1, updatedAt = :updatedAt, syncPending = 1 WHERE id = :id")
    suspend fun ownerUpdateAttendance(id: Long, checkInAt: Long, checkOutAt: Long?, note: String, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT * FROM members WHERE syncPending = 1")
    suspend fun pendingMembers(): List<MemberEntity>

    @Query("SELECT * FROM payments WHERE syncPending = 1")
    suspend fun pendingPayments(): List<PaymentEntity>

    @Query("SELECT * FROM attendance WHERE syncPending = 1")
    suspend fun pendingAttendance(): List<AttendanceEntity>
}
