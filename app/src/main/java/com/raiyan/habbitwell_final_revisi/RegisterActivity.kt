package com.raiyan.habbitwell_final_revisi

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.CheckBox
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class RegisterActivity : BaseActivity() {

    private lateinit var tilName: TextInputLayout
    private lateinit var tilEmail: TextInputLayout
    private lateinit var tilPassword: TextInputLayout
    private lateinit var tilConfirm: TextInputLayout
    private lateinit var etName: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var etConfirm: TextInputEditText
    private lateinit var cbTerms: CheckBox
    private lateinit var tvTermsError: TextView
    private lateinit var tvStrength: TextView
    private lateinit var strengthBars: List<View>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen(R.layout.activity_register)

        tilName = findViewById(R.id.tilName)
        tilEmail = findViewById(R.id.tilEmail)
        tilPassword = findViewById(R.id.tilPassword)
        tilConfirm = findViewById(R.id.tilConfirm)
        etName = findViewById(R.id.etName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirm = findViewById(R.id.etConfirm)
        cbTerms = findViewById(R.id.cbTerms)
        tvTermsError = findViewById(R.id.tvTermsError)
        tvStrength = findViewById(R.id.tvStrength)
        strengthBars = listOf(
            findViewById<View>(R.id.strengthBar1),
            findViewById<View>(R.id.strengthBar2),
            findViewById<View>(R.id.strengthBar3),
            findViewById<View>(R.id.strengthBar4)
        )

        etName.doAfterTextChanged { tilName.showError(null) }
        etEmail.doAfterTextChanged { tilEmail.showError(null) }
        etPassword.doAfterTextChanged {
            tilPassword.showError(null)
            updateStrength(it.toString())
        }
        etConfirm.doAfterTextChanged { tilConfirm.showError(null) }
        cbTerms.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) tvTermsError.isVisible = false
        }

        etConfirm.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                register()
                true
            } else {
                false
            }
        }

        findViewById<View>(R.id.btnCreate).setOnClickListener { register() }

        // Kembali ke Login
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.tvLogin).setOnClickListener { finish() }
    }

    private fun updateStrength(password: String) {
        val score = passwordScore(password)

        strengthBars.forEachIndexed { index, bar ->
            val color = if (index < score) R.color.primary else R.color.strength_empty
            bar.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(this, color))
        }

        tvStrength.setText(
            when (score) {
                0 -> R.string.strength_level_empty
                1 -> R.string.strength_level_weak
                2 -> R.string.strength_level_fair
                3 -> R.string.strength_level_good
                else -> R.string.strength_level_strong
            }
        )
    }

    /** 0 = kosong, 4 = paling kuat. */
    private fun passwordScore(password: String): Int {
        if (password.isEmpty()) return 0

        var score = 0
        if (password.length >= MIN_PASSWORD_LENGTH) score++
        if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
        if (password.any { it.isDigit() }) score++
        if (password.any { !it.isLetterOrDigit() }) score++
        return score.coerceAtLeast(1)
    }

    private fun register() {
        val name = etName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()
        val confirm = etConfirm.text.toString()

        val nameMessage = if (name.isEmpty()) R.string.error_name_empty else null
        val emailMessage = emailError(email)
        val passwordMessage = when {
            password.isEmpty() -> R.string.error_password_empty
            password.length < MIN_PASSWORD_LENGTH -> R.string.error_password_short
            else -> null
        }
        val confirmMessage = when {
            confirm.isEmpty() -> R.string.error_confirm_empty
            confirm != password -> R.string.error_confirm_mismatch
            else -> null
        }

        tilName.showError(nameMessage)
        tilEmail.showError(emailMessage)
        tilPassword.showError(passwordMessage)
        tilConfirm.showError(confirmMessage)
        tvTermsError.isVisible = !cbTerms.isChecked

        val hasError = listOf(nameMessage, emailMessage, passwordMessage, confirmMessage)
            .any { it != null }
        if (hasError || !cbTerms.isChecked) return

        if (!UserSession.register(this, name, email, password)) {
            tilEmail.showError(R.string.error_email_exists)
            return
        }
        UserSession.setRememberedEmail(this, "")
        openHome()
    }

    private companion object {
        const val MIN_PASSWORD_LENGTH = 8
    }
}