package com.mainak.prefixblocker

import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class CallBlockerService : CallScreeningService() {

    private val historyLock = Any()

    override fun onScreenCall(callDetails: Call.Details) {
        val rawNumber = callDetails.handle?.schemeSpecificPart.orEmpty()
        val digits = rawNumber.filter { it.isDigit() }
        val normalizedNumber = normalizeIndianNumber(digits)

        val preferences = getSharedPreferences("blocker_settings", MODE_PRIVATE)
        val blockedPrefixes = (preferences.getStringSet("blocked_prefixes", emptySet()) ?: emptySet())
            .filter { it.isNotBlank() }

        val matchedPrefix = blockedPrefixes
        .filter { prefix ->
            normalizedNumber.startsWith(prefix) || digits.startsWith(prefix)
        }
        .maxByOrNull { it.length }
        val shouldBlock = matchedPrefix != null

        if (shouldBlock && matchedPrefix != null) {
            recordBlockedCall(preferences, normalizedNumber, matchedPrefix)
        }

        Log.d("CallBlockerService", "Incoming call received")
        Log.d("CallBlockerService", "Number: $normalizedNumber")
        Log.d("CallBlockerService", "Blocked: $shouldBlock")

        val response = CallResponse.Builder()
            .setDisallowCall(shouldBlock)
            .setRejectCall(shouldBlock)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()

        respondToCall(callDetails, response)
    }

    private fun normalizeIndianNumber(digits: String): String = when {
        digits.length == 12 && digits.startsWith("91") -> digits.substring(2)
        digits.length == 14 && digits.startsWith("0091") -> digits.substring(4)
        digits.length == 11 && digits.startsWith("0") -> digits.substring(1)
        else -> digits
    }

    private fun recordBlockedCall(
        preferences: android.content.SharedPreferences,
        number: String,
        prefix: String
    ) {
        synchronized(historyLock) {
            val raw = preferences.getString("blocked_call_history", "[]") ?: "[]"
            val oldHistory = try {
                JSONArray(raw)
            } catch (_: JSONException) {
                JSONArray()
            }

            val newHistory = JSONArray().apply {
                put(
                    JSONObject()
                        .put("number", number)
                        .put("prefix", prefix)
                        .put("timestamp", System.currentTimeMillis())
                )
                for (i in 0 until minOf(oldHistory.length(), 99)) {
                    val existing = oldHistory.optJSONObject(i)
                    if (existing != null) put(existing)
                }
            }

            val saved = preferences.edit()
            .putString("blocked_call_history", newHistory.toString())
            .commit()

        Log.d(
            "CallBlockerService",
            "History saved: $saved, records: ${newHistory.length()}"
        )
        }
    }
}