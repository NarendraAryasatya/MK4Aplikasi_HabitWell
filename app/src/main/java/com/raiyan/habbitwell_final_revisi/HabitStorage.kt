package com.raiyan.habbitwell_final_revisi

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

/**
 * Penyimpanan lokal sementara memakai SharedPreferences + JSON.
 * Saat database/API siap, implementasi HabitDataSource dapat diganti ke network.
 */
interface HabitDataSource {
    fun loadHabits(): MutableList<Habit>
    fun loadLogs(): MutableList<HabitLog>
    fun loadReminders(): MutableList<Reminder>
    fun saveHabits(habits: List<Habit>)
    fun saveLogs(logs: List<HabitLog>)
    fun saveReminders(reminders: List<Reminder>)
    fun isSeeded(): Boolean
    fun markSeeded()
}

class HabitStorage(context: Context) : HabitDataSource {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    override fun loadHabits(): MutableList<Habit> {
        val arr = JSONArray(prefs.getString(KEY_HABITS, "[]").orEmpty())
        return MutableList(arr.length()) { i -> arr.getJSONObject(i).toHabit() }
    }

    override fun loadLogs(): MutableList<HabitLog> {
        val arr = JSONArray(prefs.getString(KEY_LOGS, "[]").orEmpty())
        return MutableList(arr.length()) { i -> arr.getJSONObject(i).toLog() }
    }

    override fun loadReminders(): MutableList<Reminder> {
        val arr = JSONArray(prefs.getString(KEY_REMINDERS, "[]").orEmpty())
        return MutableList(arr.length()) { i -> arr.getJSONObject(i).toReminder() }
    }

    override fun saveHabits(habits: List<Habit>) {
        prefs.edit { putString(KEY_HABITS, JSONArray().putAll(habits.map { it.toJson() }).toString()) }
    }

    override fun saveLogs(logs: List<HabitLog>) {
        prefs.edit { putString(KEY_LOGS, JSONArray().putAll(logs.map { it.toJson() }).toString()) }
    }

    override fun saveReminders(reminders: List<Reminder>) {
        prefs.edit { putString(KEY_REMINDERS, JSONArray().putAll(reminders.map { it.toJson() }).toString()) }
    }

    override fun isSeeded(): Boolean = prefs.getBoolean(KEY_SEEDED, false)

    override fun markSeeded() {
        prefs.edit { putBoolean(KEY_SEEDED, true) }
    }

    private fun Habit.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("categoryId", categoryId)
        put("name", name)
        put("description", description)
        put("icon", icon)
        put("dailyTarget", dailyTarget)
        put("unit", unit)
        put("frequency", frequency)
        put("activeDays", JSONArray(activeDays.toList().sorted()))
        put("isActive", isActive)
        put("createdDate", createdDate)
    }

    private fun HabitLog.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("habitId", habitId)
        put("date", date)
        put("time", time)
        put("amount", amount)
    }

    private fun Reminder.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("habitId", habitId)
        put("time", time)
        put("isActive", isActive)
        put("days", JSONArray(days.toList().sorted()))
        put("soundEnabled", soundEnabled)
        put("vibrationEnabled", vibrationEnabled)
    }

    private fun JSONObject.toHabit(): Habit = Habit(
        id = optInt("id"),
        categoryId = optInt("categoryId"),
        name = optString("name"),
        description = optString("description"),
        icon = optString("icon"),
        dailyTarget = optInt("dailyTarget"),
        unit = optString("unit"),
        frequency = optString("frequency"),
        activeDays = optJSONArray("activeDays").toIntSet((1..7).toSet()),
        isActive = optBoolean("isActive", true),
        createdDate = optString("createdDate")
    )

    private fun JSONObject.toLog(): HabitLog = HabitLog(
        id = optInt("id"),
        habitId = optInt("habitId"),
        date = optString("date"),
        time = optString("time"),
        amount = optInt("amount")
    )

    private fun JSONObject.toReminder(): Reminder = Reminder(
        id = optInt("id"),
        habitId = optInt("habitId"),
        time = optString("time"),
        isActive = optBoolean("isActive", true),
        days = optJSONArray("days").toIntSet((1..7).toSet()),
        soundEnabled = optBoolean("soundEnabled", true),
        vibrationEnabled = optBoolean("vibrationEnabled", true)
    )

    private fun JSONArray?.toIntSet(default: Set<Int>): Set<Int> {
        if (this == null) return default
        return buildSet { for (i in 0 until length()) add(optInt(i)) }.ifEmpty { default }
    }

    private fun JSONArray.putAll(items: List<JSONObject>): JSONArray = apply {
        items.forEach { put(it) }
    }

    private companion object {
        const val PREF_NAME = "habitwell_data"
        const val KEY_HABITS = "habits"
        const val KEY_LOGS = "logs"
        const val KEY_REMINDERS = "reminders"
        const val KEY_SEEDED = "seeded"
    }
}
