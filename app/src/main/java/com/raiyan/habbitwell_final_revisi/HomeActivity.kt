package com.raiyan.habbitwell_final_revisi

import android.content.Intent
import android.graphics.Paint
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.progressindicator.LinearProgressIndicator
import kotlin.math.roundToInt

class HomeActivity : MainTabActivity() {

    override val activeNavId = R.id.navHome

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTabScreen(R.layout.activity_home, R.string.nav_home)
        centerHeaderTitle()

        findViewById<View>(R.id.tvViewAchievements).setOnClickListener {
            openTab(AchievementsActivity::class.java)
        }
        findViewById<View>(R.id.tvViewHabits).setOnClickListener {
            openTab(MyHabitsActivity::class.java)
        }
        findViewById<View>(R.id.fabAdd).setOnClickListener {
            startActivity(Intent(this, AddHabitActivity::class.java))
        }
    }

    /** Dipanggil setiap Home tampil, agar data selalu terbaru. */
    override fun onResume() {
        super.onResume()
        showGreeting()
        showData()
    }

    private fun showGreeting() {
        val greeting = when (DateUtils.currentHour()) {
            in 0..11 -> R.string.greeting_morning
            in 12..17 -> R.string.greeting_afternoon
            else -> R.string.greeting_evening
        }
        val firstName = UserSession.getName(this).trim().substringBefore(" ")
            .ifEmpty { getString(R.string.greeting_no_name) }

        findViewById<TextView>(R.id.tvGreeting).text = getString(greeting, firstName)
        findViewById<TextView>(R.id.tvDate).text = DateUtils.todayLabel()
    }

    /** Mengisi semua angka di Home dari HabitRepository. */
    private fun showData() {
        val habits = HabitRepository.todayHabits()
        val done = habits.count { HabitRepository.isCompleted(it) }

        showProgress(done, habits.size)
        showStreak()
        showAchievements()

        findViewById<TextView>(R.id.tvHabitCount).text =
            getString(R.string.today_habits_count, done, habits.size)
        showHabits(habits)
    }

    private fun showProgress(done: Int, total: Int) {
        val percent = percentOf(done, total)
        val message = when {
            total == 0 -> R.string.progress_empty
            percent == 100 -> R.string.progress_complete
            percent >= 50 -> R.string.progress_almost
            percent > 0 -> R.string.progress_start
            else -> R.string.progress_zero
        }

        findViewById<TextView>(R.id.tvProgressCount).text =
            getString(R.string.progress_count, done, total)
        findViewById<TextView>(R.id.tvProgressMessage).setText(message)
        findViewById<TextView>(R.id.tvProgressPercent).text =
            getString(R.string.percent_value, percent)
        findViewById<CircularProgressIndicator>(R.id.progressToday)
            .setProgressCompat(percent, true)
    }

    private fun showStreak() {
        val current = HabitRepository.currentStreak()
        val best = HabitRepository.bestStreak()

        findViewById<TextView>(R.id.tvStreakTitle).text =
            if (current == 1) getString(R.string.streak_title_one)
            else getString(R.string.streak_title, current)
        findViewById<TextView>(R.id.tvStreakBest).text =
            if (best == 1) getString(R.string.streak_best_one)
            else getString(R.string.streak_best, best)
        findViewById<View>(R.id.tvStreakBadge).isVisible = current >= 3
    }

    private fun showAchievements() {
        val badges = BadgeRepository.all()
        val unlocked = badges.count { it.unlocked }
        val total = badges.size
        val percent = percentOf(unlocked, total)
        val next = badges.firstOrNull { !it.unlocked }
        val target = next?.def?.target ?: 0
        val days = (next?.progress ?: 0).coerceAtMost(target)

        findViewById<TextView>(R.id.tvBadgeCount).text =
            getString(R.string.achievements_count, unlocked, total)
        findViewById<TextView>(R.id.tvBadgePercent).text =
            getString(R.string.percent_value, percent)
        findViewById<LinearProgressIndicator>(R.id.progressBadges)
            .setProgressCompat(percent, false)
        findViewById<TextView>(R.id.tvNextBadge).text = next?.def?.title ?: getString(R.string.ach_unlocked)
        findViewById<TextView>(R.id.tvNextBadgeProgress).text =
            if (next == null) "" else getString(R.string.achievements_days, days, target)
    }

    private fun showHabits(habits: List<Habit>) {
        val list = findViewById<LinearLayout>(R.id.habitList)
        list.removeAllViews()

        habits.forEach { habit ->
            val card = layoutInflater.inflate(R.layout.item_home_habit, list, false)
            bindHabit(card, habit)
            list.addView(card)
        }
        findViewById<View>(R.id.tvNoHabits).isVisible = habits.isEmpty()
    }

    private fun bindHabit(card: View, habit: Habit) {
        val done = HabitRepository.isCompleted(habit)
        val time = HabitRepository.reminderTime(habit.id)

        card.findViewById<ImageView>(R.id.ivHabitIcon)
            .setImageResource(habitIconRes(habit.icon))
        card.findViewById<ImageView>(R.id.ivHabitUnit)
            .setImageResource(unitIconRes(habit.unit))
        card.findViewById<TextView>(R.id.tvHabitCategory).text =
            HabitRepository.categoryName(habit.categoryId)
        card.findViewById<TextView>(R.id.tvHabitTime).text =
            if (time == null) "" else "  •  ${DateUtils.displayTime(time)}"
        card.findViewById<TextView>(R.id.tvHabitDetail).text = habitDetail(habit, done)

        // Nama dicoret jika sudah selesai
        val name = card.findViewById<TextView>(R.id.tvHabitName)
        name.text = habit.name
        name.paintFlags = if (done) {
            name.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        } else {
            name.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
        }
        val nameColor = if (done) R.color.text_secondary else R.color.text_primary
        name.setTextColor(ContextCompat.getColor(this, nameColor))

        val check = card.findViewById<ImageButton>(R.id.btnHabitCheck)
        check.isSelected = done
        check.setImageResource(if (done) R.drawable.ic_check else 0)
        val description = if (done) R.string.habit_uncheck else R.string.habit_check
        check.contentDescription = getString(description, habit.name)
        check.setOnClickListener {
            HabitRepository.toggleToday(habit)
            showData()
        }

        card.setOnClickListener { HabitDetailActivity.open(this, habit.id) }
    }

    /** Keterangan di bawah nama kebiasaan. */
    private fun habitDetail(habit: Habit, done: Boolean): String {
        val amount = HabitRepository.amountOn(habit.id)
        return when {
            // Target 1 kali, misalnya Sleep Early
            habit.dailyTarget == 1 ->
                if (done) {
                    getString(R.string.habit_completed)
                } else {
                    habit.description.ifEmpty {
                        getString(R.string.habit_target, habit.dailyTarget, habit.unit)
                    }
                }

            done -> getString(R.string.habit_progress_completed, amount, habit.unit)

            amount > 0 -> getString(
                R.string.habit_progress_logged, amount, habit.dailyTarget, habit.unit
            )

            else -> {
                val target =
                    getString(R.string.habit_target, habit.dailyTarget, habit.unit)
                listOf(habit.description, target)
                    .filter { it.isNotEmpty() }
                    .joinToString(" • ")
            }
        }
    }

    private fun percentOf(part: Int, total: Int): Int =
        if (total == 0) 0 else (part * 100f / total).roundToInt()

    private fun showMessage(@StringRes message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    /** Header Home: judul di tengah, tanpa ikon search dan filter. */
    private fun centerHeaderTitle() {
        findViewById<TextView>(R.id.tvHeaderTitle)
            .updateLayoutParams<FrameLayout.LayoutParams> {
                gravity = Gravity.CENTER
                marginStart = 0
            }
        findViewById<View>(R.id.ivHeaderSearch).isVisible = false
        findViewById<View>(R.id.ivHeaderFilter).isVisible = false
    }
}