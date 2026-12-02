package com.raiyan.habbitwell_final_revisi

import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.core.widget.ImageViewCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import java.util.Locale

/** Informasi lengkap satu kebiasaan. */
class HabitDetailActivity : BaseActivity() {

    private var habitId = 0

    /** Dialog yang sedang terbuka, agar bisa ditutup saat halaman dihancurkan. */
    private var dialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen(R.layout.activity_habit_detail)
        habitId = intent.getIntExtra(EXTRA_HABIT_ID, 0)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        onHabitClick(R.id.btnShare) { shareHabit(it) }
        onHabitClick(R.id.btnMinus) {
            HabitRepository.removeProgress(it)
            showHabit()
        }
        onHabitClick(R.id.btnPlus) {
            HabitRepository.addProgress(it)
            showHabit()
        }
        onHabitClick(R.id.tvSeeAll) { showAllLogs(it) }
        onHabitClick(R.id.btnDelete) { confirmDelete(it) }
        onHabitClick(R.id.btnEdit) { EditHabitActivity.open(this, it.id) }
    }

    override fun onResume() {
        super.onResume()
        showHabit()
    }

    override fun onDestroy() {
        dialog?.dismiss()
        super.onDestroy()
    }

    /** Memasang aksi klik yang selalu memakai data kebiasaan terbaru. */
    private fun onHabitClick(viewId: Int, action: (Habit) -> Unit) {
        findViewById<View>(viewId).setOnClickListener {
            HabitRepository.habit(habitId)?.let(action)
        }
    }

    private fun showHabit() {
        val habit = HabitRepository.habit(habitId)
        if (habit == null) {
            finish()
            return
        }
        showBanner(habit)
        showProgress(habit)
        showRecords(habit)
        showWeek(habit)
        showLogs(habit)
    }

    private fun showBanner(habit: Habit) {
        val isWater = habit.icon == "water"
        val category = HabitRepository.categoryName(habit.categoryId)

        findViewById<ImageView>(R.id.ivBannerIcon)
            .setImageResource(habitIconRes(habit.icon))
        findViewById<TextView>(R.id.tvRoutine).text =
            if (isWater) getString(R.string.detail_routine_water)
            else getString(R.string.detail_routine, category)
        findViewById<View>(R.id.ivRoutinePhoto).isVisible = isWater
    }

    /** Kartu utama: nama, target, progres, dan tombol -1 / +1. */
    private fun showProgress(habit: Habit) {
        val amount = HabitRepository.amountOn(habit.id)
        val target = habit.dailyTarget
        val done = amount >= target

        val category = findViewById<TextView>(R.id.tvCategory)
        category.text = if (habit.categoryId == 1) {
            getString(R.string.detail_category_health)
        } else {
            HabitRepository.categoryName(habit.categoryId)
        }
        category.setCompoundDrawablesRelativeWithIntrinsicBounds(
            categoryIcon(habit.categoryId), 0, 0, 0
        )

        val icon = if (habit.icon == "water") {
            R.drawable.ic_water_filled
        } else {
            habitIconRes(habit.icon)
        }
        findViewById<ImageView>(R.id.ivHabitIcon).setImageResource(icon)
        findViewById<View>(R.id.ivDoneBadge).isVisible = done

        findViewById<TextView>(R.id.tvName).text = habit.name
        findViewById<TextView>(R.id.tvGoal).text =
            getString(R.string.detail_goal, target, unitName(habit.unit, target))
        findViewById<TextView>(R.id.tvAmount).text = amount.toString()
        findViewById<TextView>(R.id.tvTarget).text =
            getString(R.string.detail_target, target)
        findViewById<TextView>(R.id.tvLogged).text =
            getString(R.string.detail_logged, unitName(habit.unit, target))

        // Skala 0 sampai 1000 agar angka seperti 62,5% tergambar tepat
        val progress = (amount * 1000 / target).coerceAtMost(1000)
        findViewById<LinearProgressIndicator>(R.id.progressDetail)
            .setProgressCompat(progress, true)
        findViewById<TextView>(R.id.tvPercent).text =
            getString(R.string.detail_percent, percentText(progress))

        val remaining = target - amount
        findViewById<TextView>(R.id.tvRemaining).text = if (done) {
            getString(R.string.detail_reached)
        } else {
            getString(
                R.string.detail_remaining, remaining,
                unitName(habit.unit, remaining).lowercase(Locale.US)
            )
        }

        val one = unitName(habit.unit, 1)
        val minus = findViewById<MaterialButton>(R.id.btnMinus)
        minus.text = getString(R.string.detail_minus, one)
        setButtonEnabled(minus, amount > 0)
        val plus = findViewById<MaterialButton>(R.id.btnPlus)
        plus.text = getString(R.string.detail_plus, one)
        setButtonEnabled(plus, !done)
    }

    private fun setButtonEnabled(button: View, enabled: Boolean) {
        button.isEnabled = enabled
        button.alpha = if (enabled) 1f else 0.45f
    }

    /** Streak dan rekor kebiasaan ini. */
    private fun showRecords(habit: Habit) {
        findViewById<TextView>(R.id.tvCurrentStreak).text =
            HabitRepository.currentStreak(habit).toString()
        findViewById<TextView>(R.id.tvBestStreak).text =
            HabitRepository.bestStreak(habit).toString()
        findViewById<TextView>(R.id.tvMonthTotal).text =
            HabitRepository.monthTotal(habit.id).toString()
        findViewById<ImageView>(R.id.ivMonthIcon)
            .setImageResource(habitIconRes(habit.icon))
    }

    /** Senin sampai Minggu pada minggu ini. */
    private fun showWeek(habit: Habit) {
        val week = DateUtils.currentWeek()
        val today = DateUtils.today()
        val scheduled = week.filter { DateUtils.dayOfWeek(it) in habit.activeDays }
        val met = scheduled.count { HabitRepository.isCompleted(habit, it) }

        findViewById<TextView>(R.id.tvWeekRange).text = getString(
            R.string.week_range,
            DateUtils.format(week.first(), "EEE, MMM d"),
            DateUtils.format(week.last(), "EEE, MMM d")
        )
        findViewById<TextView>(R.id.tvWeekMet).text =
            getString(R.string.week_met, met, scheduled.size)

        val row = findViewById<LinearLayout>(R.id.weekRow)
        row.removeAllViews()
        week.forEachIndexed { index, date ->
            val view = layoutInflater.inflate(R.layout.item_week_day, row, false)
            bindDay(view, habit, date, DAY_LETTERS[index], date == today)
            row.addView(view)
        }
    }

    private fun bindDay(
        view: View, habit: Habit, date: String, letterRes: Int, isToday: Boolean
    ) {
        val done = HabitRepository.isCompleted(habit, date)
        val circle = view.findViewById<ImageView>(R.id.ivDayCircle)

        // Selesai: centang. Hari ini belum selesai: ikon. Lainnya: garis.
        when {
            done -> showCircle(circle, R.color.primary, R.drawable.ic_check, R.color.white)
            isToday -> showCircle(
                circle, R.color.mint, habitIconRes(habit.icon), R.color.accent
            )
            else -> showCircle(circle, R.color.surface_variant, 0, R.color.text_hint)
        }
        view.findViewById<View>(R.id.tvDayDash).isVisible = !done && !isToday
        view.findViewById<View>(R.id.viewTodayDot).isVisible = isToday

        val letter = view.findViewById<TextView>(R.id.tvDayLetter)
        letter.setText(letterRes)
        val number = view.findViewById<TextView>(R.id.tvDayNumber)
        number.text = DateUtils.format(date, "d")

        if (isToday) {
            val bold = ResourcesCompat.getFont(this, R.font.inter_bold)
            listOf(letter, number).forEach {
                it.typeface = bold
                it.setTextColor(color(R.color.primary_dark))
            }
        }
    }

    private fun showCircle(
        view: ImageView, @ColorRes background: Int,
        @DrawableRes icon: Int, @ColorRes tint: Int
    ) {
        view.backgroundTintList = ColorStateList.valueOf(color(background))
        view.setImageResource(icon)
        ImageViewCompat.setImageTintList(view, ColorStateList.valueOf(color(tint)))
    }

    /** Tiga catatan terbaru. */
    private fun showLogs(habit: Habit) {
        val logs = HabitRepository.logsOf(habit.id)
        val list = findViewById<LinearLayout>(R.id.logList)
        list.removeAllViews()
        logs.take(RECENT_LOGS).forEach { log ->
            list.addView(createLogView(list, habit, log))
        }
        findViewById<View>(R.id.tvNoLogs).isVisible = logs.isEmpty()
        findViewById<View>(R.id.tvSeeAll).isVisible = logs.isNotEmpty()
    }

    private fun createLogView(parent: LinearLayout, habit: Habit, log: HabitLog): View {
        val view = layoutInflater.inflate(R.layout.item_activity_log, parent, false)
        val unit = unitName(habit.unit, log.amount).lowercase(Locale.US)

        val icon = view.findViewById<ImageView>(R.id.ivLogIcon)
        icon.setImageResource(habitIconRes(habit.icon))
        ImageViewCompat.setImageTintList(
            icon, ColorStateList.valueOf(color(R.color.primary_dark))
        )
        view.findViewById<TextView>(R.id.tvLogTitle).text =
            getString(R.string.log_title, log.amount, unit)
        view.findViewById<TextView>(R.id.tvLogTime).text = getString(
            R.string.log_time, dayLabel(log.date), DateUtils.shortTime(log.time)
        )
        view.findViewById<TextView>(R.id.tvLogValue).text =
            if (habit.unit == "Glasses") {
                getString(R.string.log_ml, log.amount * ML_PER_GLASS)
            } else {
                getString(R.string.log_amount, log.amount, unit)
            }
        return view
    }

    private fun dayLabel(date: String): String = when (date) {
        DateUtils.today() -> getString(R.string.log_today)
        DateUtils.daysAgo(1) -> getString(R.string.log_yesterday)
        else -> DateUtils.format(date, "MMM d")
    }

    /** "See All": seluruh riwayat pada lembar yang muncul dari bawah. */
    private fun showAllLogs(habit: Habit) {
        if (dialog?.isShowing == true) return

        val sheet = BottomSheetDialog(this)
        val content = layoutInflater.inflate(R.layout.sheet_activity_logs, null)
        content.findViewById<TextView>(R.id.tvSheetHabit).text = habit.name

        val list = content.findViewById<LinearLayout>(R.id.sheetLogList)
        HabitRepository.logsOf(habit.id).forEach { log ->
            val row = createLogView(list, habit, log)
            row.setBackgroundResource(R.drawable.bg_form_card)
            list.addView(row)
        }
        content.findViewById<View>(R.id.btnSheetClose)
            .setOnClickListener { sheet.dismiss() }

        sheet.setContentView(content)
        sheet.behavior.skipCollapsed = true
        sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog = sheet
        sheet.show()
    }

    private fun confirmDelete(habit: Habit) {
        if (dialog?.isShowing == true) return

        dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.delete_message, habit.name))
            .setNegativeButton(R.string.delete_cancel, null)
            .setPositiveButton(R.string.delete_confirm) { _, _ -> deleteHabit(habit.id) }
            .show()
    }

    /** Menghapus lalu kembali ke daftar kebiasaan (My Habits). */
    private fun deleteHabit(id: Int) {
        HabitRepository.deleteHabit(id)
        Toast.makeText(this, R.string.delete_done, Toast.LENGTH_SHORT).show()
        startActivity(
            Intent(this, MyHabitsActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
        finish()
    }

    /** Membagikan ringkasan lewat fitur berbagi milik HP. */
    private fun shareHabit(habit: Habit) {
        val text = getString(
            R.string.share_text,
            habit.name,
            HabitRepository.categoryName(habit.categoryId),
            habit.dailyTarget,
            unitName(habit.unit, habit.dailyTarget),
            HabitRepository.amountOn(habit.id),
            HabitRepository.currentStreak(habit),
            HabitRepository.bestStreak(habit)
        )
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, text)
        startActivity(Intent.createChooser(send, getString(R.string.share_title)))
    }

    /** Bentuk satuan sesuai jumlahnya, misalnya "Glass" atau "Glasses". */
    private fun unitName(unit: String, amount: Int): String =
        if (amount == 1) {
            when (unit) {
                "Glasses" -> "Glass"
                "Mins" -> "Min"
                "Hours" -> "Hour"
                "Pages" -> "Page"
                "Times" -> "Time"
                else -> unit
            }
        } else {
            if (unit == "Night") "Nights" else unit
        }

    /** 625 menjadi "62.5" dan 500 menjadi "50". */
    private fun percentText(progress: Int): String =
        if (progress % 10 == 0) "${progress / 10}" else "${progress / 10}.${progress % 10}"

    @DrawableRes
    private fun categoryIcon(categoryId: Int): Int = when (categoryId) {
        2 -> R.drawable.ic_cat_fitness
        3 -> R.drawable.ic_cat_productivity
        4 -> R.drawable.ic_cat_mindfulness
        5 -> R.drawable.ic_cat_wellness
        6 -> R.drawable.ic_cat_lifestyle
        else -> R.drawable.ic_heart
    }

    private fun color(@ColorRes id: Int): Int = ContextCompat.getColor(this, id)

    companion object {
        private const val EXTRA_HABIT_ID = "habit_id"
        private const val RECENT_LOGS = 3
        private const val ML_PER_GLASS = 250

        private val DAY_LETTERS = listOf(
            R.string.day_mon_short,
            R.string.day_tue_short,
            R.string.day_wed_short,
            R.string.day_thu_short,
            R.string.day_fri_short,
            R.string.day_sat_short,
            R.string.day_sun_short
        )

        /** Dipakai halaman lain untuk membuka detail sebuah kebiasaan. */
        fun open(context: Context, habitId: Int) {
            context.startActivity(
                Intent(context, HabitDetailActivity::class.java)
                    .putExtra(EXTRA_HABIT_ID, habitId)
            )
        }
    }
}