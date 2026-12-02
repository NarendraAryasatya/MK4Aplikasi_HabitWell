package com.raiyan.habbitwell_final_revisi

import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class EditProfileActivity : BaseActivity() {

    private var selectedPhotoUri: String = ""

    private val pickPhoto = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) { }
            selectedPhotoUri = uri.toString()
            findViewById<ImageView>(R.id.ivEditAvatar).setImageURI(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen(R.layout.activity_edit_profile)

        val etName = findViewById<TextInputEditText>(R.id.etName)
        val etEmail = findViewById<TextInputEditText>(R.id.etEmail)
        val etOld = findViewById<TextInputEditText>(R.id.etOldPassword)
        val etNew = findViewById<TextInputEditText>(R.id.etNewPassword)
        val etConfirm = findViewById<TextInputEditText>(R.id.etConfirm)
        val tilName = findViewById<TextInputLayout>(R.id.tilName)
        val tilEmail = findViewById<TextInputLayout>(R.id.tilEmail)
        val tilOld = findViewById<TextInputLayout>(R.id.tilOldPassword)
        val tilNew = findViewById<TextInputLayout>(R.id.tilNewPassword)
        val tilConfirm = findViewById<TextInputLayout>(R.id.tilConfirm)

        etName.setText(UserSession.getName(this))
        etEmail.setText(UserSession.getEmail(this))
        selectedPhotoUri = UserSession.getPhotoUri(this)
        if (selectedPhotoUri.isNotEmpty()) {
            runCatching { findViewById<ImageView>(R.id.ivEditAvatar).setImageURI(Uri.parse(selectedPhotoUri)) }
        }

        listOf(tilName to etName, tilEmail to etEmail, tilOld to etOld, tilNew to etNew, tilConfirm to etConfirm).forEach { (til, et) ->
            et.doAfterTextChanged { til.showError(null) }
        }

        findViewById<android.view.View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<android.view.View>(R.id.btnPickPhoto).setOnClickListener { pickPhoto.launch(arrayOf("image/*")) }
        findViewById<android.view.View>(R.id.ivEditAvatar).setOnClickListener { pickPhoto.launch(arrayOf("image/*")) }

        findViewById<android.view.View>(R.id.btnSave).setOnClickListener {
            val name = etName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val oldPw = etOld.text.toString()
            val newPw = etNew.text.toString()
            val confirm = etConfirm.text.toString()

            val nameErr = if (name.isEmpty()) R.string.error_name_empty else null
            val emailErr = emailError(email)
            tilName.showError(nameErr)
            tilEmail.showError(emailErr)

            var hasErr = nameErr != null || emailErr != null
            val currentEmail = UserSession.getEmail(this)
            val changingPassword = oldPw.isNotEmpty() || newPw.isNotEmpty() || confirm.isNotEmpty()

            if (changingPassword) {
                val oldErr = if (oldPw.isEmpty()) R.string.error_password_empty else if (!UserSession.verifyPassword(this, currentEmail, oldPw)) R.string.error_old_password else null
                val newErr = when {
                    newPw.isEmpty() -> R.string.error_password_empty
                    newPw.length < 8 -> R.string.error_password_short
                    else -> null
                }
                val confirmErr = when {
                    confirm.isEmpty() -> R.string.error_confirm_empty
                    confirm != newPw -> R.string.error_confirm_mismatch
                    else -> null
                }
                tilOld.showError(oldErr); tilNew.showError(newErr); tilConfirm.showError(confirmErr)
                hasErr = hasErr || oldErr != null || newErr != null || confirmErr != null
            }

            if (hasErr) return@setOnClickListener

            val ok = UserSession.updateProfile(this, currentEmail, name, email, if (changingPassword) newPw else null)
            if (!ok) {
                tilEmail.showError(R.string.error_email_exists)
                return@setOnClickListener
            }
            UserSession.setPhotoUri(this, selectedPhotoUri)
            Toast.makeText(this, R.string.profile_saved, Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
