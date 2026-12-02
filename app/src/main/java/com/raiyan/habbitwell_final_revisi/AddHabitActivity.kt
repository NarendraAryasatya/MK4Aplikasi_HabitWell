package com.raiyan.habbitwell_final_revisi

import android.os.Bundle
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.util.Calendar
import java.util.Locale

/** Formulir untuk menambahkan kebiasaan baru. */
class AddHabitActivity : BaseActivity() {

    private lateinit var etName: EditText
    private lateinit var etDescription: EditText
    private lateinit var etTarget: EditText
    private lateinit var chipGroup: ChipGroup
    private lateinit var groupFrequency: RadioGroup
    private lateinit var switchReminder: MaterialSwitch

    // Pilihan yang tidak disimpan otomatis oleh Android saat layar diputar
    private var selectedIcon = "meditation"
    private var unitIndex = 0
    private var reminderTime = "08:00"

    private var isSaved = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen(R.layout.activity_add_habit)

        savedInstanceState?.let {
            selectedIcon = it.getString(KEY_ICON) ?: selectedIcon
            unitIndex = it.getInt(KEY_UNIT, unitIndex)
            reminderTime = it.getString(KEY_TIME) ?: reminderTime
        }

        etName = findViewById(R.id.etName)
        etDescription = findViewById(R.id.etDescription)
        etTarget = findViewById(R.id.etTarget)
        chipGroup = findViewById(R.id.chipGroupCategory)
        groupFrequency = findViewById(R.id.groupFrequency)
        switchReminder = findViewById(R.id.switchReminder)

        setUpName()
        setUpIcons()
        setUpTarget()
        setUpFrequency()
        setUpReminder()

