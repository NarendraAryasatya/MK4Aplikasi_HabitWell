package com.raiyan.habbitwell_final_revisi

import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.util.Calendar
import java.util.Locale

/** Formulir untuk mengubah atau menghapus kebiasaan yang sudah ada. */
class EditHabitActivity : BaseActivity() {

    private lateinit var etName: EditText
    private lateinit var etDescription: EditText
    private lateinit var etTarget: EditText
    private lateinit var chipGroup: ChipGroup
    private lateinit var switchReminder: MaterialSwitch

    /** Kebiasaan yang sedang diedit. Bisa berganti lewat "Switching". */
    private var habitId = 0

    // Pilihan yang tidak disimpan otomatis oleh Android saat layar diputar
    private var selectedIcon = ""
    private var selectedUnit = ""
    private var reminderTime = DEFAULT_TIME
    private var showAllIcons = false

    private val iconViews = mutableMapOf<String, View>()

    /** Dialog yang sedang terbuka, agar bisa ditutup saat halaman dihancurkan. */
    private var dialog: Dialog? = null

    /** Mencegah simpan atau hapus dijalankan dua kali. */
    private var isDone = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen(R.layout.activity_edit_habit)

        etName = findViewById(R.id.etName)
        etDescription = findViewById(R.id.etDescription)
        etTarget = findViewById(R.id.etTarget)
        chipGroup = findViewById(R.id.chipGroupCategory)
        switchReminder = findViewById(R.id.switchReminder)

        habitId = savedInstanceState?.getInt(KEY_HABIT)
            ?: intent.getIntExtra(EXTRA_HABIT_ID, 0)
        val habit = HabitRepository.habit(habitId)
        if (habit == null) {
            finish()
            return
        }

        setUpIcons()
        setUpListeners()

