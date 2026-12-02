package com.raiyan.habbitwell_final_revisi

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Alat bantu tanggal dan jam. */
object DateUtils {

    private fun dateFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun today(): String = daysAgo(0)

    fun daysAgo(days: Int): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -days)
        return dateFormat().format(calendar.time)
    }

    /** Menambah (atau mengurangi, jika negatif) jumlah hari dari sebuah tanggal. */
    fun addDays(date: String, days: Int): String {
        val parsed = dateFormat().parse(date) ?: return date
        val calendar = Calendar.getInstance()
        calendar.time = parsed
        calendar.add(Calendar.DAY_OF_YEAR, days)
        return dateFormat().format(calendar.time)
    }

    fun todayDayOfWeek(): Int = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)

    fun currentHour(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    /** Jam sekarang dalam bentuk "HH:mm". */
    fun currentTime(): String =
        SimpleDateFormat("HH:mm", Locale.US).format(Calendar.getInstance().time)

    /** Contoh: "Thu, Oct 24" */
    fun todayLabel(): String =
        SimpleDateFormat("EEE, MMM d", Locale.US).format(Calendar.getInstance().time)

    /** Tanggal Senin sampai Minggu pada minggu ini. */
    fun currentWeek(): List<String> {
        val daysSinceMonday = (todayDayOfWeek() + 5) % 7
        return (0..6).map { daysAgo(daysSinceMonday - it) }
    }

    /** Angka hari Calendar dari sebuah tanggal: 1 = Minggu ... 7 = Sabtu */
    fun dayOfWeek(date: String): Int {
        val parsed = dateFormat().parse(date) ?: return todayDayOfWeek()
        val calendar = Calendar.getInstance()
        calendar.time = parsed
        return calendar.get(Calendar.DAY_OF_WEEK)
    }

    /** Menampilkan tanggal dengan pola lain, misalnya "MMM d" menjadi "Oct 14". */
    fun format(date: String, pattern: String): String {
        val parsed = dateFormat().parse(date) ?: return date
        return SimpleDateFormat(pattern, Locale.US).format(parsed)
    }

    fun monthLabel(date: String = today()): String = format(date, "MMM yyyy")

    fun monthDays(date: String = today()): List<String> {
        val parsed = dateFormat().parse(date) ?: return emptyList()
        val cal = Calendar.getInstance().apply { time = parsed; set(Calendar.DAY_OF_MONTH, 1) }
        val max = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return (1..max).map { day ->
            Calendar.getInstance().apply {
                time = cal.time
                set(Calendar.DAY_OF_MONTH, day)
            }.let { dateFormat().format(it.time) }
        }
    }

    fun firstDayOffsetMonday(date: String = today()): Int {
        val parsed = dateFormat().parse(date) ?: return 0
        val cal = Calendar.getInstance().apply { time = parsed; set(Calendar.DAY_OF_MONTH, 1) }
        return (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    }

    fun daysInMonth(date: String = today()): Int = monthDays(date).size

    fun shortDayLabel(date: String): String = format(date, "EEE").take(1)

    /** Contoh: "08:05" menjadi "8:05 AM" */
    fun shortTime(time: String): String {
        val parsed = SimpleDateFormat("HH:mm", Locale.US).parse(time) ?: return time
        return SimpleDateFormat("h:mm a", Locale.US).format(parsed)
    }

    /** Contoh: "20:30" menjadi "08:30 PM" */
    fun displayTime(time: String): String {
        val parsed = SimpleDateFormat("HH:mm", Locale.US).parse(time) ?: return time
        return SimpleDateFormat("hh:mm a", Locale.US).format(parsed)
    }
}