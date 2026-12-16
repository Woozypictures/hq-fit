package uk.woozy.fit.ui

import android.content.Context

/** Workout settings kept as plain preferences. */
object WorkoutPrefs {
    private fun p(c: Context) = c.getSharedPreferences("workout", Context.MODE_PRIVATE)
    val steps = listOf(1.0, 1.25, 2.0, 2.5, 5.0)

    fun weightStep(c: Context): Double = p(c).getFloat("step", 2.5f).toDouble()
    fun setWeightStep(c: Context, v: Double) = p(c).edit().putFloat("step", v.toFloat()).apply()
    /** The - and + step keys on the workout keypad. Off by default. */
    fun stepKeys(c: Context): Boolean = p(c).getBoolean("step_keys", false)
    fun setStepKeys(c: Context, v: Boolean) = p(c).edit().putBoolean("step_keys", v).apply()
    fun autoRest(c: Context): Boolean = p(c).getBoolean("auto_rest", true)
    fun setAutoRest(c: Context, v: Boolean) = p(c).edit().putBoolean("auto_rest", v).apply()
    /** Rest after the last set of an exercise when another follows (0 keeps the set's own rest). */
    fun changeRest(c: Context): Int = p(c).getInt("change_rest", 150)
    fun setChangeRest(c: Context, v: Int) = p(c).edit().putInt("change_rest", v).apply()
    /** Offer RPE chips on the set you just ticked. */
    fun askEffort(c: Context): Boolean = p(c).getBoolean("ask_effort", false)
    fun setAskEffort(c: Context, v: Boolean) = p(c).edit().putBoolean("ask_effort", v).apply()
    /**
     * My equipment (GymMane's place step): the kit you can use. Empty means everything. Swaps that need kit you
     * do not have go to the bottom of the suggestions.
     */
    val KIT = listOf("Body weight", "Dumbbell", "Barbell", "Cable", "Machine", "Kettlebell", "Band", "Other")
    fun myKit(c: Context): Set<String> = p(c).getStringSet("my_kit", emptySet())?.toSet().orEmpty()
    fun setMyKit(c: Context, v: Set<String>) = p(c).edit().putStringSet("my_kit", v).apply()
    /** Which [KIT] group a library equipment name belongs to. */
    fun kitOf(equipment: String): String {
        val e = equipment.lowercase()
        return when {
            e.isBlank() || e == "body weight" || e == "body only" -> "Body weight"
            "dumbbell" in e -> "Dumbbell"
            "barbell" in e || "trap bar" in e || "landmine" in e -> "Barbell"
            "cable" in e || e == "rope" -> "Cable"
            "machine" in e || e == "assisted" || "bike" in e -> "Machine"
            "kettlebell" in e -> "Kettlebell"
            "band" in e -> "Band"
            else -> "Other"
        }
    }
    fun hasKit(c: Context, equipment: String): Boolean = myKit(c).let { it.isEmpty() || kitOf(equipment) in it }

    /** 3-2-1 "Get ready" before the first set of a workout. On by default. */
    fun countdown(c: Context): Boolean = p(c).getBoolean("countdown", true)
    fun setCountdown(c: Context, v: Boolean) = p(c).edit().putBoolean("countdown", v).apply()
    /** Empty barbell weight, for plates per side and the lightest warm-up. */
    fun barKg(c: Context): Double = p(c).getFloat("bar", 20f).toDouble()
    fun setBarKg(c: Context, v: Double) = p(c).edit().putFloat("bar", v.toFloat()).apply()

    /** Deload every N weeks (0 = never), counted from the Monday it was switched on. The last week of each block is easy. */
    fun deloadEvery(c: Context): Int = p(c).getInt("deload_every", 0)
    fun setDeloadEvery(c: Context, n: Int) {
        p(c).edit().putInt("deload_every", n).putLong("deload_from", java.time.LocalDate.now().with(java.time.DayOfWeek.MONDAY).toEpochDay()).apply()
    }
    /** Weeks until the next deload week: 0 means this week is one, null means deloads are off. */
    fun weeksToDeload(c: Context, today: java.time.LocalDate = java.time.LocalDate.now()): Int? {
        val n = deloadEvery(c).takeIf { it >= 2 } ?: return null
        val from = p(c).getLong("deload_from", today.toEpochDay())
        val weeks = ((today.with(java.time.DayOfWeek.MONDAY).toEpochDay() - from) / 7).toInt().coerceAtLeast(0)
        return (n - 1 - weeks % n)
    }
    fun deloadNow(c: Context) = weeksToDeload(c) == 0

    /** Reminders: a nudge on planned training days at [trainHour], and for a progress photo every [photoDays] days (0 = off). */
    fun trainReminder(c: Context): Int = p(c).getInt("remind_train_hour", -1)
    fun setTrainReminder(c: Context, hour: Int) = p(c).edit().putInt("remind_train_hour", hour).apply()
    fun photoReminderDays(c: Context): Int = p(c).getInt("remind_photo_days", 0)
    fun setPhotoReminderDays(c: Context, d: Int) = p(c).edit().putInt("remind_photo_days", d).apply()
}
