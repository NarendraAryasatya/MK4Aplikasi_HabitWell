package com.raiyan.habbitwell_final_revisi

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.progressindicator.LinearProgressIndicator

class AchievementsActivity : MainTabActivity() {

    override val activeNavId = R.id.navAchievements

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTabScreen(R.layout.activity_achievements, R.string.nav_achievements)
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        val badges = BadgeRepository.all()
        val unlocked = badges.count { it.unlocked }
        val total = badges.size
        val pct = HabitRepository.percentOf(unlocked, total)
        findViewById<TextView>(R.id.tvAchCount).text = getString(R.string.ach_unlocked_count, unlocked, total)
        findViewById<TextView>(R.id.tvAchPercent).text = getString(R.string.percent_value, pct)
        findViewById<LinearProgressIndicator>(R.id.progressAch).setProgressCompat(pct, true)

        val next = badges.firstOrNull { !it.unlocked }
        findViewById<TextView>(R.id.tvAchNext).text = if (next == null) "All badges unlocked!" else getString(R.string.ach_next, next.def.title)

        val container = findViewById<LinearLayout>(R.id.badgeContainer)
        container.removeAllViews()
        val inflater = LayoutInflater.from(this)
        badges.forEach { badge ->
            val item = inflater.inflate(R.layout.item_badge, container, false)
            item.findViewById<android.view.View>(R.id.badgeRoot).setBackgroundResource(
                if (badge.unlocked) R.drawable.bg_achievement_unlocked else R.drawable.bg_achievement_locked
            )
            item.findViewById<TextView>(R.id.tvBadgeTitle).text = badge.def.title
            item.findViewById<TextView>(R.id.tvBadgeDesc).text = badge.def.description
            val status = item.findViewById<TextView>(R.id.tvBadgeStatus)
            status.text = if (badge.unlocked) "Unlocked" else "${badge.progress}/${badge.def.target}"
            status.setTextColor(ContextCompat.getColor(this, if (badge.unlocked) R.color.accent else R.color.text_hint))
            item.alpha = if (badge.unlocked) 1f else 0.85f
            val icon = item.findViewById<android.widget.ImageView>(R.id.ivBadgeIcon)
            icon.setImageResource(badgeIconRes(badge.def.icon))
            icon.backgroundTintList = ContextCompat.getColorStateList(this, if (badge.unlocked) R.color.mint else R.color.surface_variant)
            icon.imageTintList = ContextCompat.getColorStateList(this, if (badge.unlocked) R.color.primary_dark else R.color.text_hint)
            val p = HabitRepository.percentOf(badge.progress, badge.def.target)
            item.findViewById<LinearProgressIndicator>(R.id.progressBadge).setProgressCompat(p, true)
            container.addView(item)
        }
    }

    private fun badgeIconRes(icon: String): Int = when (icon) {
        "flame" -> R.drawable.ic_flame
        "water" -> R.drawable.ic_habit_water
        "mind" -> R.drawable.ic_habit_meditation
        "star" -> R.drawable.ic_medal
        "focus" -> R.drawable.ic_bolt
        "shield" -> R.drawable.ic_shield
        "trophy" -> R.drawable.ic_trophy
        "sun" -> R.drawable.ic_sun
        "heart" -> R.drawable.ic_heart
        "bolt" -> R.drawable.ic_bolt
        "grid" -> R.drawable.ic_grid
        "crown" -> R.drawable.ic_crown
        "medal" -> R.drawable.ic_medal
        else -> R.drawable.ic_leaf
    }
}