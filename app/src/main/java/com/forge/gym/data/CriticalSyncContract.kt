package com.forge.gym.data

import com.forge.gym.data.local.MemberEntity
import com.forge.gym.data.local.PaymentEntity
import com.forge.gym.data.local.AttendanceEntity

/**
 * Boundary for Supabase. The UI and local database do not depend on a network SDK.
 * A production implementation should push only pending critical rows and mark them
 * synced after an idempotent upsert succeeds.
 */
interface CriticalSyncContract {
    val isConfigured: Boolean
    suspend fun signIn(ownerId: String, password: String): Result<Unit>
    suspend fun signInWithGoogle(idToken: String): Result<Unit>
    suspend fun pushMembers(rows: List<MemberEntity>): Result<Unit>
    suspend fun pushPayments(rows: List<PaymentEntity>): Result<Unit>
    suspend fun pushAttendance(rows: List<AttendanceEntity>): Result<Unit>
}

object OfflineCriticalSync : CriticalSyncContract {
    override val isConfigured = false
    override suspend fun signIn(ownerId: String, password: String) = Result.success(Unit)
    override suspend fun signInWithGoogle(idToken: String) = Result.success(Unit)
    override suspend fun pushMembers(rows: List<MemberEntity>) = Result.success(Unit)
    override suspend fun pushPayments(rows: List<PaymentEntity>) = Result.success(Unit)
    override suspend fun pushAttendance(rows: List<AttendanceEntity>) = Result.success(Unit)
}
