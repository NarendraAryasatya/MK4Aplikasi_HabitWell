package com.raiyan.habbitwell_final_revisi

import android.content.Context
import java.util.Calendar
import kotlin.math.roundToInt

/**
 * Satu-satunya sumber data kebiasaan untuk semua halaman.
 * Data disimpan lokal lewat HabitDataSource (SharedPreferences).
 * Saat API/database siap, ganti dataSource dengan implementasi network.
 */
object HabitRepository {

    private val categories = listOf(
        Category(1, "Health"),
        Category(2, "Fitness"),
        Category(3, "Productivity"),
        Category(4, "Mindfulness"),
        Category(5, "Wellness"),
        Category(6, "Lifestyle")
    )

    private val habits = mutableListOf<Habit>()
    private val logs = mutableListOf<HabitLog>()
    private val reminders = mutableListOf<Reminder>()
    private var nextLogId = 1
    private var dataSource: HabitDataSource? = null
    private var loaded = false

    // Konstanta lama dipertahankan agar Home yang belum dimigrasi tidak rusak.
    const val UNLOCKED_BADGES = 8
    const val TOTAL_BADGES = 15
    const val NEXT_BADGE_NAME = "Consistency Champion"
    const val NEXT_BADGE_TARGET_DAYS = 30

    @Synchronized
    fun init(context: Context) {
        if (loaded) return
        val source = HabitStorage(context.applicationContext)
        dataSource = source
        if (source.isSeeded()) {
            habits.clear(); habits.addAll(source.loadHabits())
            logs.clear(); logs.addAll(source.loadLogs())
            reminders.clear(); reminders.addAll(source.loadReminders())
            nextLogId = (logs.maxOfOrNull { it.id } ?: 0) + 1
        } else {
            addSampleData()
            persistAll()
            source.markSeeded()
        }
        normalizeReminders()
        loaded = true
    }

    private fun normalizeReminders() {
        var changed = false
        habits.filter { it.isActive }.forEach { h ->
            if (reminders.none { it.habitId == h.id }) {
                val id = (reminders.maxOfOrNull { it.id } ?: 0) + 1
                reminders.add(Reminder(id, h.id, "08:00", true, h.activeDays))
                changed = true
            }
        }
        if (changed) persistReminders()
    }

    private fun ensureLoaded() {
        if (!loaded) {
            // Fallback aman untuk preview/test; data nyata harus lewat init(context).
            addSampleData()
            loaded = true
        }
    }

    private fun persistHabits() { dataSource?.saveHabits(habits) }
    private fun persistLogs() { dataSource?.saveLogs(logs) }
    private fun persistReminders() { dataSource?.saveReminders(reminders) }
    private fun persistAll() { persistHabits(); persistLogs(); persistReminders() }

    fun allCategories(): List<Category> = categories

    fun categoryName(categoryId: Int): String =
        categories.firstOrNull { it.id == categoryId }?.name.orEmpty()

    /** Semua kebiasaan aktif, untuk halaman My Habits. */
    fun allHabits(): List<Habit> { ensureLoaded(); return habits.filter { it.isActive } }

    fun allHabitsIncludingInactive(): List<Habit> { ensureLoaded(); return habits.toList() }

    /** Kebiasaan aktif yang dijadwalkan hari ini. */
    fun todayHabits(date: String = DateUtils.today()): List<Habit> {
        ensureLoaded()
        val day = DateUtils.dayOfWeek(date)
        return habits.filter { it.isActive && day in it.activeDays }
    }

    fun habitsScheduledOn(date: String): List<Habit> = todayHabits(date)

    /** Satu kebiasaan aktif, atau null jika sudah dihapus. */
    fun habit(habitId: Int): Habit? { ensureLoaded(); return habits.firstOrNull { it.id == habitId && it.isActive } }

    /** Semua catatan sebuah kebiasaan, yang terbaru lebih dulu. */
    fun logsOf(habitId: Int): List<HabitLog> {
        ensureLoaded()
        return logs.filter { it.habitId == habitId }
            .sortedWith(compareByDescending<HabitLog> { it.date }.thenByDescending { it.id })
    }

    fun allLogs(): List<HabitLog> { ensureLoaded(); return logs.toList() }

    /** Total capaian sebuah kebiasaan pada bulan ini. */
    fun monthTotal(habitId: Int, month: String = DateUtils.today().take(7)): Int {
        ensureLoaded()
        return logs.filter { it.habitId == habitId && it.date.startsWith(month) }.sumOf { it.amount }
    }

    /** Jam pengingat, atau null jika tidak ada pengingat aktif. */
    fun reminderTime(habitId: Int): String? {
        ensureLoaded()
        return reminders.firstOrNull { it.habitId == habitId && it.isActive }?.time
    }

    /** Pengingat sebuah kebiasaan, aktif maupun tidak. */
    fun reminder(habitId: Int): Reminder? { ensureLoaded(); return reminders.firstOrNull { it.habitId == habitId } }

    fun reminders(): List<Reminder> {
        ensureLoaded()
        return reminders.sortedWith(compareBy<Reminder> { it.time }.thenBy { it.habitId })
    }

