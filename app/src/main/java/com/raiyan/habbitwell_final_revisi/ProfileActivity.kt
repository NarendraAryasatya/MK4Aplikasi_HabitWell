package com.raiyan.habbitwell_final_revisi

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class ProfileActivity : MainTabActivity() {

    override val activeNavId = R.id.navProfile

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTabScreen(R.layout.activity_profile, R.string.title_profile)

        findViewById<android.view.View>(R.id.btnEditProfile).setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }
        findViewById<android.view.View>(R.id.rowLogout).setOnClickListener {
            UserSession.logout(this)
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        findViewById<TextView>(R.id.tvProfileName).text = UserSession.getName(this).ifEmpty { "User" }
        findViewById<TextView>(R.id.tvProfileEmail).text = UserSession.getEmail(this)
        val avatar = findViewById<ImageView>(R.id.ivProfileAvatar)
        val photo = UserSession.getPhotoUri(this)
        if (photo.isNotEmpty()) runCatching { avatar.setImageURI(Uri.parse(photo)) }
        else avatar.setImageResource(R.drawable.img_avatar_placeholder)

        findViewById<TextView>(R.id.tvProfileHabitsDone).text = HabitRepository.totalCompletedLogs().toString()
        val streak = HabitRepository.currentStreak()
        findViewById<TextView>(R.id.tvProfileStreak).text = "$streak Days"
        val badges = BadgeRepository.all()
        val unlocked = badges.count { it.unlocked }
        findViewById<TextView>(R.id.tvProfileBadges).text = "$unlocked/${badges.size}"

        val activeReminders = HabitRepository.reminders().count { it.isActive }
        val container = findViewById<LinearLayout>(R.id.menuContainer)
        container.removeAllViews()
        val inflater = LayoutInflater.from(this)

        data class MenuItem(val icon: Int, val title: Int, val desc: Int, val badge: String? = null, val action: () -> Unit)
        val items = listOf(
            MenuItem(R.drawable.ic_account, R.string.profile_account_info, R.string.profile_account_info_desc) { startActivity(Intent(this, EditProfileActivity::class.java)) },
            MenuItem(R.drawable.ic_bell_ring, R.string.profile_notifications, R.string.profile_notifications_desc, getString(R.string.profile_active_count, activeReminders)) { startActivity(Intent(this, RemindersActivity::class.java)) },
            MenuItem(R.drawable.ic_paint, R.string.profile_appearance, R.string.profile_appearance_desc) { comingSoon() },
            MenuItem(R.drawable.ic_backup, R.string.profile_backup, R.string.profile_backup_desc) { comingSoon() },
            MenuItem(R.drawable.ic_export, R.string.profile_export, R.string.profile_export_desc) { comingSoon() },
            MenuItem(R.drawable.ic_help, R.string.profile_help, R.string.profile_help_desc) { comingSoon() },
            MenuItem(R.drawable.ic_info, R.string.profile_about, R.string.profile_about_desc) { comingSoon() },
        )

        var section: Int? = null
        items.forEachIndexed { index, item ->
            val sectionRes = when (index) {
                0 -> R.string.profile_account_settings
                3 -> R.string.profile_wellness_data
                5 -> R.string.profile_support
                else -> null
            }
            if (sectionRes != null && sectionRes != section) {
                section = sectionRes
                val label = TextView(this).apply {
                    text = getString(sectionRes)
                    setTextColor(getColor(R.color.text_hint))
                    textSize = 11f
                    typeface = androidx.core.content.res.ResourcesCompat.getFont(this@ProfileActivity, R.font.inter_semibold)
                    letterSpacing = 0.05f
                    setPadding(0, dp(18), 0, dp(2))
                }
                container.addView(label)
            }
            val row = inflater.inflate(R.layout.item_profile_menu, container, false)
            row.findViewById<ImageView>(R.id.ivMenuIcon).setImageResource(item.icon)
            row.findViewById<TextView>(R.id.tvMenuTitle).setText(item.title)
            row.findViewById<TextView>(R.id.tvMenuDesc).setText(item.desc)
            val badge = row.findViewById<TextView>(R.id.tvMenuBadge)
            if (item.badge != null) { badge.visibility = android.view.View.VISIBLE; badge.text = item.badge } else badge.visibility = android.view.View.GONE
            row.setOnClickListener { item.action() }
            container.addView(row)
        }
    }

    private fun comingSoon() {
        Toast.makeText(this, R.string.profile_coming_soon, Toast.LENGTH_SHORT).show()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}