package com.raiyan.habbitwell_final_revisi

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.ImageViewCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.chip.ChipGroup
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.progressindicator.LinearProgressIndicator

class MyHabitsActivity : MainTabActivity() {

    override val activeNavId = R.id.navHabits

    private lateinit var etSearch: EditText
    private lateinit var chipGroup: ChipGroup
    private var filterStatus: Int = 0 // 0 all, 1 done, 2 todo
    private var filterCategoryId: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTabScreen(R.layout.activity_my_habits, R.string.nav_habits)

        etSearch = findViewById(R.id.etSearch)
        chipGroup = findViewById(R.id.chipGroupCategory)

        etSearch.doAfterTextChanged {
            findViewById<View>(R.id.btnClearSearch).isVisible = !it.isNullOrEmpty()
            showHabits()
        }
        etSearch.setOnEditorActionListener { view, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard(view); true
            } else false
        }
        chipGroup.setOnCheckedStateChangeListener { _, _ ->
            filterCategoryId = selectedCategoryIdFromChip()
            showHabits()
        }
        findViewById<View>(R.id.btnClearSearch).setOnClickListener {
            etSearch.setText("")
            showHabits()
        }

        findViewById<View>(R.id.fabAdd).setOnClickListener {
            startActivity(Intent(this, AddHabitActivity::class.java))
        }
        handleSearchIntent()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSearchIntent()
    }

    /** Dipanggil setiap halaman tampil, agar data selalu terbaru. */
    override fun onResume() {
        super.onResume()
        showSummary()
        showHabits()
    }

    private fun handleSearchIntent() {
        if (intent?.getBooleanExtra(EXTRA_FOCUS_SEARCH, false) == true) {
            intent.removeExtra(EXTRA_FOCUS_SEARCH)
            etSearch.requestFocus()
            WindowCompat.getInsetsController(window, etSearch).show(WindowInsetsCompat.Type.ime())
        }
    }

    override fun onHeaderSearch() {
        etSearch.requestFocus()
        WindowCompat.getInsetsController(window, etSearch).show(WindowInsetsCompat.Type.ime())
    }

    override fun onHeaderFilter() {
        showFilterSheet()
    }

    /** Streak dan kartu Today's Rhythm. */
    private fun showSummary() {
        val habits = HabitRepository.todayHabits()
        val done = habits.count { HabitRepository.isCompleted(it) }
        val percent = HabitRepository.percentOf(done, habits.size)

        findViewById<TextView>(R.id.tvHabitStreak).text =
            getString(R.string.habits_streak, HabitRepository.currentStreak())
        findViewById<TextView>(R.id.tvRhythmCount).text =
            getString(R.string.rhythm_count, done, habits.size)
        findViewById<TextView>(R.id.tvRhythmPercent).text =
            getString(R.string.percent_value, percent)
        findViewById<CircularProgressIndicator>(R.id.progressRhythm)
            .setProgressCompat(percent, true)
    }

    /** Daftar kebiasaan sesuai kata pencarian dan kategori yang dipilih. */
    private fun showHabits() {
        val query = etSearch.text.toString().trim()
        val categoryId = filterCategoryId
        val habits = HabitRepository.allHabits().filter { habit ->
            val matchesQuery = habit.name.contains(query, ignoreCase = true)
            val matchesCategory = categoryId == null || habit.categoryId == categoryId
            val done = HabitRepository.isCompleted(habit)
            val matchesStatus = when (filterStatus) { 1 -> done; 2 -> !done; else -> true }
            matchesQuery && matchesCategory && matchesStatus
        }

        val list = findViewById<LinearLayout>(R.id.habitList)
        list.removeAllViews()
        habits.forEach { habit ->
            val card = layoutInflater.inflate(R.layout.item_my_habit, list, false)
            bindHabit(card, habit)
            list.addView(card)
        }
        val empty = findViewById<View>(R.id.emptyState)
        empty.isVisible = habits.isEmpty()
        val hasFilter = query.isNotEmpty() || categoryId != null || filterStatus != 0
        findViewById<TextView>(R.id.tvEmptyTitle).setText(if (hasFilter) R.string.habits_not_found else R.string.habits_empty_title)
        findViewById<TextView>(R.id.tvEmptyDesc).setText(if (hasFilter) R.string.search_hint else R.string.habits_empty_desc)
    }

    /** ID kategori dari filter, atau null untuk "All". */
    private fun selectedCategoryIdFromChip(): Int? = when (chipGroup.checkedChipId) {
        R.id.chipHealth -> 1
        R.id.chipFitness -> 2
        R.id.chipProductivity -> 3
        R.id.chipMindfulness -> 4
        R.id.chipWellness -> 5
        R.id.chipLifestyle -> 6
        else -> null
    }

    private fun bindHabit(card: View, habit: Habit) {
        val done = HabitRepository.isCompleted(habit)

        bindColors(card, habit)
        card.findViewById<TextView>(R.id.tvHabitTarget).text = targetText(habit)
        card.findViewById<TextView>(R.id.tvHabitName).text = habit.name

        val detail = card.findViewById<TextView>(R.id.tvHabitDetail)
        detail.text = progressText(habit, done)
        val detailColor = if (done) R.color.primary_dark else R.color.text_secondary
        detail.setTextColor(color(detailColor))

        card.findViewById<LinearProgressIndicator>(R.id.progressHabit)
            .setProgressCompat(HabitRepository.percentToday(habit), false)

        val check = card.findViewById<ImageButton>(R.id.btnHabitCheck)
        check.isSelected = done
        check.setImageResource(if (done) R.drawable.ic_check else 0)
        val description = if (done) R.string.habit_uncheck else R.string.habit_check
        check.contentDescription = getString(description, habit.name)
        check.setOnClickListener {
            HabitRepository.toggleToday(habit)
            showSummary()
            showHabits()
        }

        val edit = card.findViewById<ImageButton>(R.id.btnHabitEdit)
        edit.contentDescription = getString(R.string.habit_edit, habit.name)
        edit.setOnClickListener { EditHabitActivity.open(this, habit.id) }

        card.setOnClickListener { HabitDetailActivity.open(this, habit.id) }
    }

    /** Ikon dan label kategori dengan warna sesuai desain. */
    private fun bindColors(card: View, habit: Habit) {
        val circle: Int
        val pill: Int
        val content: Int
        val text: Int
        when (habit.categoryId) {
            3 -> { // Productivity
                circle = R.color.category_amber_circle
                pill = R.color.category_amber_pill
                content = R.color.amber_dark
                text = R.color.amber_dark
            }
            4 -> { // Mindfulness
                circle = R.color.category_soft_circle
                pill = R.color.category_soft_pill
                content = R.color.primary_dark
                text = R.color.accent
            }
            else -> {
                circle = R.color.mint
                pill = R.color.category_green_pill
                content = R.color.primary_dark
                text = R.color.accent
            }
        }

        val icon = card.findViewById<ImageView>(R.id.ivHabitIcon)
        icon.setImageResource(habitIconRes(habit.icon))
        icon.backgroundTintList = ColorStateList.valueOf(color(circle))
        ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(color(content)))

        val category = card.findViewById<TextView>(R.id.tvHabitCategory)
        category.text = HabitRepository.categoryName(habit.categoryId)
        category.backgroundTintList = ColorStateList.valueOf(color(pill))
        category.setTextColor(color(text))
    }

    /** Contoh: "8 Glasses daily" atau "Bedtime 10:30 PM". */
    private fun targetText(habit: Habit): String {
        val reminder = HabitRepository.reminderTime(habit.id)
        return if (habit.unit == "Night" && reminder != null) {
            getString(R.string.habit_bedtime, DateUtils.displayTime(reminder))
        } else {
            getString(R.string.habit_target_daily, habit.dailyTarget, habit.unit)
        }
    }

    /** Contoh: "5/8 Glasses (63%)" atau "30/30 Mins completed". */
    private fun progressText(habit: Habit, done: Boolean): String {
        val amount = HabitRepository.amountOn(habit.id)
        return when {
            habit.dailyTarget == 1 ->
                if (done) {
                    getString(R.string.habit_completed)
                } else {
                    habit.description.ifEmpty {
                        getString(R.string.habit_target, habit.dailyTarget, habit.unit)
                    }
                }

            done -> getString(
                R.string.habit_amount_completed, amount, habit.dailyTarget, habit.unit
            )

            else -> getString(
                R.string.habit_amount_percent, amount, habit.dailyTarget, habit.unit,
                HabitRepository.percentToday(habit)
            )
        }
    }

    private fun color(@ColorRes id: Int): Int = ContextCompat.getColor(this, id)

    private fun showFilterSheet() {
        val dialog = com.google.android.material.bottomsheet.BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.bottom_sheet_habit_filter, null)
        dialog.setContentView(view)

        val statusGroup = view.findViewById<com.google.android.material.chip.ChipGroup>(R.id.chipGroupStatus)
        val catGroup = view.findViewById<com.google.android.material.chip.ChipGroup>(R.id.chipGroupFilterCategory)
        statusGroup.check(when (filterStatus) { 1 -> R.id.chipStatusDone; 2 -> R.id.chipStatusTodo; else -> R.id.chipStatusAll })
        catGroup.check(when (filterCategoryId) {
            1 -> R.id.filterCatHealth; 2 -> R.id.filterCatFitness; 3 -> R.id.filterCatProductivity
            4 -> R.id.filterCatMindfulness; 5 -> R.id.filterCatWellness; 6 -> R.id.filterCatLifestyle
            else -> R.id.filterCatAll
        })

        view.findViewById<View>(R.id.btnResetFilter).setOnClickListener {
            filterStatus = 0; filterCategoryId = null
            chipGroup.check(R.id.chipAll)
            dialog.dismiss(); showHabits()
        }
        view.findViewById<View>(R.id.btnApplyFilter).setOnClickListener {
            filterStatus = when (statusGroup.checkedChipId) { R.id.chipStatusDone -> 1; R.id.chipStatusTodo -> 2; else -> 0 }
            filterCategoryId = when (catGroup.checkedChipId) {
                R.id.filterCatHealth -> 1; R.id.filterCatFitness -> 2; R.id.filterCatProductivity -> 3
                R.id.filterCatMindfulness -> 4; R.id.filterCatWellness -> 5; R.id.filterCatLifestyle -> 6
                else -> null
            }
            chipGroup.check(when (filterCategoryId) {
                1 -> R.id.chipHealth; 2 -> R.id.chipFitness; 3 -> R.id.chipProductivity
                4 -> R.id.chipMindfulness; 5 -> R.id.chipWellness; 6 -> R.id.chipLifestyle
                else -> R.id.chipAll
            })
            dialog.dismiss(); showHabits()
        }
        dialog.show()
    }

    private fun hideKeyboard(view: View) {
        view.clearFocus()
        WindowCompat.getInsetsController(window, view)
            .hide(WindowInsetsCompat.Type.ime())
    }

    private fun showMessage(@StringRes message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}