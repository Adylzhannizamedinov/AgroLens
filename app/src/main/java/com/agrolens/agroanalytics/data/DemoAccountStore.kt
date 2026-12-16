package com.agrolens.agroanalytics.data

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Coursework-only account, subscription and admin simulator.
 * All records live on this Android installation. This is intentionally NOT a remote backend.
 * Simulated purchases never collect card data and never charge money.
 */
class DemoAccountStore(context: Context) {
    private val prefs = context.getSharedPreferences("agrolens_coursework_demo", Context.MODE_PRIVATE)

    init { ensureDemoAdmin() }

    fun currentEmail(): String? = prefs.getString("current_email", null)
    fun currentUser(): DemoUser? = currentEmail()?.let(::getUser)
    fun getUser(email: String): DemoUser? = findUser(email)?.let { it.copy(plan = effectivePlan(it)) }

    fun register(email: String, password: String): Boolean {
        val normalized = email.trim().lowercase(Locale.ROOT)
        if (!normalized.contains("@") || password.length < 6 || findUser(normalized) != null) return false
        val user = DemoUser(
            email = normalized,
            passwordHash = hashPassword(password),
            role = "USER",
            active = true,
            plan = "free",
            createdAt = System.currentTimeMillis(),
            subscriptionExpiresAt = 0L,
            analysesThisMonth = 0,
            usageMonth = currentMonth()
        )
        saveUsers(users() + user)
        prefs.edit().putString("current_email", normalized).apply()
        log("Регистрация", normalized, "Создан локальный учебный аккаунт")
        return true
    }

    fun signIn(email: String, password: String): Boolean {
        val normalized = email.trim().lowercase(Locale.ROOT)
        val user = findUser(normalized) ?: return false
        if (!user.active || !verifyPassword(password, user.passwordHash)) return false
        prefs.edit().putString("current_email", normalized).apply()
        log("Вход", normalized, "Выполнен вход в учебный аккаунт")
        return true
    }

    fun signOut() { prefs.edit().remove("current_email").apply() }

    fun users(): List<DemoUser> {
        val array = try { JSONArray(prefs.getString("accounts", "[]")) } catch (_: Exception) { JSONArray() }
        return (0 until array.length()).mapNotNull { index ->
            val obj = array.optJSONObject(index) ?: return@mapNotNull null
            DemoUser(
                email = obj.optString("email"),
                passwordHash = obj.optString("passwordHash"),
                role = obj.optString("role", "USER"),
                active = obj.optBoolean("active", true),
                plan = obj.optString("plan", "free"),
                createdAt = obj.optLong("createdAt"),
                subscriptionExpiresAt = obj.optLong("subscriptionExpiresAt"),
                analysesThisMonth = obj.optInt("analysesThisMonth"),
                usageMonth = obj.optString("usageMonth", currentMonth())
            )
        }.filter { it.email.isNotBlank() }.map { it.copy(plan = effectivePlan(it)) }.sortedByDescending { it.createdAt }
    }

    fun purchases(): List<DemoPurchase> {
        val array = try { JSONArray(prefs.getString("purchases", "[]")) } catch (_: Exception) { JSONArray() }
        return (0 until array.length()).mapNotNull { index ->
            val obj = array.optJSONObject(index) ?: return@mapNotNull null
            DemoPurchase(
                id = obj.optString("id"), email = obj.optString("email"), plan = obj.optString("plan"),
                cycle = obj.optString("cycle"), amount = obj.optInt("amount"), createdAt = obj.optLong("createdAt"),
                status = obj.optString("status", "SIMULATED")
            )
        }.sortedByDescending { it.createdAt }
    }

    fun analyses(): List<DemoAnalysisRecord> {
        val array = try { JSONArray(prefs.getString("analyses", "[]")) } catch (_: Exception) { JSONArray() }
        return (0 until array.length()).mapNotNull { index ->
            val obj = array.optJSONObject(index) ?: return@mapNotNull null
            DemoAnalysisRecord(
                id = obj.optString("id"), email = obj.optString("email"), item = obj.optString("item"),
                startYear = obj.optInt("startYear"), endYear = obj.optInt("endYear"),
                observations = obj.optInt("observations"), mse = obj.optDouble("mse"), r2 = obj.optDouble("r2"),
                createdAt = obj.optLong("createdAt")
            )
        }.sortedByDescending { it.createdAt }
    }

    fun recordAnalysis(email: String, result: AnalysisResult) {
        val now = System.currentTimeMillis()
        val existing = analyses().toMutableList()
        val id = "AN-$now-${email.hashCode().toUInt().toString(16)}"
        existing += DemoAnalysisRecord(
            id = id, email = email, item = result.item, startYear = result.startYear, endYear = result.endYear,
            observations = result.stats.count, mse = result.mse, r2 = result.r2, createdAt = now
        )
        saveAnalyses(existing)
        log("Анализ выполнен", email, "${result.item}: ${result.startYear}–${result.endYear}; записано в журнал администратора")
    }