    /** Total capaian sebuah kebiasaan pada satu tanggal. */
    fun amountOn(habitId: Int, date: String = DateUtils.today()): Int {
        ensureLoaded()
        return logs.filter { it.habitId == habitId && it.date == date }.sumOf { it.amount }
    }

    fun isCompleted(habit: Habit, date: String = DateUtils.today()): Boolean =
        amountOn(habit.id, date) >= habit.dailyTarget

    /** Persentase capaian sebuah kebiasaan, maksimal 100. */
    fun percentToday(habit: Habit): Int =
        percentOf(amountOn(habit.id), habit.dailyTarget).coerceAtMost(100)

    fun percentOn(habit: Habit, date: String): Int =
        percentOf(amountOn(habit.id, date), habit.dailyTarget).coerceAtMost(100)

    /** Persentase yang dibulatkan, misalnya 5 dari 8 menjadi 63. */
    fun percentOf(part: Int, total: Int): Int =
        if (total == 0) 0 else (part * 100f / total).roundToInt()

    /** Jumlah habit terjadwal yang selesai pada tanggal tertentu. */
    fun completedCountOn(date: String): Int = habitsScheduledOn(date).count { isCompleted(it, date) }

    fun scheduledCountOn(date: String): Int = habitsScheduledOn(date).size

    fun completionPercentOn(date: String): Int {
        val scheduled = habitsScheduledOn(date)
        if (scheduled.isEmpty()) return 0
        val done = scheduled.count { isCompleted(it, date) }
        return percentOf(done, scheduled.size)
    }

    fun totalCompletedLogs(): Int {
        ensureLoaded()
        return habits.filter { it.isActive }.sumOf { h ->
            logs.filter { it.habitId == h.id }.groupBy { it.date }.count { (_, e) -> e.sumOf { it.amount } >= h.dailyTarget }
        }
    }

    /** Menyimpan kebiasaan baru beserta pengingatnya. */
    fun addHabit(
        categoryId: Int,
        name: String,
        description: String,
        icon: String,
        dailyTarget: Int,
        unit: String,
        frequency: String,
        activeDays: Set<Int>,
        reminderTime: String?
    ) {
        ensureLoaded()
        val habitId = (habits.maxOfOrNull { it.id } ?: 0) + 1
        habits.add(
            Habit(habitId, categoryId, name, description, icon, dailyTarget, unit, frequency, activeDays, true, DateUtils.today())
        )
        if (reminderTime != null) addReminder(habitId, reminderTime, activeDays)
        persistAll()
    }

    /** Menyimpan perubahan pada kebiasaan yang sudah ada, beserta pengingatnya. */
    fun updateHabit(habit: Habit, reminderTime: String, reminderOn: Boolean) {
        ensureLoaded()
        val index = habits.indexOfFirst { it.id == habit.id }
        if (index < 0) return
        habits[index] = habit

        val reminderIndex = reminders.indexOfFirst { it.habitId == habit.id }
        if (reminderIndex >= 0) {
            reminders[reminderIndex] = reminders[reminderIndex].copy(
                time = reminderTime, isActive = reminderOn, days = habit.activeDays
            )
        } else if (reminderOn) {
            addReminder(habit.id, reminderTime, habit.activeDays)
        }
        persistAll()
    }

    fun saveReminder(habitId: Int, time: String, days: Set<Int>, sound: Boolean, vibration: Boolean, isActive: Boolean) {
        ensureLoaded()
        val index = reminders.indexOfFirst { it.habitId == habitId }
        if (index >= 0) {
            reminders[index] = reminders[index].copy(time = time, days = days, soundEnabled = sound, vibrationEnabled = vibration, isActive = isActive)
        } else {
            val id = (reminders.maxOfOrNull { it.id } ?: 0) + 1
            reminders.add(Reminder(id, habitId, time, isActive, days, sound, vibration))
        }
        persistReminders()
    }

    fun setReminderActive(habitId: Int, active: Boolean) {
        ensureLoaded()
        val index = reminders.indexOfFirst { it.habitId == habitId }
        if (index >= 0) {
            reminders[index] = reminders[index].copy(isActive = active)
            persistReminders()
        }
    }

    /** Tombol +1: menambah satu capaian hari ini, sampai target tercapai. */
    fun addProgress(habit: Habit) {
        ensureLoaded()
        if (!isCompleted(habit)) {
            addLog(habit.id, DateUtils.today(), DateUtils.currentTime(), 1)
            persistLogs()
        }
    }

    /** Tombol -1: mengurangi satu dari catatan terakhir hari ini. */
    fun removeProgress(habit: Habit) {
        ensureLoaded()
        val today = DateUtils.today()
        val index = logs.indexOfLast { it.habitId == habit.id && it.date == today }
        if (index < 0) return

        val log = logs[index]
        if (log.amount > 1) logs[index] = log.copy(amount = log.amount - 1) else logs.removeAt(index)
        persistLogs()
    }

