package com.raiyan.habbitwell_final_revisi

/*
 * Bentuk data mengikuti tabel pada ERD.
 * Tanggal disimpan sebagai "yyyy-MM-dd" dan jam sebagai "HH:mm", sama seperti MySQL.
 */

/** Tabel KATEGORI */
data class Category(
    val id: Int,
    val name: String
)

/** Tabel KEBIASAAN */
data class Habit(
    val id: Int,
    val categoryId: Int,
    val name: String,
    val description: String,
    val icon: String,
    val dailyTarget: Int,
    val unit: String,
    val frequency: String,
    /** Hari aktif memakai angka Calendar: 1 = Minggu ... 7 = Sabtu */
    val activeDays: Set<Int>,
    val isActive: Boolean,
    val createdDate: String
)

/** Tabel CATATAN_KEBIASAAN: satu baris untuk setiap pencatatan */
data class HabitLog(
    val id: Int,
    val habitId: Int,
    val date: String,
    val time: String,
    val amount: Int
)

/** Tabel PENGINGAT */
data class Reminder(
    val id: Int,
    val habitId: Int,
    val time: String,
    val isActive: Boolean,
    /** Hari aktif memakai angka Calendar: 1 = Minggu ... 7 = Sabtu */
    val days: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7),
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true
)