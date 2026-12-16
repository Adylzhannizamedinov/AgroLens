package com.agrolens.agroanalytics.data

/** Pure subscription rules shared by the demo store, UI and unit tests. */
object SubscriptionPolicy {
    fun priceAmount(plan: String, cycle: String): Int? = when (plan to cycle) {
        "premium" to "monthly" -> 8_990
        "premium" to "yearly" -> 89_900
        "enterprise" to "monthly" -> 25_000
        "enterprise" to "yearly" -> 250_000
        else -> null
    }

    fun durationDays(cycle: String): Int? = when (cycle) {
        "monthly" -> 30
        "yearly" -> 365
        else -> null
    }

    /**
     * Renewing the same active plan appends time to its current expiry.
     * Switching plans or renewing an expired plan starts from now.
     */
    fun calculateExpiry(
        currentPlan: String,
        selectedPlan: String,
        currentExpiryMillis: Long,
        nowMillis: Long,
        cycle: String
    ): Long? {
        val days = durationDays(cycle) ?: return null
        if (selectedPlan !in setOf("premium", "enterprise")) return null
        val start = if (currentPlan == selectedPlan && currentExpiryMillis > nowMillis) {
            currentExpiryMillis
        } else {
            nowMillis
        }
        return start + days * 24L * 60L * 60L * 1000L
    }
}
