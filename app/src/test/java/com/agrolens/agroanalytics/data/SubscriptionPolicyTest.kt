package com.agrolens.agroanalytics.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SubscriptionPolicyTest {
    @Test
    fun returnsDesktopConceptPrices() {
        assertEquals(8_990, SubscriptionPolicy.priceAmount("premium", "monthly"))
        assertEquals(89_900, SubscriptionPolicy.priceAmount("premium", "yearly"))
        assertEquals(25_000, SubscriptionPolicy.priceAmount("enterprise", "monthly"))
        assertEquals(250_000, SubscriptionPolicy.priceAmount("enterprise", "yearly"))
    }

    @Test
    fun renewalOfSameActivePlanExtendsExistingExpiry() {
        val now = 1_000_000L
        val existingExpiry = now + 5L * 24L * 60L * 60L * 1000L
        val result = SubscriptionPolicy.calculateExpiry("premium", "premium", existingExpiry, now, "monthly")
        assertEquals(existingExpiry + 30L * 24L * 60L * 60L * 1000L, result)
    }

    @Test
    fun planSwitchStartsNewPeriodAtCurrentTime() {
        val now = 1_000_000L
        val existingExpiry = now + 90L * 24L * 60L * 60L * 1000L
        val result = SubscriptionPolicy.calculateExpiry("premium", "enterprise", existingExpiry, now, "yearly")
        assertEquals(now + 365L * 24L * 60L * 60L * 1000L, result)
    }

    @Test
    fun expiredPlanRenewalStartsFromNow() {
        val now = 5_000_000L
        val result = SubscriptionPolicy.calculateExpiry("free", "premium", now - 1000L, now, "monthly")
        assertEquals(now + 30L * 24L * 60L * 60L * 1000L, result)
    }

    @Test
    fun rejectsUnknownPlansAndCycles() {
        assertNull(SubscriptionPolicy.priceAmount("unknown", "monthly"))
        assertNull(SubscriptionPolicy.calculateExpiry("free", "free", 0L, 100L, "monthly"))
        assertNull(SubscriptionPolicy.calculateExpiry("free", "premium", 0L, 100L, "weekly"))
    }
}
