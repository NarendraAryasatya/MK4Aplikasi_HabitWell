package com.raiyan.habbitwell_final_revisi

import android.content.Intent
import android.graphics.Color
import android.view.View
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.annotation.LayoutRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Dasar semua halaman HabitWell.
 * Setiap layout wajib memiliki view utama dengan id "main".
 */
abstract class BaseActivity : AppCompatActivity() {

    protected fun setScreen(@LayoutRes layoutId: Int) {
        HabitRepository.init(this)
        // Ikon status bar dan navigation bar tetap gelap walaupun HP memakai mode gelap
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT,
                Color.argb(128, 27, 27, 27)
            )
        )
        setContentView(layoutId)

        // Beri jarak agar isi tidak tertutup system bar, poni kamera, atau keyboard
        ViewCompat.setOnApplyWindowInsetsListener(findViewById<View>(R.id.main)) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                        WindowInsetsCompat.Type.displayCutout() or
                        WindowInsetsCompat.Type.ime()
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    @Suppress("DEPRECATION")
    override fun startActivity(intent: Intent) {
        super.startActivity(intent)
        overridePendingTransition(0, 0)
    }

    @Suppress("DEPRECATION")
    override fun finish() {
        super.finish()
        overridePendingTransition(0, 0)
    }
}