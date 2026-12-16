package com.agrolens.agroanalytics.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/** Local device storage for demo accounts, favorites and the user's analysis history. */
class LocalStore(context: Context, accountScope: String = "guest") {
    // Favorites and history are separated per local profile on the same device.
    private val scopeId = MessageDigest.getInstance("SHA-256")
        .digest(accountScope.trim().lowercase().toByteArray())
        .take(8).joinToString("") { "%02x".format(it) }
    private val preferences = context.getSharedPreferences("agrolens_local_$scopeId", Context.MODE_PRIVATE)

    fun currentEmail(): String? = preferences.getString("current_email", null)

    fun register(email: String, password: String): Boolean {
        val normalized = email.trim().lowercase()
        if (!normalized.contains("@") || password.length < 6 || preferences.contains(userKey(normalized))) return false
        preferences.edit()
            .putString(userKey(normalized), sha256(password))
            .putString("current_email", normalized)
            .apply()
        return true
    }

    fun signIn(email: String, password: String): Boolean {
        val normalized = email.trim().lowercase()
        val stored = preferences.getString(userKey(normalized), null) ?: return false
        if (stored != sha256(password)) return false
        preferences.edit().putString("current_email", normalized).apply()
        return true
    }

    fun signOut() { preferences.edit().remove("current_email").apply() }

    fun favorites(): Set<String> = preferences.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()
    fun toggleFavorite(item: String) {
        val next = favorites().toMutableSet()
        if (!next.add(item)) next.remove(item)
        preferences.edit().putStringSet("favorites", next).apply()
    }

    fun history(): List<HistoryEntry> {
        val array = try { JSONArray(preferences.getString("history", "[]")) } catch (_: Exception) { JSONArray() }
        return (0 until array.length()).mapNotNull { index ->
            val obj = array.optJSONObject(index) ?: return@mapNotNull null
            HistoryEntry(
                item = obj.optString("item"), startYear = obj.optInt("start"), endYear = obj.optInt("end"),
                futureYears = obj.optInt("future"), window = obj.optInt("window", 5), timestamp = obj.optLong("timestamp")
            )
        }.sortedByDescending { it.timestamp }
    }

    fun addHistory(entry: HistoryEntry) {
        val all = (listOf(entry) + history()).distinctBy {
            "${it.item}:${it.startYear}:${it.endYear}:${it.futureYears}:${it.window}"
        }.take(30)
        val array = JSONArray()
        all.forEach { item ->
            array.put(JSONObject().apply {
                put("item", item.item); put("start", item.startYear); put("end", item.endYear)
                put("future", item.futureYears); put("window", item.window); put("timestamp", item.timestamp)
            })
        }
        preferences.edit().putString("history", array.toString()).apply()
    }

    private fun userKey(email: String) = "user_${sha256(email)}"
    private fun sha256(input: String): String = MessageDigest.getInstance("SHA-256")
        .digest(input.toByteArray()).joinToString("") { "%02x".format(it) }
}

data class HistoryEntry(
    val item: String,
    val startYear: Int,
    val endYear: Int,
    val futureYears: Int,
    val window: Int,
    val timestamp: Long
)