    fun deleteAnalysis(id: String): Boolean {
        val existing = analyses()
        if (existing.none { it.id == id }) return false
        saveAnalyses(existing.filterNot { it.id == id })
        log("Удаление записи анализа", id, "Администратор удалил запись из локального журнала анализов")
        return true
    }

    fun logs(): List<DemoAdminLog> {
        val array = try { JSONArray(prefs.getString("logs", "[]")) } catch (_: Exception) { JSONArray() }
        return (0 until array.length()).mapNotNull { index ->
            val obj = array.optJSONObject(index) ?: return@mapNotNull null
            DemoAdminLog(obj.optString("action"), obj.optString("target"), obj.optString("details"), obj.optLong("createdAt"))
        }.sortedByDescending { it.createdAt }
    }

    fun activateDemoPlan(email: String, plan: String, cycle: String): Boolean {
        if (plan !in setOf("premium", "enterprise") || cycle !in setOf("monthly", "yearly")) return false
        val amount = SubscriptionPolicy.priceAmount(plan, cycle) ?: return false
        val now = System.currentTimeMillis()
        val user = findUser(email) ?: return false
        if (!user.active) return false
        val expiresAt = SubscriptionPolicy.calculateExpiry(
            currentPlan = user.plan,
            selectedPlan = plan,
            currentExpiryMillis = user.subscriptionExpiresAt,
            nowMillis = now,
            cycle = cycle
        ) ?: return false
        updateUser(user.copy(plan = plan, subscriptionExpiresAt = expiresAt, analysesThisMonth = 0, usageMonth = currentMonth()))

        val purchaseId = "DEMO-${now.toString().takeLast(8)}"
        val list = purchases().toMutableList()
        list += DemoPurchase(purchaseId, email, plan, cycle, amount, now, "SIMULATED_NO_CHARGE")
        savePurchases(list)
        val action = if (user.plan == plan && user.subscriptionExpiresAt > now) "Продление" else "Активация"
        log("Демо-подписка: $action", email, "Тариф ${planLabel(plan)}; период ${if (cycle == "yearly") "12 месяцев" else "1 месяц"}; действует до ${expiresAt}; списание не выполнялось")
        return true
    }

    fun changePlanAsAdmin(email: String, plan: String): Boolean {
        if (plan !in setOf("free", "premium", "enterprise")) return false
        val user = findUser(email) ?: return false
        val expiry = if (plan == "free") 0L else System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L
        updateUser(user.copy(plan = plan, subscriptionExpiresAt = expiry, analysesThisMonth = 0, usageMonth = currentMonth()))
        log("Изменение тарифа администратором", email, "Установлен тариф ${planLabel(plan)}")
        return true
    }

    /** User-facing downgrade for the coursework demo. No refund or payment is processed. */
    fun switchOwnPlanToFree(email: String): Boolean {
        val user = findUser(email) ?: return false
        updateUser(user.copy(plan = "free", subscriptionExpiresAt = 0L, analysesThisMonth = 0, usageMonth = currentMonth()))
        log("Переход на Free", email, "Пользователь переключил учебный тариф на Free")
        return true
    }

    fun setUserActive(email: String, active: Boolean): Boolean {
        val user = findUser(email) ?: return false
        if (user.role == "ADMIN") return false
        updateUser(user.copy(active = active))
        log(if (active) "Разблокировка" else "Блокировка", email, "Статус аккаунта изменён администратором")
        return true
    }

    fun deleteUser(email: String): Boolean {
        val user = findUser(email) ?: return false
        if (user.role == "ADMIN" || email == currentEmail()) return false
        saveUsers(users().filterNot { it.email == email })
        saveAnalyses(analyses().filterNot { it.email.equals(email, ignoreCase = true) })
        log("Удаление пользователя", email, "Локальный учебный аккаунт и его записи анализов удалены")
        return true
    }

    fun canRunAnalysis(email: String): Boolean {
        val user = findUser(email) ?: return true // guest mode remains available for the offline demo
        if (user.role == "ADMIN") return true
        val normalized = normalizeUsage(user)
        return when (effectivePlan(normalized)) {
            "enterprise" -> true
            "premium" -> normalized.analysesThisMonth < 50
            else -> normalized.analysesThisMonth < 3
        }
    }

    fun incrementAnalysis(email: String) {
        val user = findUser(email) ?: return
        val normalized = normalizeUsage(user)
        updateUser(normalized.copy(analysesThisMonth = normalized.analysesThisMonth + 1))
    }

    fun usage(email: String): Pair<Int, Int> {
        val user = findUser(email) ?: return 0 to 3
        val normalized = normalizeUsage(user)
        val limit = when {
            user.role == "ADMIN" -> -1
            effectivePlan(normalized) == "enterprise" -> -1
            effectivePlan(normalized) == "premium" -> 50
            else -> 3
        }
        return normalized.analysesThisMonth to limit
    }

    fun totalSimulatedAmount(): Int = purchases().sumOf { it.amount }

