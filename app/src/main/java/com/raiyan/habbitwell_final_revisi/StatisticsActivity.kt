package com.raiyan.habbitwell_final_revisi

import android.graphics.Typeface
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import com.google.android.material.progressindicator.LinearProgressIndicator
import java.util.Locale
import kotlin.math.roundToInt

class StatisticsActivity : MainTabActivity() {

    override val activeNavId = R.id.navStatistics

    private enum class Period { DAY, WEEK, MONTH, YEAR }
    private var period = Period.MONTH
    private var selectedDate: String? = null

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        setTabScreen(R.layout.activity_statistics, R.string.nav_statistics)

        val chips = mapOf(
            R.id.chipDay to Period.DAY,
            R.id.chipWeek to Period.WEEK,
            R.id.chipMonth to Period.MONTH,
            R.id.chipYear to Period.YEAR
        )
        chips.forEach { (id, p) ->
            findViewById<TextView>(id).setOnClickListener { period = p; render() }
        }
        render()
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        selectChips()
        val today = DateUtils.today()
        val habits = HabitRepository.allHabits()
        val completedTotal = HabitRepository.totalCompletedLogs()
        val completion = HabitRepository.completionPercentOn(today)
        val current = HabitRepository.currentStreak()
        val best = HabitRepository.bestStreak()

        findViewById<TextView>(R.id.tvMonthLabel).text = DateUtils.monthLabel(today)
        findViewById<TextView>(R.id.tvCompletionPercent).text = getString(R.string.percent_value, completion)
        findViewById<LinearProgressIndicator>(R.id.progressCompletion).setProgressCompat(completion, true)
        findViewById<TextView>(R.id.tvCompletedHabits).text = completedTotal.toString()
        findViewById<TextView>(R.id.tvCurrentStreak).text = "$current ${getString(R.string.stats_days)}"
        findViewById<TextView>(R.id.tvBestStreak).text = "$best ${getString(R.string.stats_days)}"