        // Save di atas dan Save Habit di bawah memakai fungsi yang sama
        findViewById<View>(R.id.btnSaveTop).setOnClickListener { saveHabit() }
        findViewById<View>(R.id.btnSave).setOnClickListener { saveHabit() }
        findViewById<View>(R.id.btnClose).setOnClickListener { finish() }
        findViewById<View>(R.id.btnCancel).setOnClickListener { finish() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_ICON, selectedIcon)
        outState.putInt(KEY_UNIT, unitIndex)
        outState.putString(KEY_TIME, reminderTime)
    }

    /** Tanda centang muncul jika nama sudah diisi. */
    private fun setUpName() {
        etName.doAfterTextChanged { text ->
            val filled = !text.isNullOrBlank()
            val icon = if (filled) R.drawable.ic_check_circle else 0
            etName.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, icon, 0)
            if (filled) findViewById<View>(R.id.tvNameError).isVisible = false
        }
    }

    private fun setUpIcons() {
        val list = findViewById<LinearLayout>(R.id.iconList)
        ICONS.forEach { (key, label) ->
            val button = layoutInflater
                .inflate(R.layout.item_icon_choice, list, false) as ImageButton
            button.setImageResource(habitIconRes(key))
            button.contentDescription = getString(label)
            button.isSelected = key == selectedIcon
            button.setOnClickListener {
                selectedIcon = key
                for (i in 0 until list.childCount) {
                    list.getChildAt(i).isSelected = list.getChildAt(i) == button
                }
            }
            list.addView(button)
        }

        // "More Icons" menggeser daftar ke ikon berikutnya
        findViewById<View>(R.id.tvMoreIcons).setOnClickListener {
            findViewById<HorizontalScrollView>(R.id.scrollIcons)
                .smoothScrollTo(list.width, 0)
        }
    }

    private fun setUpTarget() {
        findViewById<View>(R.id.btnTargetLess).setOnClickListener { changeTarget(-1) }
        findViewById<View>(R.id.btnTargetMore).setOnClickListener { changeTarget(1) }

        showUnit()
        findViewById<View>(R.id.boxUnit).setOnClickListener { showUnitMenu(it) }
    }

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
            unitIndex = item.itemId
            showUnit()
            true
        }
        menu.show()
    }

    private fun showUnit() {
        findViewById<TextView>(R.id.tvUnit).setText(UNITS[unitIndex].second)
    }

    /** Pilihan hari hanya tampil untuk frekuensi Custom. */
    private fun setUpFrequency() {
        val layoutDays = findViewById<View>(R.id.layoutDays)
        layoutDays.isVisible = groupFrequency.checkedRadioButtonId == R.id.rbCustom
        groupFrequency.setOnCheckedChangeListener { _, checkedId ->
            layoutDays.isVisible = checkedId == R.id.rbCustom
        }
    }

    private fun setUpReminder() {
        showReminderTime()
        updateReminderState(switchReminder.isChecked)
        switchReminder.setOnCheckedChangeListener { _, isChecked ->
            updateReminderState(isChecked)
        }
        findViewById<View>(R.id.tvReminderTime).setOnClickListener { showTimePicker() }

        // Sambungkan kembali pemilih jam jika layar diputar saat sedang terbuka
        val openPicker = supportFragmentManager.findFragmentByTag(TAG_TIME_PICKER)
        if (openPicker is MaterialTimePicker) listenToPicker(openPicker)
    }

    /** Jam pengingat tidak bisa diubah jika pengingat dimatikan. */
    private fun updateReminderState(enabled: Boolean) {
        val time = findViewById<View>(R.id.tvReminderTime)
        time.isEnabled = enabled
        time.alpha = if (enabled) 1f else 0.4f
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
            showReminderTime()
        }
    }

    private fun showReminderTime() {
        findViewById<TextView>(R.id.tvReminderTime).text =
            DateUtils.displayTime(reminderTime)
    }

    /** Memeriksa isian, menyimpan, lalu kembali ke halaman sebelumnya. */
    private fun saveHabit() {
        if (isSaved) return

        val name = etName.text.toString().trim()
        if (name.isEmpty()) {
            findViewById<View>(R.id.tvNameError).isVisible = true
            findViewById<ScrollView>(R.id.scrollForm).smoothScrollTo(0, 0)
            etName.requestFocus()
            return
        }

        val target = etTarget.text.toString().toIntOrNull() ?: 0
        if (target < 1) {
            showMessage(R.string.add_target_error)
            etTarget.requestFocus()
            return
        }

        val days = selectedDays()
        if (days.isEmpty()) {
            showMessage(R.string.add_days_error)
            return
        }

        isSaved = true
        HabitRepository.addHabit(
            categoryId = selectedCategoryId(),
            name = name,
            description = etDescription.text.toString().trim(),
            icon = selectedIcon,
            dailyTarget = target,
            unit = UNITS[unitIndex].first,
            frequency = selectedFrequency(),
            activeDays = days,
            reminderTime = if (switchReminder.isChecked) reminderTime else null
        )

        val message = if (DateUtils.todayDayOfWeek() in days) {
            R.string.add_saved
        } else {
            R.string.add_saved_other_day
        }
        showMessage(message)
        finish()
    }

    /** ID sesuai tabel KATEGORI. */
    private fun selectedCategoryId(): Int = when (chipGroup.checkedChipId) {
        R.id.chipFitness -> 2
        R.id.chipProductivity -> 3
        R.id.chipMindfulness -> 4
        R.id.chipWellness -> 5
        R.id.chipLifestyle -> 6
        else -> 1
    }

    private fun selectedFrequency(): String = when (groupFrequency.checkedRadioButtonId) {
        R.id.rbWeekdays -> "Weekdays"
        R.id.rbCustom -> "Custom"
        else -> "Every Day"
    }

    private fun selectedDays(): Set<Int> = when (groupFrequency.checkedRadioButtonId) {
        R.id.rbWeekdays -> (Calendar.MONDAY..Calendar.FRIDAY).toSet()
        R.id.rbCustom -> DAY_BOXES
            .filter { (id, _) -> findViewById<CheckBox>(id).isChecked }
            .map { it.second }
            .toSet()
        else -> (Calendar.SUNDAY..Calendar.SATURDAY).toSet()
    }

    private fun showMessage(@StringRes message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private companion object {
        const val KEY_ICON = "icon"
        const val KEY_UNIT = "unit"
        const val KEY_TIME = "time"
        const val TAG_TIME_PICKER = "time_picker"
        const val MAX_TARGET = 999

        /** Nilai ikon_kebiasaan dan namanya. */
        val ICONS = listOf(
            "water" to R.string.icon_water,
            "fitness" to R.string.icon_fitness,
            "meditation" to R.string.icon_meditation,
            "book" to R.string.icon_book,
            "sleep" to R.string.icon_sleep,
            "apple" to R.string.icon_apple,
            "beverage" to R.string.icon_beverage,
            "run" to R.string.icon_run,
            "nutrition" to R.string.icon_nutrition
        )

        /** Nilai satuan_target yang disimpan dan tulisan pada menu. */
        val UNITS = listOf(
            "Mins" to R.string.unit_minutes,
            "Hours" to R.string.unit_hours,
            "Glasses" to R.string.unit_glasses,
            "Pages" to R.string.unit_pages,
            "Times" to R.string.unit_times,
            "Night" to R.string.unit_night
        )

        val DAY_BOXES = listOf(
            R.id.cbMon to Calendar.MONDAY,
            R.id.cbTue to Calendar.TUESDAY,
            R.id.cbWed to Calendar.WEDNESDAY,
            R.id.cbThu to Calendar.THURSDAY,
            R.id.cbFri to Calendar.FRIDAY,
            R.id.cbSat to Calendar.SATURDAY,
            R.id.cbSun to Calendar.SUNDAY
        )
    }
}