package com.chittrack.app

import com.chittrack.app.data.local.AuctionEntity
import com.chittrack.app.data.local.GroupEntity
import com.chittrack.app.data.local.MemberEntity
import com.chittrack.app.data.local.PaymentEntity
import com.chittrack.app.data.model.FinanceCalculator
import com.chittrack.app.util.Validators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChitTrackLogicTest {

    @Test
    fun poolAndSuggestedPayout_areAccurate() {
        val pool = FinanceCalculator.calculatePoolAmount(5000.0, 10)
        assertEquals(50000.0, pool, 0.001)
        assertEquals(44000.0, FinanceCalculator.calculateSuggestedPayout(pool, 6000.0), 0.001)
        assertEquals(0.0, FinanceCalculator.calculateSuggestedPayout(pool, 60000.0), 0.001)
    }

    @Test
    fun groupMonthTotals_ignoreReversedAndReversalEntries() {
        val payments = listOf(
            PaymentEntity(
                id = 1, groupId = 1, groupNameSnapshot = "G1", memberId = 1, memberNameSnapshot = "A",
                monthKey = "2026-12", amount = 2000.0, paymentDate = "2026-12-05",
                paymentMethod = "UPI", recordType = PaymentEntity.TYPE_PAYMENT, isReversed = false,
                activeSlotKey = "1|1|2026-12"
            ),
            PaymentEntity(
                id = 2, groupId = 1, groupNameSnapshot = "G1", memberId = 2, memberNameSnapshot = "B",
                monthKey = "2026-12", amount = 2000.0, paymentDate = "2026-12-05",
                paymentMethod = "Cash", recordType = PaymentEntity.TYPE_PAYMENT, isReversed = true,
                activeSlotKey = null
            ),
            PaymentEntity(
                id = 3, groupId = 1, groupNameSnapshot = "G1", memberId = 2, memberNameSnapshot = "B",
                monthKey = "2026-12", amount = -2000.0, paymentDate = "2026-12-06",
                paymentMethod = "Cash", recordType = PaymentEntity.TYPE_REVERSAL, reversesPaymentId = 2
            )
        )
        val totals = FinanceCalculator.calculateGroupMonthTotals(
            monthlyContribution = 2000.0,
            activeMemberCount = 3,
            activePaymentsForGroupMonth = payments
        )
        assertEquals(6000.0, totals.expectedAmount, 0.001)
        assertEquals(2000.0, totals.collectedAmount, 0.001)
        assertEquals(4000.0, totals.pendingAmount, 0.001)
        assertEquals(1, totals.paidCount)
        assertEquals(2, totals.pendingCount)
    }

    @Test
    fun upcomingTurns_excludeActiveAuctionsOnly() {
        val auctions = listOf(
            AuctionEntity(
                id = 1, groupId = 1, groupNameSnapshot = "G1", turnNumber = 1,
                auctionDate = "2026-10-10", winningMemberId = 1, winningMemberNameSnapshot = "A",
                auctionAmount = 3000.0, payoutAmount = 47000.0, isReversed = false, activeTurnKey = "1|1"
            ),
            AuctionEntity(
                id = 2, groupId = 1, groupNameSnapshot = "G1", turnNumber = 2,
                auctionDate = "2026-11-10", winningMemberId = 2, winningMemberNameSnapshot = "B",
                auctionAmount = 2000.0, payoutAmount = 48000.0, isReversed = true, activeTurnKey = null
            )
        )
        val upcoming = FinanceCalculator.calculateUpcomingTurnNumbers(4, auctions)
        assertEquals(listOf(2, 3, 4), upcoming)
    }

    @Test
    fun overdueCheck_worksForPastCurrentAndFutureMonths() {
        assertTrue(FinanceCalculator.isMonthOverdue("2026-11", "2026-12", 5))
        assertFalse(FinanceCalculator.isMonthOverdue("2026-12", "2026-12", 10))
        assertTrue(FinanceCalculator.isMonthOverdue("2026-12", "2026-12", 11))
        assertFalse(FinanceCalculator.isMonthOverdue("2027-01", "2026-12", 25))
    }

    @Test
    fun reminderMessage_matchesRequiredTemplate() {
        val msg = FinanceCalculator.buildReminderMessage("Arun", "5,000", "December 2026")
        assertEquals(
            "Hello Arun, your monthly chit contribution of ₹5,000 for December 2026 is pending. Please make the payment. Thank you.",
            msg
        )
    }

    @Test
    fun pendingForHistory_respectsFilters() {
        val groups = listOf(
            GroupEntity(id = 1, name = "Gold", totalMembers = 2, monthlyContribution = 3000.0, totalDurationMonths = 10, startDate = "2026-10-01"),
            GroupEntity(id = 2, name = "Silver", totalMembers = 2, monthlyContribution = 1000.0, totalDurationMonths = 10, startDate = "2026-10-01")
        )
        val members = listOf(
            MemberEntity(id = 10, groupId = 1, groupNameSnapshot = "Gold", name = "A", mobileNumber = "9876543210", address = "", joiningDate = "2026-10-01"),
            MemberEntity(id = 11, groupId = 1, groupNameSnapshot = "Gold", name = "B", mobileNumber = "9876543211", address = "", joiningDate = "2026-10-01"),
            MemberEntity(id = 12, groupId = 2, groupNameSnapshot = "Silver", name = "C", mobileNumber = "9876543212", address = "", joiningDate = "2026-10-01")
        )
        val payments = listOf(
            PaymentEntity(
                id = 1, groupId = 1, groupNameSnapshot = "Gold", memberId = 10, memberNameSnapshot = "A",
                monthKey = "2026-12", amount = 3000.0, paymentDate = "2026-12-02",
                paymentMethod = "UPI", activeSlotKey = "1|10|2026-12"
            )
        )
        assertEquals(4000.0, FinanceCalculator.calculatePendingForHistory(groups, members, payments, null, null, "2026-12", "2026-12"), 0.001)
        assertEquals(3000.0, FinanceCalculator.calculatePendingForHistory(groups, members, payments, 1L, null, "2026-12", "2026-12"), 0.001)
        assertEquals(0.0, FinanceCalculator.calculatePendingForHistory(groups, members, payments, 1L, 10L, "2026-12", "2026-12"), 0.001)
    }

    @Test
    fun validators_catchInvalidInputs() {
        assertTrue(Validators.isValidDate("2026-12-24"))
        assertFalse(Validators.isValidDate("2026-02-30"))
        assertFalse(Validators.isValidDate("24-12-2026"))

        assertTrue(Validators.isValidMonthKey("2026-12"))
        assertFalse(Validators.isValidMonthKey("2026-13"))

        assertTrue(Validators.isValidMobile("9876543210"))
        assertTrue(Validators.isValidMobile("+91 98765 43210"))
        assertFalse(Validators.isValidMobile("12345"))
        assertEquals("919876543210", Validators.formatWhatsAppNumber("9876543210"))

        assertNotNull(Validators.parsePositiveDouble("2,500.50"))
        assertNull(Validators.parsePositiveDouble("0"))
        assertNull(Validators.parsePositiveDouble("-100"))
        assertNotNull(Validators.parseNonNegativeDouble("0"))
        assertNull(Validators.parsePositiveInt("0"))
    }
}