        renderChart(today)
        renderCalendar(today)
        renderCategories(habits, today)
        renderMonthlyRhythm(today)
        renderIndividual(habits)
        renderInsight(habits)
    }

    private fun selectChips() {
        mapOf(
            R.id.chipDay to Period.DAY, R.id.chipWeek to Period.WEEK,
            R.id.chipMonth to Period.MONTH, R.id.chipYear to Period.YEAR
        ).forEach { (id, p) ->
            val chip = findViewById<TextView>(id)
            chip.isSelected = p == period
            chip.setTypeface(chip.typeface, if (p == period) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    private fun renderChart(today: String) {
        val container = findViewById<LinearLayout>(R.id.chartContainer)
        container.removeAllViews()
        val dates = when (period) {
            Period.DAY -> (6 downTo 0).map { DateUtils.daysAgo(it) }
            Period.WEEK -> DateUtils.currentWeek()
            Period.MONTH -> {
                val days = DateUtils.monthDays(today)
                // show last 7 buckets of ~4-5 days? simpler: last 4 weeks
                val chunks = days.chunked(7)
                return renderBucketChart(container, chunks.mapIndexed { i, c -> "W${i + 1}" to c })
            }
            Period.YEAR -> {
                val y = today.take(4)
                return renderBucketChart(container, (1..12).map { m ->
                    val mm = String.format(Locale.US, "%02d", m)
                    val label = java.text.SimpleDateFormat("MMM", Locale.US).format(
                        java.text.SimpleDateFormat("yyyy-MM", Locale.US).parse("$y-$mm")!!
                    ).take(1)
                    label to daysInYearMonth(y, m)
                })
            }
        }

        val avg = if (dates.isEmpty()) 0f else dates.map { HabitRepository.completionPercentOn(it) }.average().toFloat() / 100f * HabitRepository.allHabits().size
        findViewById<TextView>(R.id.tvAvgPerDay).text = getString(R.string.stats_avg_per_day, String.format(Locale.US, "%.1f", avg))

        val inflater = LayoutInflater.from(this)
        val max = 100
        dates.forEachIndexed { index, date ->
            val pct = HabitRepository.completionPercentOn(date)
            val item = inflater.inflate(R.layout.item_stats_bar, container, false)
            val bar = item.findViewById<View>(R.id.barView)
            val label = item.findViewById<TextView>(R.id.tvBarLabel)
            val value = item.findViewById<TextView>(R.id.tvBarValue)
            val lp = bar.layoutParams
            lp.height = dp((pct.coerceAtLeast(6) * 110 / max).coerceAtLeast(8))
            bar.layoutParams = lp
            val active = date == today || (period == Period.WEEK && index == dates.lastIndex)
            bar.backgroundTintList = ContextCompat.getColorStateList(this, if (active) R.color.primary else R.color.stats_bar_light)
            label.text = when (period) {
                Period.DAY -> DateUtils.format(date, "EEE").take(1)
                Period.WEEK -> DateUtils.format(date, "EEE").take(1)
                else -> ""
            }
            label.setTextColor(ContextCompat.getColor(this, if (active) R.color.primary_dark else R.color.text_secondary))
            value.isVisible = active
            value.text = "$pct%"
            item.setOnClickListener { selectedDate = date; renderCalendar(today); showDateInfo(date) }
            container.addView(item)
        }
    }

    private fun renderBucketChart(container: LinearLayout, buckets: List<Pair<String, List<String>>>) {
        val avg = buckets.map { b -> b.second.map { HabitRepository.completionPercentOn(it) }.average() }.average()
        findViewById<TextView>(R.id.tvAvgPerDay).text = getString(R.string.stats_avg_per_day, String.format(Locale.US, "%.1f", avg / 100.0 * HabitRepository.allHabits().size))
        val inflater = LayoutInflater.from(this)
        buckets.forEachIndexed { index, (label, days) ->
            val pct = if (days.isEmpty()) 0 else days.map { HabitRepository.completionPercentOn(it) }.average().roundToInt()
            val item = inflater.inflate(R.layout.item_stats_bar, container, false)
            val bar = item.findViewById<View>(R.id.barView)
            val lbl = item.findViewById<TextView>(R.id.tvBarLabel)
            val value = item.findViewById<TextView>(R.id.tvBarValue)
            val lp = bar.layoutParams
            lp.height = dp((pct.coerceAtLeast(6) * 110 / 100).coerceAtLeast(8))
            bar.layoutParams = lp
            val active = index == buckets.lastIndex
            bar.backgroundTintList = ContextCompat.getColorStateList(this, if (active) R.color.primary else R.color.stats_bar_light)
            lbl.text = label
            value.isVisible = active
            value.text = "$pct%"
            container.addView(item)
        }
    }

    private fun daysInYearMonth(year: String, month: Int): List<String> {
        val mm = String.format(Locale.US, "%02d", month)
        val first = "$year-$mm-01"
        return DateUtils.monthDays(first)
    }

    private fun renderCalendar(today: String) {
        val grid = findViewById<GridLayout>(R.id.calendarGrid)
        grid.removeAllViews()
        findViewById<TextView>(R.id.tvCalendarMonth).text = DateUtils.monthLabel(today)
        val days = DateUtils.monthDays(today)
        val offset = DateUtils.firstDayOffsetMonday(today)
        val headers = listOf("M", "T", "W", "T", "F", "S", "S")
        headers.forEach { h ->
            val tv = TextView(this).apply {
                text = h; textSize = 11f; gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(this@StatisticsActivity, R.color.text_hint))
                typeface = ResourcesCompat.getFont(this@StatisticsActivity, R.font.inter_medium)
                layoutParams = GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED, 1f), GridLayout.spec(GridLayout.UNDEFINED, 1f)).apply { width = 0; height = dp(28) }
            }
            grid.addView(tv)
        }
        repeat(offset) {
            val spacer = View(this)
            spacer.layoutParams = GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED, 1f), GridLayout.spec(GridLayout.UNDEFINED, 1f)).apply { width = 0; height = dp(36) }
            grid.addView(spacer)
        }
        days.forEach { date ->
            val tv = TextView(this).apply {
                text = date.takeLast(2).trimStart('0')
                textSize = 12f; gravity = Gravity.CENTER
                typeface = ResourcesCompat.getFont(this@StatisticsActivity, R.font.inter_medium)
                layoutParams = GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED, 1f), GridLayout.spec(GridLayout.UNDEFINED, 1f)).apply { width = 0; height = dp(36); setMargins(dp(2), dp(2), dp(2), dp(2)) }
            }
            val scheduled = HabitRepository.habitsScheduledOn(date)
            val done = scheduled.count { HabitRepository.isCompleted(it, date) }
            val bg = when {
                scheduled.isEmpty() -> R.color.surface_muted
                done == scheduled.size -> R.color.stats_calendar_done
                done > 0 -> R.color.stats_calendar_partial
                date < today -> R.color.stats_calendar_missed
                else -> R.color.surface_muted
            }
            tv.setBackgroundResource(R.drawable.bg_calendar_day)
            tv.backgroundTintList = ContextCompat.getColorStateList(this, bg)
            val fg = if (bg == R.color.stats_calendar_done) R.color.white else R.color.text_primary
            tv.setTextColor(ContextCompat.getColor(this, fg))
            if (date == selectedDate) tv.alpha = 0.7f
            tv.setOnClickListener { selectedDate = date; renderCalendar(today); showDateInfo(date) }
            grid.addView(tv)
        }
    }

    private fun showDateInfo(date: String) {
        val info = findViewById<TextView>(R.id.tvSelectedDateInfo)
        val scheduled = HabitRepository.habitsScheduledOn(date)
        val done = scheduled.count { HabitRepository.isCompleted(it, date) }
        info.isVisible = true
        info.text = "${DateUtils.format(date, "EEE, MMM d")}: $done/${scheduled.size} habits completed"
    }

    private fun renderCategories(habits: List<Habit>, today: String) {
        val container = findViewById<LinearLayout>(R.id.categoryContainer)
        container.removeAllViews()
        val inflater = LayoutInflater.from(this)
        val byCat = habits.groupBy { it.categoryId }
        byCat.forEach { (catId, list) ->
            val pct = if (list.isEmpty()) 0 else list.map { HabitRepository.percentOn(it, today) }.average().roundToInt()
            val item = inflater.inflate(R.layout.item_stat_category, container, false)
            item.findViewById<TextView>(R.id.tvCategoryName).text = HabitRepository.categoryName(catId)
            item.findViewById<TextView>(R.id.tvCategoryPercent).text = "$pct%"
            item.findViewById<LinearProgressIndicator>(R.id.progressCategory).setProgressCompat(pct, true)
            container.addView(item)
        }
    }

    private fun renderMonthlyRhythm(today: String) {
        val days = DateUtils.monthDays(today)
        val elapsed = days.filter { it <= today }
        val doneDays = elapsed.count { d ->
            val s = HabitRepository.habitsScheduledOn(d)
            s.isNotEmpty() && s.all { HabitRepository.isCompleted(it, d) }
        }
        findViewById<TextView>(R.id.tvMonthlyRhythm).text =
            "${DateUtils.format(today, "MMM")} adherence: $doneDays of ${elapsed.size} days"
        val pct = if (elapsed.isEmpty()) 0 else HabitRepository.percentOf(doneDays, elapsed.size)
        findViewById<LinearProgressIndicator>(R.id.progressMonthlyRhythm).setProgressCompat(pct, true)
    }

    private fun renderIndividual(habits: List<Habit>) {
        val container = findViewById<LinearLayout>(R.id.individualContainer)
        container.removeAllViews()
        val inflater = LayoutInflater.from(this)
        habits.forEach { habit ->
            val pct = HabitRepository.percentToday(habit)
            val item = inflater.inflate(R.layout.item_stat_habit, container, false)
            item.findViewById<ImageView>(R.id.ivHabitIcon).setImageResource(habitIconRes(habit.icon))
            item.findViewById<TextView>(R.id.tvHabitName).text = habit.name
            val streak = HabitRepository.currentStreak(habit)
            item.findViewById<TextView>(R.id.tvHabitMeta).text = "$streak day streak • ${habit.dailyTarget} ${habit.unit}"
            item.findViewById<TextView>(R.id.tvHabitPercent).text = "$pct%"
            container.addView(item)
        }
    }

    private fun renderInsight(habits: List<Habit>) {
        val top = habits.maxByOrNull { HabitRepository.percentToday(it) }
        val name = top?.name ?: "your habits"
        val text = "Your consistency in <b>$name</b> is looking strong. Keep finishing your scheduled habits to build momentum."
        findViewById<TextView>(R.id.tvInsight).text = android.text.Html.fromHtml(text, android.text.Html.FROM_HTML_MODE_COMPACT)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()
}