    /** Menghapus kebiasaan beserta catatan dan pengingatnya. */
    fun deleteHabit(habitId: Int) {
        ensureLoaded()
        habits.removeAll { it.id == habitId }
        logs.removeAll { it.habitId == habitId }
        reminders.removeAll { it.habitId == habitId }
        persistAll()
    }

    /** Tombol centang: menyelesaikan target hari ini, atau membatalkannya. */
    fun toggleToday(habit: Habit) {
        ensureLoaded()
        val today = DateUtils.today()
        if (isCompleted(habit, today)) {
            while (isCompleted(habit, today)) {
                val last = logs.lastOrNull { it.habitId == habit.id && it.date == today } ?: break
                logs.remove(last)
            }
        } else {
            val remaining = habit.dailyTarget - amountOn(habit.id, today)
            if (remaining > 0) addLog(habit.id, today, DateUtils.currentTime(), remaining)
        }
        persistLogs()
    }

    /**
     * Jumlah hari berturut-turut dengan minimal satu kebiasaan selesai.
     * Hari ini yang belum selesai tidak memutus streak.
     */
    fun currentStreak(): Int {
        ensureLoaded()
        val doneDates = completedDates()
        var date = DateUtils.today()
        if (date !in doneDates) date = DateUtils.addDays(date, -1)
        var streak = 0
        while (date in doneDates) { streak++; date = DateUtils.addDays(date, -1) }
        return streak
    }

    /** Streak terpanjang yang pernah dicapai. */
    fun bestStreak(): Int {
        ensureLoaded()
        val doneDates = completedDates()
        var best = 0
        doneDates.forEach { start ->
            if (DateUtils.addDays(start, -1) !in doneDates) {
                var length = 0
                var date = start
                while (date in doneDates) { length++; date = DateUtils.addDays(date, 1) }
                best = maxOf(best, length)
            }
        }
        return best
    }

    fun currentStreak(habit: Habit): Int {
        ensureLoaded()
        val doneDates = completedDates(habit)
        val first = doneDates.minOrNull() ?: return 0
        var date = DateUtils.today()
        if (date !in doneDates) date = DateUtils.addDays(date, -1)
        var streak = 0
        while (date >= first) {
            if (date in doneDates) streak++
            else if (DateUtils.dayOfWeek(date) in habit.activeDays) break
            date = DateUtils.addDays(date, -1)
        }
        return streak
    }

    fun bestStreak(habit: Habit): Int {
        ensureLoaded()
        val doneDates = completedDates(habit)
        var date = doneDates.minOrNull() ?: return 0
        val last = doneDates.maxOrNull() ?: return 0
        var best = 0; var length = 0
        while (date <= last) {
            if (date in doneDates) { length++; best = maxOf(best, length) }
            else if (DateUtils.dayOfWeek(date) in habit.activeDays) length = 0
            date = DateUtils.addDays(date, 1)
        }
        return best
    }

    private fun completedDates(habit: Habit): Set<String> {
        ensureLoaded()
        return logs.filter { it.habitId == habit.id }
            .groupBy { it.date }
            .filter { (_, entries) -> entries.sumOf { it.amount } >= habit.dailyTarget }
            .keys
    }

    private fun completedDates(): Set<String> {
        ensureLoaded()
        val targets = habits.associate { it.id to it.dailyTarget }
        return logs.groupBy { it.date to it.habitId }
            .filter { (key, entries) ->
                val target = targets[key.second] ?: return@filter false
                entries.sumOf { it.amount } >= target
            }
            .keys.map { it.first }.toSet()
    }

    private fun addReminder(habitId: Int, time: String, days: Set<Int> = (Calendar.SUNDAY..Calendar.SATURDAY).toSet()) {
        val reminderId = (reminders.maxOfOrNull { it.id } ?: 0) + 1
        reminders.add(Reminder(reminderId, habitId, time, true, days))
    }

    private fun addLog(habitId: Int, date: String, time: String, amount: Int) {
        logs.add(HabitLog(nextLogId++, habitId, date, time, amount))
    }

    private fun addSampleData() {
        habits.clear(); logs.clear(); reminders.clear(); nextLogId = 1
        val everyDay = (Calendar.SUNDAY..Calendar.SATURDAY).toSet()
        val created = DateUtils.today()

        fun add(id: Int, categoryId: Int, name: String, description: String, icon: String, target: Int, unit: String, reminder: String) {
            habits.add(Habit(id, categoryId, name, description, icon, target, unit, "Every Day", everyDay, true, created))
            reminders.add(Reminder(id, id, reminder, true, everyDay))
        }

        add(1, 1, "Drink Water", "Stay hydrated", "water", 8, "Glasses", "08:00")
        add(2, 2, "Morning Exercise", "Start the day active", "fitness", 30, "Mins", "07:00")
        add(3, 3, "Reading", "Atomic Habits", "book", 10, "Pages", "21:00")
        add(4, 4, "Meditation", "Calm headspace", "meditation", 15, "Mins", "12:30")
        add(5, 1, "Sleep Early", "Tracked at night", "sleep", 1, "Night", "22:30")
        // Mulai kosong agar achievement tidak langsung terbuka; user membuka lewat aksi nyata.
    }
}