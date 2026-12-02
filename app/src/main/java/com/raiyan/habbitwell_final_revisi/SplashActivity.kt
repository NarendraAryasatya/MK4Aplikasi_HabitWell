package com.raiyan.habbitwell_final_revisi

import android.content.Intent
import android.os.Bundle
import android.view.View

class SplashActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (UserSession.isLoggedIn(this)) {
            openHome()
            return
        }
        setScreen(R.layout.activity_splash)

        findViewById<View>(R.id.btnNext).setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            // Tutup Splash agar tombol Back di Login tidak kembali ke sini
            finish()
        }
    }
}