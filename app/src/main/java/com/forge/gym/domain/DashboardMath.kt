package com.forge.gym.domain

import com.forge.gym.data.local.MemberEntity
import com.forge.gym.data.local.PaymentEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class DashboardMetrics(
    val todayRevenuePaise: Long,
    val monthRevenuePaise: Long,
    val yearRevenuePaise: Long,
    val totalActiveMembers: Int,
    val membersAddedThisMonth: Int,
)

object DashboardMath {
    fun calculate(
        members: List<MemberEntity>,
        payments: List<PaymentEntity>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): DashboardMetrics {
        fun date(epoch: Long) = Instant.ofEpochMilli(epoch).atZone(zoneId).toLocalDate()
        return DashboardMetrics(
            todayRevenuePaise = payments.filter { date(it.paidAt) == today }.sumOf { it.amountPaise },
            monthRevenuePaise = payments.filter {
                val paid = date(it.paidAt)
                paid.year == today.year && paid.month == today.month
            }.sumOf { it.amountPaise },
            yearRevenuePaise = payments.filter { date(it.paidAt).year == today.year }.sumOf { it.amountPaise },
            totalActiveMembers = members.count { it.active },
            membersAddedThisMonth = members.count {
                val joined = date(it.joinedAt)
                joined.year == today.year && joined.month == today.month
            },
        )
    }
}

