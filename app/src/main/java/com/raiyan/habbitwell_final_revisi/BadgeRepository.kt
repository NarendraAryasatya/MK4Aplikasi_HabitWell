package com.raiyan.habbitwell_final_revisi

data class BadgeDef(
    val id: Int,
    val title: String,
    val description: String,
    val category: String,
    val icon: String,
    val progress: (HabitRepository) -> Int,
    val target: Int
)

data class BadgeStatus(
    val def: BadgeDef,
    val progress: Int,
    val unlocked: Boolean
)

object BadgeRepository {
    private val defs = listOf(
        BadgeDef(1, "First Step", "Completed your first habit", "Daily Habits", "foot", { r -> r.totalCompletedLogs().coerceAtMost(1) }, 1),
        BadgeDef(2, "3-Day Streak", "Maintained 3 consecutive days", "Consistency", "flame", { r -> r.bestStreak().coerceAtMost(3) }, 3),
        BadgeDef(3, "7-Day Streak", "7 Days on fire with laurel wreath", "Consistency", "flame", { r -> r.bestStreak().coerceAtMost(7) }, 7),
        BadgeDef(4, "Hydration Hero", "Logged 8 glasses for 5 days", "Health & Wellness", "water", { r -> hydrationDays(r).coerceAtMost(5) }, 5),
        BadgeDef(5, "Mindful Master", "10 mindful breathing sessions", "Health & Wellness", "mind", { r -> mindfulSessions(r).coerceAtMost(10) }, 10),
        BadgeDef(6, "Perfect Day", "100% habits completed in one day", "Daily Habits", "star", { r -> perfectDays(r).coerceAtMost(1) }, 1),
        BadgeDef(7, "Deep Focus", "Completed 4 deep work blocks", "Productivity", "focus", { r -> productivityCompletions(r).coerceAtMost(4) }, 4),
        BadgeDef(8, "Weekend Warrior", "Completed habits on Saturday & Sunday", "Special", "shield", { r -> weekendWarrior(r).coerceAtMost(2) }, 2),
        BadgeDef(9, "30 Day Champion", "Maintain a 30 day streak", "Consistency", "trophy", { r -> r.bestStreak().coerceAtMost(30) }, 30),
        BadgeDef(10, "Early Bird", "Complete morning habits 5 days", "Daily Habits", "sun", { r -> morningDays(r).coerceAtMost(5) }, 5),
        BadgeDef(11, "Wellness Guru", "Complete wellness habits 10 times", "Health & Wellness", "heart", { r -> categoryCompletions(r, setOf(1,5)).coerceAtMost(10) }, 10),
        BadgeDef(12, "Productivity Pro", "Complete productivity habits 10 times", "Productivity", "bolt", { r -> categoryCompletions(r, setOf(3)).coerceAtMost(10) }, 10),
        BadgeDef(13, "Habit Collector", "Create 6 active habits", "Special", "grid", { r -> r.allHabits().size.coerceAtMost(6) }, 6),
        BadgeDef(14, "Consistency King", "Reach 14 day streak", "Consistency", "crown", { r -> r.bestStreak().coerceAtMost(14) }, 14),
        BadgeDef(15, "All Rounder", "Complete habits in 4 categories", "Special", "medal", { r -> categoriesCompleted(r).coerceAtMost(4) }, 4),
    )

    fun all(): List<BadgeStatus> = defs.map { d ->
        val p = d.progress(HabitRepository)
        BadgeStatus(d, p, p >= d.target)
    }

    fun unlockedCount(): Int = all().count { it.unlocked }
    fun total(): Int = defs.size
    fun nextLocked(): BadgeStatus? = all().firstOrNull { !it.unlocked }

    private fun hydrationDays(r: HabitRepository): Int {
        val water = r.allHabitsIncludingInactive().firstOrNull { it.icon == "water" } ?: return 0
        return r.logsOf(water.id).groupBy { it.date }.count { (_, e) -> e.sumOf { it.amount } >= water.dailyTarget }
    }

    private fun mindfulSessions(r: HabitRepository): Int {
        val ids = r.allHabitsIncludingInactive().filter { it.categoryId == 4 }.map { it.id }.toSet()
        return r.allLogs().filter { it.habitId in ids }.sumOf { it.amount }
    }

    private fun perfectDays(r: HabitRepository): Int {
        val dates = r.allLogs().map { it.date }.distinct()
        return dates.count { d ->
            val s = r.habitsScheduledOn(d)
            s.isNotEmpty() && s.all { r.isCompleted(it, d) }
        }
    }

    private fun productivityCompletions(r: HabitRepository): Int = categoryCompletions(r, setOf(3))

    private fun categoryCompletions(r: HabitRepository, cats: Set<Int>): Int {
        val ids = r.allHabitsIncludingInactive().filter { it.categoryId in cats }.map { it.id }.toSet()
        return r.allHabitsIncludingInactive().filter { it.id in ids }.sumOf { h ->
            r.logsOf(h.id).groupBy { it.date }.count { (_, e) -> e.sumOf { it.amount } >= h.dailyTarget }
        }
    }

    private fun weekendWarrior(r: HabitRepository): Int {
        val dates = r.allLogs().map { it.date }.distinct()
        val sat = dates.any { DateUtils.dayOfWeek(it) == java.util.Calendar.SATURDAY && dayHasCompletion(r, it) }
        val sun = dates.any { DateUtils.dayOfWeek(it) == java.util.Calendar.SUNDAY && dayHasCompletion(r, it) }
        return (if (sat) 1 else 0) + (if (sun) 1 else 0)
    }

    private fun morningDays(r: HabitRepository): Int {
        val morningIds = r.allHabitsIncludingInactive().filter { (r.reminderTime(it.id) ?: "99:99") < "12:00" }.map { it.id }.toSet()
        return r.allLogs().filter { it.habitId in morningIds }.groupBy { it.date }.count { (d, _) ->
            r.allHabitsIncludingInactive().filter { it.id in morningIds && DateUtils.dayOfWeek(d) in it.activeDays }.any { r.isCompleted(it, d) }
        }
    }

    private fun categoriesCompleted(r: HabitRepository): Int {
        // Hanya hitung kategori yang benar-benar pernah diselesaikan (ada log selesai)
        return r.allHabitsIncludingInactive().map { it.categoryId }.distinct().count { cat ->
            r.allHabitsIncludingInactive().filter { it.categoryId == cat }.any { h ->
                r.logsOf(h.id).groupBy { it.date }.any { (_, e) -> e.sumOf { it.amount } >= h.dailyTarget }
            }
        }
    }

    private fun dayHasCompletion(r: HabitRepository, date: String): Boolean {
        val s = r.habitsScheduledOn(date)
        return s.any { r.isCompleted(it, date) }
    }
}
