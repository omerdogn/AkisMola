package com.appventures.donotscroll.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore   // ← BUNU EKLE
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate

val Context.dataStore by preferencesDataStore(name = "donotscroll")

object Keys {
    val DAILY = intPreferencesKey("daily")
    val SESSION = intPreferencesKey("session")
    val BREAK = intPreferencesKey("break")
    val ENABLED = booleanPreferencesKey("enabled")
    val TARGETS = stringSetPreferencesKey("targets")
    val DATE = stringPreferencesKey("date")
    val USAGE = stringPreferencesKey("usage_json")

    // yeni
    val SCHEDULE = stringPreferencesKey("schedule_json")
    val LOCK_ENABLED = booleanPreferencesKey("lock_enabled")
    val PIN_HASH = stringPreferencesKey("pin_hash")
    val ONBOARD = booleanPreferencesKey("onboard")
}

class Prefs(private val ctx: Context) {

    // ---- Settings ----
    suspend fun saveSettings(s: LimitSettings) {
        ctx.dataStore.edit {
            it[Keys.DAILY] = s.dailyMinutes
            it[Keys.SESSION] = s.sessionMinutes
            it[Keys.BREAK] = s.breakMinutes
            it[Keys.ENABLED] = s.enabled
            it[Keys.TARGETS] = s.targets
            it[Keys.SCHEDULE] = scheduleToJson(s.schedule)
            it[Keys.LOCK_ENABLED] = s.lockEnabled
            if (s.pinHash != null) it[Keys.PIN_HASH] = s.pinHash else it.remove(Keys.PIN_HASH)
            it[Keys.ONBOARD] = s.onboardingAccepted
        }
    }

    fun settingsFlow() = ctx.dataStore.data.map {
        LimitSettings(
            dailyMinutes = it[Keys.DAILY] ?: 20,
            sessionMinutes = it[Keys.SESSION] ?: 10,
            breakMinutes = it[Keys.BREAK] ?: 5,
            enabled = it[Keys.ENABLED] ?: true,
            targets = it[Keys.TARGETS] ?: setOf("com.google.android.youtube","com.instagram.android"),
            schedule = it[Keys.SCHEDULE]?.let(::scheduleFromJson) ?: WeekSchedule(),
            lockEnabled = it[Keys.LOCK_ENABLED] ?: false,
            pinHash = it[Keys.PIN_HASH],
            onboardingAccepted = it[Keys.ONBOARD] ?: false
        )
    }

    // ---- Usage ----
    suspend fun writeUsage(date: String, usageJson: String) =
        ctx.dataStore.edit { it[Keys.DATE] = date; it[Keys.USAGE] = usageJson }

    fun usageFlow() = ctx.dataStore.data.map {
        val today = it[Keys.DATE] ?: LocalDate.now().toString()
        val json = it[Keys.USAGE] ?: "{}"
        today to json
    }

    // ---- Schedule (JSON ser/de) ----
    private fun scheduleToJson(s: WeekSchedule): String {
        val root = JSONObject().apply {
            put("enabled", s.enabled)
            val blocks = JSONObject()
            s.blocks.forEach { (day, list) ->
                val arr = JSONArray()
                list.forEach { tr ->
                    arr.put(JSONObject().put("start", tr.start).put("end", tr.end))
                }
                blocks.put(day.toString(), arr)
            }
            put("blocks", blocks)
        }
        return root.toString()
    }

    private fun scheduleFromJson(str: String): WeekSchedule {
        return try {
            val root = JSONObject(str)
            val enabled = root.optBoolean("enabled", false)
            val blocksObj = root.optJSONObject("blocks") ?: JSONObject()
            val map = mutableMapOf<Int, List<TimeRange>>()
            DayOfWeek.values().forEach { d ->
                val arr = blocksObj.optJSONArray(d.value.toString()) ?: JSONArray()
                val list = mutableListOf<TimeRange>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(TimeRange(o.optString("start","22:00"), o.optString("end","07:00")))
                }
                map[d.value] = if (list.isEmpty()) listOf(TimeRange()) else list
            }
            WeekSchedule(enabled, map)
        } catch (_: Throwable) {
            WeekSchedule()
        }
    }
}