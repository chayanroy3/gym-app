package com.forge.gym.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "members")
data class MemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String? = null,
    val name: String,
    val age: Int,
    val phone: String,
    val whatsapp: String = phone,
    val planName: String,
    val joinedAt: Long = System.currentTimeMillis(),
    val active: Boolean = true,
    val syncPending: Boolean = true,
)

@Entity(tableName = "payments")
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String? = null,
    val memberId: Long? = null,
    val memberName: String,
    /** Stored as paise to avoid floating-point currency errors. */
    val amountPaise: Long,
    val medium: String,
    val paidAt: Long = System.currentTimeMillis(),
    val syncPending: Boolean = true,
)

@Entity(tableName = "attendance")
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String? = null,
    val memberId: Long? = null,
    val memberName: String,
    val checkInAt: Long,
    val checkOutAt: Long? = null,
    val source: String = "MEMBER",
    val note: String = "",
    val modifiedByOwner: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncPending: Boolean = true,
)
