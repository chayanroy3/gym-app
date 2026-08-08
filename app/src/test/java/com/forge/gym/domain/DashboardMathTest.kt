package com.forge.gym.domain

import com.forge.gym.data.local.MemberEntity
import com.forge.gym.data.local.PaymentEntity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardMathTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.of(2026, 8, 8)

    @Test
    fun calculatesRevenueWindowsAndActiveMembers() {
        val members = listOf(
            MemberEntity(name = "One", age = 20, phone = "1", planName = "Monthly", active = true, joinedAt = epoch(2026, 8, 2)),
            MemberEntity(name = "Two", age = 21, phone = "2", planName = "Monthly", active = false, joinedAt = epoch(2026, 7, 2)),
        )
        val payments = listOf(
            PaymentEntity(memberName = "One", amountPaise = 150_000, medium = "UPI", paidAt = epoch(2026, 8, 8)),
            PaymentEntity(memberName = "Two", amountPaise = 400_000, medium = "Cash", paidAt = epoch(2026, 8, 1)),
            PaymentEntity(memberName = "Two", amountPaise = 900_000, medium = "Cash", paidAt = epoch(2026, 3, 1)),
            PaymentEntity(memberName = "Old", amountPaise = 900_000, medium = "Cash", paidAt = epoch(2025, 3, 1)),
        )

        val result = DashboardMath.calculate(members, payments, today, zone)

        assertEquals(150_000, result.todayRevenuePaise)
        assertEquals(550_000, result.monthRevenuePaise)
        assertEquals(1_450_000, result.yearRevenuePaise)
        assertEquals(1, result.totalActiveMembers)
        assertEquals(1, result.membersAddedThisMonth)
    }

    private fun epoch(year: Int, month: Int, day: Int): Long =
        LocalDateTime.of(year, month, day, 12, 0).atZone(zone).toInstant().toEpochMilli()
}

