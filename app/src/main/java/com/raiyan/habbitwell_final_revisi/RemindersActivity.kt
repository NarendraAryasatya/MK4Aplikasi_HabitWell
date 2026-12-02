package com.raiyan.habbitwell_final_revisi

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.switchmaterial.SwitchMaterial

class RemindersActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen(R.layout.activity_reminders)
        findViewById<android.view.View>(R.id.btnBack).setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        val container = findViewById<LinearLayout>(R.id.reminderList)
        container.removeAllViews()
        val habits = HabitRepository.allHabits()
        val inflater = LayoutInflater.from(this)
        val reminders = habits.map { h ->
            h to (HabitRepository.reminder(h.id) ?: Reminder(0, h.id, "08:00", false, h.activeDays))
        }
        val active = reminders.count { it.second.isActive }
        findViewById<TextView>(R.id.tvReminderSummary).text = getString(R.string.reminders_active, active, reminders.size)
        val next = reminders.filter { it.second.isActive }.minByOrNull { it.second.time }
        findViewById<TextView>(R.id.tvReminderNext).text = if (next == null) "No active reminders" else "Next prompt: ${next.first.name} at ${DateUtils.displayTime(next.second.time)}"

        reminders.forEach { (habit, reminder) ->
            val item = inflater.inflate(R.layout.item_reminder, container, false)
            item.findViewById<TextView>(R.id.tvReminderName).text = habit.name
            item.findViewById<TextView>(R.id.tvReminderTime).text = "${DateUtils.displayTime(reminder.time)} • ${if (habit.frequency == "Every Day") getString(R.string.reminder_every_day) else habit.frequency}"
            item.findViewById<android.widget.ImageView>(R.id.ivReminderIcon).setImageResource(habitIconRes(habit.icon))
            val sw = item.findViewById<SwitchMaterial>(R.id.swReminder)
            sw.setOnCheckedChangeListener(null)
            sw.isChecked = reminder.isActive
            sw.setOnCheckedChangeListener { _, checked ->
                HabitRepository.saveReminder(habit.id, reminder.time, reminder.days.ifEmpty { habit.activeDays }, reminder.soundEnabled, reminder.vibrationEnabled, checked)
                render()
            }
            container.addView(item)
        }

        if (reminders.isEmpty()) {
            val empty = TextView(this).apply {
                text = getString(R.string.habits_empty_desc)
                setTextColor(getColor(R.color.text_secondary))
                textSize = 14f
                setPadding(0, dp(24), 0, 0)
                gravity = android.view.Gravity.CENTER
            }
            container.addView(empty)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}