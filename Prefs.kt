package com.scrolldebt.app

import android.content.Context

data class SocialApp(val id: String, val label: String, val packageName: String)
data class Exercise(val id: String, val label: String, val unit: String, val defaultAmount: Int, val timed: Boolean = false)

object Catalog {
    val apps = listOf(
        SocialApp("youtube", "YouTube", "com.google.android.youtube"),
        SocialApp("telegram", "Telegram", "org.telegram.messenger"),
        SocialApp("instagram", "Instagram", "com.instagram.android"),
        SocialApp("tiktok", "TikTok", "com.zhiliaoapp.musically"),
        SocialApp("vk", "ВКонтакте", "com.vkontakte.android"),
        SocialApp("twitch", "Twitch", "tv.twitch.android.app"),
        SocialApp("reddit", "Reddit", "com.reddit.frontpage"),
        SocialApp("x", "X (Twitter)", "com.twitter.android"),
    )

    val exercises = listOf(
        Exercise("pushup", "Отжимания", "раз", 5),
        Exercise("squat", "Приседания", "раз", 10),
        Exercise("plank", "Планка", "сек", 30, timed = true),
        Exercise("abs", "Пресс", "раз", 10),
        Exercise("jumping", "Прыжки", "раз", 15),
        Exercise("pullup", "Подтягивания", "раз", 3),
    )
}

object Prefs {
    private const val FILE = "scroll_debt_prefs"
    private const val KEY_APPS = "selected_apps"
    private const val KEY_MINUTES = "minutes"
    private const val KEY_EXERCISE = "exercise_id"
    private const val KEY_AMOUNT = "amount"
    private const val KEY_AUTOSTART = "autostart"
    private const val KEY_RUNNING = "running"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun selectedApps(ctx: Context): Set<String> =
        sp(ctx).getStringSet(KEY_APPS, setOf("youtube")) ?: setOf("youtube")

    fun setSelectedApps(ctx: Context, apps: Set<String>) {
        sp(ctx).edit().putStringSet(KEY_APPS, apps).apply()
    }

    fun minutes(ctx: Context): Int = sp(ctx).getInt(KEY_MINUTES, 5).coerceIn(1, 60)
    fun setMinutes(ctx: Context, value: Int) = sp(ctx).edit().putInt(KEY_MINUTES, value.coerceIn(1, 60)).apply()

    fun exerciseId(ctx: Context): String = sp(ctx).getString(KEY_EXERCISE, "pushup") ?: "pushup"
    fun setExerciseId(ctx: Context, value: String) = sp(ctx).edit().putString(KEY_EXERCISE, value).apply()

    fun amount(ctx: Context): Int = sp(ctx).getInt(KEY_AMOUNT, 5).coerceIn(1, 200)
    fun setAmount(ctx: Context, value: Int) = sp(ctx).edit().putInt(KEY_AMOUNT, value.coerceIn(1, 200)).apply()

    fun autostart(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_AUTOSTART, true)
    fun setAutostart(ctx: Context, value: Boolean) = sp(ctx).edit().putBoolean(KEY_AUTOSTART, value).apply()

    fun isRunning(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_RUNNING, true)
    fun setRunning(ctx: Context, value: Boolean) = sp(ctx).edit().putBoolean(KEY_RUNNING, value).apply()
}
