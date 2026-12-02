package com.raiyan.habbitwell_final_revisi

import android.app.Activity
import android.content.Intent
import android.util.Patterns
import androidx.annotation.StringRes
import com.google.android.material.textfield.TextInputLayout

/** Menampilkan pesan kesalahan di bawah input. Isi null untuk menghapusnya. */
fun TextInputLayout.showError(@StringRes message: Int?) {
    if (message == null) {
        error = null
        isErrorEnabled = false
    } else {
        error = context.getString(message)
    }
}

/** Mengembalikan pesan kesalahan, atau null jika email benar. */
@StringRes
fun emailError(email: String): Int? = when {
    email.isEmpty() -> R.string.error_email_empty
    !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> R.string.error_email_invalid
    else -> null
}

/** Membuka Home dan menutup semua halaman Login/Register. */
fun Activity.openHome() {
    val intent = Intent(this, HomeActivity::class.java)
    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    startActivity(intent)
}