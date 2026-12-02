package com.raiyan.habbitwell_final_revisi

import androidx.annotation.DrawableRes

/** Gambar ikon berdasarkan kolom ikon_kebiasaan. */
@DrawableRes
fun habitIconRes(icon: String): Int = when (icon) {
    "water" -> R.drawable.ic_habit_water
    "fitness" -> R.drawable.ic_habit_fitness
    "book" -> R.drawable.ic_habit_book
    "sleep" -> R.drawable.ic_habit_sleep
    "apple" -> R.drawable.ic_habit_apple
    "beverage" -> R.drawable.ic_habit_beverage
    "run" -> R.drawable.ic_habit_run
    "nutrition" -> R.drawable.ic_habit_nutrition
    else -> R.drawable.ic_habit_meditation
}

/** Ikon kecil di samping keterangan capaian, berdasarkan satuan target. */
@DrawableRes
fun unitIconRes(unit: String): Int = when (unit) {
    "Glasses" -> R.drawable.ic_unit_glass
    "Mins", "Hours" -> R.drawable.ic_unit_time
    "Pages" -> R.drawable.ic_unit_page
    else -> R.drawable.ic_unit_other
}