    private fun ensureDemoAdmin() {
        val existing = users().firstOrNull { it.email == DEMO_ADMIN_EMAIL }
        if (existing == null) {
            val admin = DemoUser(DEMO_ADMIN_EMAIL, hashPassword(DEMO_ADMIN_PASSWORD), "ADMIN", true, "free", System.currentTimeMillis(), 0L, 0, currentMonth())
            saveUsers(users() + admin)
        }
    }

    private fun findUser(email: String): DemoUser? = users().firstOrNull { it.email.equals(email.trim(), true) }
    private fun effectivePlan(user: DemoUser): String =
        if (user.plan != "free" && user.subscriptionExpiresAt > 0 && user.subscriptionExpiresAt < System.currentTimeMillis()) "free" else user.plan

    private fun normalizeUsage(user: DemoUser): DemoUser =
        if (user.usageMonth != currentMonth()) user.copy(analysesThisMonth = 0, usageMonth = currentMonth()) else user.copy(plan = effectivePlan(user))

    private fun currentMonth(): String = SimpleDateFormat("yyyy-MM", Locale.ROOT).format(Date())

    private fun updateUser(updated: DemoUser) = saveUsers(users().map { if (it.email == updated.email) updated else it })

    private fun saveUsers(list: List<DemoUser>) {
        val array = JSONArray()
        list.forEach { user -> array.put(JSONObject().apply {
            put("email", user.email); put("passwordHash", user.passwordHash); put("role", user.role); put("active", user.active)
            put("plan", user.plan); put("createdAt", user.createdAt); put("subscriptionExpiresAt", user.subscriptionExpiresAt)
            put("analysesThisMonth", user.analysesThisMonth); put("usageMonth", user.usageMonth)
        }) }
        prefs.edit().putString("accounts", array.toString()).apply()
    }

    private fun saveAnalyses(list: List<DemoAnalysisRecord>) {
        val array = JSONArray()
        list.take(200).forEach { record -> array.put(JSONObject().apply {
            put("id", record.id); put("email", record.email); put("item", record.item)
            put("startYear", record.startYear); put("endYear", record.endYear); put("observations", record.observations)
            put("mse", record.mse); put("r2", record.r2); put("createdAt", record.createdAt)
        }) }
        prefs.edit().putString("analyses", array.toString()).apply()
    }

    private fun savePurchases(list: List<DemoPurchase>) {
        val array = JSONArray()
        list.take(100).forEach { purchase -> array.put(JSONObject().apply {
            put("id", purchase.id); put("email", purchase.email); put("plan", purchase.plan); put("cycle", purchase.cycle)
            put("amount", purchase.amount); put("createdAt", purchase.createdAt); put("status", purchase.status)
        }) }
        prefs.edit().putString("purchases", array.toString()).apply()
    }

    private fun log(action: String, target: String, details: String) {
        val array = JSONArray(prefs.getString("logs", "[]"))
        array.put(JSONObject().apply {
            put("action", action); put("target", target); put("details", details); put("createdAt", System.currentTimeMillis())
        })
        val trimmed = JSONArray()
        val start = (array.length() - 100).coerceAtLeast(0)
        for (i in start until array.length()) trimmed.put(array.getJSONObject(i))
        prefs.edit().putString("logs", trimmed.toString()).apply()
    }

    private fun hashPassword(password: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        val hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        return Base64.encodeToString(salt, Base64.NO_WRAP) + "." + Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    private fun verifyPassword(password: String, stored: String): Boolean {
        return try {
            val parts = stored.split('.')
            if (parts.size != 2) return false
            val salt = Base64.decode(parts[0], Base64.NO_WRAP)
            val expected = Base64.decode(parts[1], Base64.NO_WRAP)
            val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, expected.size * 8)
            val actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            spec.clearPassword()
            actual.contentEquals(expected)
        } catch (_: Exception) { false }
    }

    companion object {
        const val DEMO_ADMIN_EMAIL = "admin@agrolens.demo"
        const val DEMO_ADMIN_PASSWORD = "AgroLensAdmin2026!"
        fun planLabel(plan: String): String = when (plan) {
            "premium" -> "Premium"
            "enterprise" -> "Enterprise"
            else -> "Free"
        }
    }
}

data class DemoUser(
    val email: String,
    val passwordHash: String,
    val role: String,
    val active: Boolean,
    val plan: String,
    val createdAt: Long,
    val subscriptionExpiresAt: Long,
    val analysesThisMonth: Int,
    val usageMonth: String
) {
    val isAdmin: Boolean get() = role == "ADMIN"
}

data class DemoAnalysisRecord(
    val id: String,
    val email: String,
    val item: String,
    val startYear: Int,
    val endYear: Int,
    val observations: Int,
    val mse: Double,
    val r2: Double,
    val createdAt: Long
)

data class DemoPurchase(
    val id: String, val email: String, val plan: String, val cycle: String,
    val amount: Int, val createdAt: Long, val status: String
)

data class DemoAdminLog(val action: String, val target: String, val details: String, val createdAt: Long)
