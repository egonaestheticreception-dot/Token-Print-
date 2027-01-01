package com.example.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class TokenPreferencesStore(context: Context) {

    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadShopName(): String = sp.getString(KEY_SHOP, "") ?: ""

    fun saveShopName(name: String) {
        sp.edit().putString(KEY_SHOP, name.trim()).apply()
    }

    fun loadNextToken(): Int = sp.getInt(KEY_NEXT, 1).coerceAtLeast(1)

    fun saveNextToken(next: Int) {
        sp.edit().putInt(KEY_NEXT, next.coerceAtLeast(1)).apply()
    }

    fun loadMaxToken(): Int = sp.getInt(KEY_MAX_TOKEN, DEFAULT_MAX_TOKEN).coerceIn(10, 9999)

    fun saveMaxToken(max: Int) {
        val clamped = max.coerceIn(10, 9999)
        val currentNext = loadNextToken()
        sp.edit()
            .putInt(KEY_MAX_TOKEN, clamped)
            .putInt(KEY_NEXT, if (currentNext > clamped) 1 else currentNext)
            .apply()
    }

    fun loadPrinterName(): String = sp.getString(KEY_PRINTER_NAME, "") ?: ""

    fun loadPrinterAddress(): String? = sp.getString(KEY_PRINTER_ADDRESS, null)

    fun savePrinter(name: String, address: String) {
        sp.edit()
            .putString(KEY_PRINTER_ADDRESS, address)
            .putString(KEY_PRINTER_NAME, name)
            .apply()
    }

    fun loadLastToken(): TokenRecord? {
        val token = sp.getInt(KEY_LAST_TOKEN, 0)
        if (token <= 0) return null
        return TokenRecord(
            tokenNumber = token,
            customerName = sp.getString(KEY_LAST_NAME, "") ?: "",
            customerPhone = sp.getString(KEY_LAST_PHONE, "") ?: "",
            formattedDate = sp.getString(KEY_LAST_DATE, "") ?: "",
            timestampMs = sp.getLong(KEY_LAST_TS, 0L)
        )
    }

    fun recordPrintedToken(record: TokenRecord, nextToken: Int) {
        val updatedHistory = buildList {
            add(record)
            addAll(loadHistory().take(MAX_HISTORY_ITEMS - 1))
        }
        sp.edit()
            .putInt(KEY_NEXT, nextToken.coerceAtLeast(1))
            .putInt(KEY_LAST_TOKEN, record.tokenNumber)
            .putString(KEY_LAST_NAME, record.customerName)
            .putString(KEY_LAST_PHONE, record.customerPhone)
            .putString(KEY_LAST_DATE, record.formattedDate)
            .putLong(KEY_LAST_TS, record.timestampMs)
            .putString(KEY_HISTORY, serializeHistory(updatedHistory))
            .apply()
    }

    fun loadHistory(): List<TokenRecord> {
        val raw = sp.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val tokenNumber = obj.optInt("t", 0)
                    if (tokenNumber <= 0) continue
                    add(
                        TokenRecord(
                            tokenNumber = tokenNumber,
                            customerName = obj.optString("n", ""),
                            customerPhone = obj.optString("p", ""),
                            formattedDate = obj.optString("d", ""),
                            timestampMs = obj.optLong("ts", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun clearHistory() {
        sp.edit().remove(KEY_HISTORY).apply()
    }

    private fun serializeHistory(items: List<TokenRecord>): String {
        val array = JSONArray()
        items.forEach { record ->
            val obj = JSONObject().apply {
                put("t", record.tokenNumber)
                put("n", record.customerName)
                put("p", record.customerPhone)
                put("d", record.formattedDate)
                put("ts", record.timestampMs)
            }
            array.put(obj)
        }
        return array.toString()
    }

    companion object {
        private const val PREFS_NAME = "data"
        private const val KEY_SHOP = "shop"
        private const val KEY_NEXT = "next"
        private const val KEY_MAX_TOKEN = "maxToken"
        private const val KEY_LAST_TOKEN = "lastToken"
        private const val KEY_LAST_NAME = "lastName"
        private const val KEY_LAST_PHONE = "lastPhone"
        private const val KEY_LAST_DATE = "lastDate"
        private const val KEY_LAST_TS = "lastTs"
        private const val KEY_PRINTER_ADDRESS = "printer"
        private const val KEY_PRINTER_NAME = "printerName"
        private const val KEY_HISTORY = "history"

        const val DEFAULT_MAX_TOKEN = 200
        private const val MAX_HISTORY_ITEMS = 100
    }
}
