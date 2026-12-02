package com.raiyan.habbitwell_final_revisi

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.CheckBox
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class LoginActivity : BaseActivity() {

    private lateinit var tilEmail: TextInputLayout
    private lateinit var tilPassword: TextInputLayout
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var cbRemember: CheckBox

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen(R.layout.activity_login)

        tilEmail = findViewById(R.id.tilEmail)
        tilPassword = findViewById(R.id.tilPassword)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        cbRemember = findViewById(R.id.cbRemember)

        // Isi otomatis email jika sebelumnya memilih "Remember Me"
        val rememberedEmail = UserSession.getRememberedEmail(this)
        if (savedInstanceState == null && rememberedEmail.isNotEmpty()) {
            etEmail.setText(rememberedEmail)
            cbRemember.isChecked = true
        }

        etEmail.doAfterTextChanged { tilEmail.showError(null) }
        etPassword.doAfterTextChanged { tilPassword.showError(null) }

        etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                login()
                true
            } else {
                false
            }
        }

        findViewById<View>(R.id.btnLogin).setOnClickListener { login() }

        findViewById<View>(R.id.tvSignUp).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun login() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()

        val emailMessage = emailError(email)
        val passwordMessage =
            if (password.isEmpty()) R.string.error_password_empty else null

        tilEmail.showError(emailMessage)
        tilPassword.showError(passwordMessage)
        if (emailMessage != null || passwordMessage != null) return

        when (UserSession.login(this, email, password)) {
            UserSession.LoginResult.Success -> {
                UserSession.setRememberedEmail(this, if (cbRemember.isChecked) email else "")
                openHome()
            }

            UserSession.LoginResult.WrongPassword -> {
                tilPassword.showError(R.string.error_login_invalid)
            }

            UserSession.LoginResult.NotFound -> {
                tilEmail.showError(R.string.error_account_not_found)
            }
        }
    }
}