        if (savedInstanceState == null) {
            loadForm(habit)
        } else {
            // Isian lainnya dikembalikan otomatis oleh Android
            selectedIcon = savedInstanceState.getString(KEY_ICON) ?: habit.icon
            selectedUnit = savedInstanceState.getString(KEY_UNIT) ?: habit.unit
            reminderTime = savedInstanceState.getString(KEY_TIME) ?: DEFAULT_TIME
            showAllIcons = savedInstanceState.getBoolean(KEY_ALL_ICONS)
        }
    }

    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
        refreshViews()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_HABIT, habitId)
        outState.putString(KEY_ICON, selectedIcon)
        outState.putString(KEY_UNIT, selectedUnit)
        outState.putString(KEY_TIME, reminderTime)
        outState.putBoolean(KEY_ALL_ICONS, showAllIcons)
    }

    override fun onDestroy() {
        dialog?.dismiss()
        super.onDestroy()
    }

    // ---------- Persiapan ----------

    /** Ikon disusun 4 per baris. Baris tambahan muncul lewat tombol "More". */
    private fun setUpIcons() {
        val grid = findViewById<LinearLayout>(R.id.iconGrid)
        val margin = (3 * resources.displayMetrics.density).toInt()

        ICONS.chunked(ICONS_PER_ROW).forEach { group ->
            val row = LinearLayout(this)
            val rowParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            rowParams.topMargin = margin * 2
            grid.addView(row, rowParams)

            group.forEach { (key, label) ->
                val tile = layoutInflater
                    .inflate(R.layout.item_edit_icon, row, false) as TextView
                tile.setText(label)
                tile.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    0, habitIconRes(key), 0, 0
                )
                tile.setOnClickListener {
                    selectedIcon = key
                    showIcons()
                    showHero()
                }
                row.addView(tile)
                iconViews[key] = tile
            }

            // Isi tempat kosong agar lebar ikon tetap sama
            repeat(ICONS_PER_ROW - group.size) {
                val params = LinearLayout.LayoutParams(0, 0, 1f)
                params.setMargins(margin, 0, margin, 0)
                row.addView(View(this), params)
            }
        }
    }

    private fun setUpListeners() {
        // Header dan tombol bawah
        onClick(R.id.btnClose) { finish() }
        onClick(R.id.btnCancel) { finish() }
        onClick(R.id.btnSaveTop) { saveHabit() }
        onClick(R.id.btnSave) { saveHabit() }
        onClick(R.id.btnDelete) { confirmDelete() }
        findViewById<View>(R.id.tvSwitch).setOnClickListener { showHabitMenu(it) }

        etName.doAfterTextChanged { text ->
            if (!text.isNullOrBlank()) {
                findViewById<View>(R.id.tvNameError).isVisible = false
            }
            showHeroName()
        }

        onClick(R.id.btnMoreIcons) {
            showAllIcons = !showAllIcons
            showIcons()
        }
        chipGroup.setOnCheckedStateChangeListener { _, _ -> showCategory() }

        // Target
        onClick(R.id.btnTargetLess) { changeTarget(-1) }
        onClick(R.id.btnTargetMore) { changeTarget(1) }
        findViewById<View>(R.id.tvUnit).setOnClickListener { showUnitMenu(it) }

        // Jadwal
        DAY_BOXES.forEach { (id, _) ->
            findViewById<CheckBox>(id).setOnCheckedChangeListener { _, _ ->
                showSchedule()
            }
        }
        onClick(R.id.btnSelectAll) {
            DAY_BOXES.forEach { (id, _) -> findViewById<CheckBox>(id).isChecked = true }
        }

        // Pengingat
        switchReminder.setOnCheckedChangeListener { _, _ -> showReminder() }
        onClick(R.id.tvReminderTime) { showTimePicker() }

        // Sambungkan kembali pemilih jam jika layar diputar saat sedang terbuka
        val openPicker = supportFragmentManager.findFragmentByTag(TAG_TIME_PICKER)
        if (openPicker is MaterialTimePicker) listenToPicker(openPicker)
    }

    /** Mengisi formulir dengan data kebiasaan yang dipilih. */
    private fun loadForm(habit: Habit) {
        val reminder = HabitRepository.reminder(habit.id)

        selectedIcon = habit.icon
        selectedUnit = habit.unit
        reminderTime = reminder?.time ?: DEFAULT_TIME
        // Buka baris tambahan jika ikon yang dipakai ada di sana
        showAllIcons = ICONS.indexOfFirst { it.first == habit.icon } >= MAIN_ICONS

        etName.setText(habit.name)
        etDescription.setText(habit.description)
        etTarget.setText(habit.dailyTarget.toString())
        chipGroup.check(chipOf(habit.categoryId))
        DAY_BOXES.forEach { (id, day) ->
            findViewById<CheckBox>(id).isChecked = day in habit.activeDays
        }
        switchReminder.isChecked = reminder?.isActive == true
        findViewById<View>(R.id.tvNameError).isVisible = false
    }

    // ---------- Tampilan ----------

    private fun refreshViews() {
        showHero()
        showIcons()
        showCategory()
        showUnit()
        showSchedule()
        showReminder()
    }

    /** Pilihan habit, kartu utama, dan teks Danger Area. */
    private fun showHero() {
        val habit = HabitRepository.habit(habitId) ?: return
        val streak = HabitRepository.currentStreak(habit)

        findViewById<TextView>(R.id.tvSwitch).text =
            getString(R.string.edit_switching, habit.name)
        findViewById<ImageView>(R.id.ivHeroIcon)
            .setImageResource(habitIconRes(selectedIcon))
        showHeroName()
        findViewById<TextView>(R.id.tvHeroStreak).text =
            getString(R.string.edit_streak_short, streak)
        findViewById<TextView>(R.id.tvHeroInfo).text =
            getString(R.string.edit_hero_info, streak, createdText(habit.createdDate))
        findViewById<TextView>(R.id.tvDangerText).text = if (streak > 0) {
            getString(R.string.edit_danger_streak, streak)
        } else {
            getString(R.string.edit_danger_plain)
        }
    }

    /** Nama pada kartu utama mengikuti isian. */
    private fun showHeroName() {
        val typed = etName.text.toString().trim()
        findViewById<TextView>(R.id.tvHeroName).text =
            typed.ifEmpty { HabitRepository.habit(habitId)?.name.orEmpty() }
    }

    /** Contoh: "Created 18 days ago". */
    private fun createdText(createdDate: String): String {
        val today = DateUtils.today()
        var date = createdDate
        var days = 0
        while (date < today) {
            date = DateUtils.addDays(date, 1)
            days++
        }
        return when (days) {
            0 -> getString(R.string.edit_created_today)
            1 -> getString(R.string.edit_created_one)
            else -> getString(R.string.edit_created_days, days)
        }
    }

    private fun showIcons() {
        iconViews.forEach { (key, view) -> view.isSelected = key == selectedIcon }
        val grid = findViewById<LinearLayout>(R.id.iconGrid)
        for (row in MAIN_ICONS / ICONS_PER_ROW until grid.childCount) {
            grid.getChildAt(row).isVisible = showAllIcons
        }
    }

    private fun showCategory() {
        val name = HabitRepository.categoryName(selectedCategoryId())
        findViewById<TextView>(R.id.tvSelectedCategory).text =
            getString(R.string.edit_selected, name)
    }

    private fun showUnit() {
        val label = UNITS.firstOrNull { it.first == selectedUnit }
            ?.let { getString(it.second) }
            ?: selectedUnit
        findViewById<TextView>(R.id.tvUnit).text = label.lowercase(Locale.US)
    }

    private fun showSchedule() {
        val days = selectedDays()
        val frequency = when (frequencyOf(days)) {
            "Every Day" -> R.string.frequency_every_day
            "Weekdays" -> R.string.frequency_weekdays
            else -> R.string.frequency_custom
        }
        findViewById<TextView>(R.id.tvFrequency).setText(frequency)
        findViewById<TextView>(R.id.tvDaysPerWeek).text = if (days.size == 1) {
            getString(R.string.edit_one_day)
        } else {
            getString(R.string.edit_days_week, days.size)
        }
        findViewById<TextView>(R.id.tvActiveDays).text =
            getString(R.string.edit_active, days.size)
    }

    /** Jam pengingat tidak bisa diubah jika pengingat dimatikan. */
    private fun showReminder() {
        val time = findViewById<TextView>(R.id.tvReminderTime)
        time.text = DateUtils.displayTime(reminderTime)
        time.isEnabled = switchReminder.isChecked
        time.alpha = if (switchReminder.isChecked) 1f else 0.4f

        val part = when (reminderTime.substringBefore(":").toInt()) {
            in 5..11 -> R.string.part_morning
            in 12..16 -> R.string.part_afternoon
            in 17..20 -> R.string.part_evening
            else -> R.string.part_night
        }
        findViewById<TextView>(R.id.tvReminderHint).text =
            getString(R.string.edit_reminder_hint, getString(part))
    }

    // ---------- Interaksi ----------

    private fun changeTarget(step: Int) {
        val current = etTarget.text.toString().toIntOrNull() ?: 0
        etTarget.setText((current + step).coerceIn(1, MAX_TARGET).toString())
        etTarget.setSelection(etTarget.text.length)
    }

    private fun showUnitMenu(anchor: View) {
        val menu = PopupMenu(this, anchor)
        UNITS.forEachIndexed { index, unit ->
            menu.menu.add(0, index, index, unit.second)
        }
        menu.setOnMenuItemClickListener { item ->
            selectedUnit = UNITS[item.itemId].first
            showUnit()
            true
        }
        menu.show()
    }

    /** Daftar kebiasaan untuk dipilih. */
    private fun showHabitMenu(anchor: View) {
        val menu = PopupMenu(this, anchor)
        HabitRepository.allHabits().forEachIndexed { index, habit ->
            menu.menu.add(0, habit.id, index, habit.name)
        }
        menu.setOnMenuItemClickListener { item ->
            if (item.itemId != habitId) requestSwitch(item.itemId)
            true
        }
        menu.show()
    }

    /** Bertanya dulu jika ada perubahan yang belum disimpan. */
    private fun requestSwitch(newId: Int) {
        if (!hasChanges()) {
            switchTo(newId)
            return
        }
        if (dialog?.isShowing == true) return

        val name = HabitRepository.habit(habitId)?.name.orEmpty()
        dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.discard_title)
            .setMessage(getString(R.string.discard_message, name))
            .setNegativeButton(R.string.discard_cancel, null)
            .setPositiveButton(R.string.discard_confirm) { _, _ -> switchTo(newId) }
            .show()
    }

    private fun switchTo(newId: Int) {
        val habit = HabitRepository.habit(newId) ?: return
        habitId = newId
        findViewById<View>(R.id.formContent).requestFocus()
        loadForm(habit)
        refreshViews()
        findViewById<ScrollView>(R.id.scrollForm).smoothScrollTo(0, 0)
    }

    private fun showTimePicker() {
        if (supportFragmentManager.findFragmentByTag(TAG_TIME_PICKER) != null) return

        val parts = reminderTime.split(":")
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_12H)
            .setHour(parts[0].toInt())
            .setMinute(parts[1].toInt())
            .setTitleText(R.string.reminder_time)
            .build()
        listenToPicker(picker)
        picker.show(supportFragmentManager, TAG_TIME_PICKER)
    }

    private fun listenToPicker(picker: MaterialTimePicker) {
        picker.addOnPositiveButtonClickListener {
            reminderTime =
                String.format(Locale.US, "%02d:%02d", picker.hour, picker.minute)
            showReminder()
        }
    }

    // ---------- Simpan dan hapus ----------

    /** Data kebiasaan sesuai isian formulir saat ini. ID-nya tetap sama. */
    private fun formHabit(original: Habit): Habit {
        val days = selectedDays()
        return original.copy(
            categoryId = selectedCategoryId(),
            name = etName.text.toString().trim(),
            description = etDescription.text.toString().trim(),
            icon = selectedIcon,
            dailyTarget = etTarget.text.toString().toIntOrNull() ?: 0,
            unit = selectedUnit,
            frequency = if (days == original.activeDays) {
                original.frequency
            } else {
                frequencyOf(days)
            },
            activeDays = days
        )
    }

    private fun hasChanges(): Boolean {
        val habit = HabitRepository.habit(habitId) ?: return false
        val reminder = HabitRepository.reminder(habitId)
        return formHabit(habit) != habit ||
                switchReminder.isChecked != (reminder?.isActive == true) ||
                reminderTime != (reminder?.time ?: DEFAULT_TIME)
    }

    /** Memeriksa isian, menyimpan, lalu kembali ke halaman sebelumnya. */
    private fun saveHabit() {
        if (isDone) return
        val original = HabitRepository.habit(habitId) ?: return
        val updated = formHabit(original)

        if (updated.name.isEmpty()) {
            findViewById<View>(R.id.tvNameError).isVisible = true
            etName.requestFocus()
            return
        }
        if (updated.dailyTarget < 1) {
            showMessage(R.string.add_target_error)
            etTarget.requestFocus()
            return
        }
        if (updated.activeDays.isEmpty()) {
            showMessage(R.string.add_days_error)
            return
        }

        isDone = true
        HabitRepository.updateHabit(updated, reminderTime, switchReminder.isChecked)
        showMessage(R.string.edit_saved)
        finish()
    }

    private fun confirmDelete() {
        if (isDone || dialog?.isShowing == true) return
        val habit = HabitRepository.habit(habitId) ?: return

        dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.delete_message, habit.name))
            .setNegativeButton(R.string.delete_cancel, null)
            .setPositiveButton(R.string.delete_confirm) { _, _ -> deleteHabit(habit.id) }
            .show()
    }

    /** Menghapus lalu kembali ke daftar kebiasaan (My Habits). */
    private fun deleteHabit(id: Int) {
        isDone = true
        HabitRepository.deleteHabit(id)
        showMessage(R.string.delete_done)
        // Urutan halaman menjadi Home -> My Habits, sehingga halaman detail
        // milik kebiasaan yang sudah dihapus ikut tertutup
        val home = Intent(this, HomeActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivities(arrayOf(home, Intent(this, MyHabitsActivity::class.java)))
        finish()
    }

    // ---------- Alat bantu ----------

    private fun onClick(@IdRes viewId: Int, action: () -> Unit) {
        findViewById<View>(viewId).setOnClickListener { action() }
    }

    private fun showMessage(@StringRes message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    /** ID sesuai tabel KATEGORI. */
    private fun selectedCategoryId(): Int =
        CATEGORY_CHIPS.firstOrNull { it.first == chipGroup.checkedChipId }?.second ?: 1

    @IdRes
    private fun chipOf(categoryId: Int): Int =
        CATEGORY_CHIPS.firstOrNull { it.second == categoryId }?.first ?: R.id.chipHealth

    private fun selectedDays(): Set<Int> = DAY_BOXES
        .filter { (id, _) -> findViewById<CheckBox>(id).isChecked }
        .map { it.second }
        .toSet()

    /** Nilai kolom frekuensi berdasarkan hari yang dipilih. */
    private fun frequencyOf(days: Set<Int>): String = when (days) {
        (Calendar.SUNDAY..Calendar.SATURDAY).toSet() -> "Every Day"
        (Calendar.MONDAY..Calendar.FRIDAY).toSet() -> "Weekdays"
        else -> "Custom"
    }

    companion object {
        private const val EXTRA_HABIT_ID = "habit_id"
        private const val KEY_HABIT = "habit"
        private const val KEY_ICON = "icon"
        private const val KEY_UNIT = "unit"
        private const val KEY_TIME = "time"
        private const val KEY_ALL_ICONS = "all_icons"
        private const val TAG_TIME_PICKER = "time_picker"
        private const val DEFAULT_TIME = "08:00"
        private const val MAX_TARGET = 999
        private const val ICONS_PER_ROW = 4
        private const val MAIN_ICONS = 8

        /** Nilai ikon_kebiasaan dan namanya. Delapan pertama sesuai desain. */
        private val ICONS = listOf(
            "water" to R.string.icon_water,
            "fitness" to R.string.icon_fitness,
            "book" to R.string.icon_book,
            "meditation" to R.string.icon_meditation,
            "sleep" to R.string.icon_sleep,
            "beverage" to R.string.icon_beverage,
            "run" to R.string.icon_run,
            "nutrition" to R.string.icon_nutrition,
            "apple" to R.string.icon_apple
        )

        /** Nilai satuan_target yang disimpan dan tulisan pada menu. */
        private val UNITS = listOf(
            "Mins" to R.string.unit_minutes,
            "Hours" to R.string.unit_hours,
            "Glasses" to R.string.unit_glasses,
            "Pages" to R.string.unit_pages,
            "Times" to R.string.unit_times,
            "Night" to R.string.unit_night
        )

        private val CATEGORY_CHIPS = listOf(
            R.id.chipHealth to 1,
            R.id.chipFitness to 2,
            R.id.chipProductivity to 3,
            R.id.chipMindfulness to 4,
            R.id.chipWellness to 5,
            R.id.chipLifestyle to 6
        )

        private val DAY_BOXES = listOf(
            R.id.cbMon to Calendar.MONDAY,
            R.id.cbTue to Calendar.TUESDAY,
            R.id.cbWed to Calendar.WEDNESDAY,
            R.id.cbThu to Calendar.THURSDAY,
            R.id.cbFri to Calendar.FRIDAY,
            R.id.cbSat to Calendar.SATURDAY,
            R.id.cbSun to Calendar.SUNDAY
        )

        /** Dipakai halaman lain untuk mengedit sebuah kebiasaan. */
        fun open(context: Context, habitId: Int) {
            context.startActivity(
                Intent(context, EditHabitActivity::class.java)
                    .putExtra(EXTRA_HABIT_ID, habitId)
            )
        }
    }
}