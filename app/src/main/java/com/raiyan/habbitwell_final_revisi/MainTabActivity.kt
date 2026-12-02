package com.raiyan.habbitwell_final_revisi

import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.IdRes
import androidx.annotation.LayoutRes
import androidx.annotation.StringRes
import androidx.core.content.res.ResourcesCompat

/**
 * Dasar halaman yang memiliki header dan menu bawah.
 * Layoutnya wajib memuat view_header dan view_bottom_nav.
 */
abstract class MainTabActivity : BaseActivity() {

    /** ID menu bawah yang ditandai aktif pada halaman ini. */
    @get:IdRes
    protected abstract val activeNavId: Int

    protected fun setTabScreen(@LayoutRes layoutId: Int, @StringRes titleId: Int) {
        setScreen(layoutId)
        setupHeader(titleId)
        setupBottomNav()
    }

    override fun onResume() {
        super.onResume()
        if (findViewById<View?>(R.id.ivHeaderAvatar) != null) refreshHeaderAvatar()
    }

    private fun setupHeader(@StringRes titleId: Int) {
        findViewById<TextView>(R.id.tvHeaderTitle).setText(titleId)
        refreshHeaderAvatar()

        findViewById<View>(R.id.ivHeaderAvatar).setOnClickListener {
            openTab(ProfileActivity::class.java)
        }
        findViewById<View>(R.id.ivHeaderSearch).setOnClickListener { onHeaderSearch() }
        findViewById<View>(R.id.ivHeaderFilter).setOnClickListener { onHeaderFilter() }
    }

    protected fun refreshHeaderAvatar() {
        val avatar = findViewById<ImageView>(R.id.ivHeaderAvatar) ?: return
        val photo = UserSession.getPhotoUri(this)
        if (photo.isNotEmpty()) {
            runCatching { avatar.setImageURI(Uri.parse(photo)) }
                .onFailure { avatar.setImageResource(R.drawable.img_avatar_placeholder) }
        } else {
            avatar.setImageResource(R.drawable.img_avatar_placeholder)
        }
    }

    protected open fun onHeaderSearch() {
        val intent = Intent(this, MyHabitsActivity::class.java)
        intent.putExtra(EXTRA_FOCUS_SEARCH, true)
        intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        startActivity(intent)
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
        if (this !is HomeActivity && this !is MyHabitsActivity) {
            finish()
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    protected open fun onHeaderFilter() {
        android.widget.Toast.makeText(this, R.string.profile_coming_soon, android.widget.Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val EXTRA_FOCUS_SEARCH = "focus_search"
    }

    private fun setupBottomNav() {
        val menu = mapOf<Int, Class<out MainTabActivity>>(
            R.id.navHome to HomeActivity::class.java,
            R.id.navHabits to MyHabitsActivity::class.java,
            R.id.navStatistics to StatisticsActivity::class.java,
            R.id.navAchievements to AchievementsActivity::class.java,
            R.id.navProfile to ProfileActivity::class.java
        )

        menu.forEach { (itemId, target) ->
            val item = findViewById<ViewGroup>(itemId)
            val isActive = itemId == activeNavId

            // Status "selected" otomatis mengubah warna, ikon, dan latar menu
            item.isSelected = isActive

            // Anak ke-2 (indeks 1) adalah tulisan menu
            val label = item.getChildAt(1) as TextView
            val font = if (isActive) R.font.inter_bold else R.font.inter_medium
            label.typeface = ResourcesCompat.getFont(this, font)

            item.setOnClickListener { openTab(target) }
        }
    }

    protected fun openTab(target: Class<out MainTabActivity>) {
        // Halaman yang sedang dibuka tidak perlu dibuka lagi
        if (target == javaClass) return

        val intent = Intent(this, target)
        intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)

        val toHome = target == HomeActivity::class.java
        if (toHome) {
            // Kembali ke Home yang sudah ada, halaman di atasnya ditutup
            intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        startActivity(intent)
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)

        // Urutan halaman selalu: Home -> satu halaman menu lain
        if (!toHome && this !is HomeActivity) {
            finish()
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}