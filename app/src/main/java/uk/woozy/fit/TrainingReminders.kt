package uk.woozy.fit

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * GymMane's two nudges: on a day with a planned workout, at the hour you chose; and a progress photo when the last one
 * is older than your interval. One inexact daily alarm drives both. The app keeps the planned dates and the last
 * photo time in preferences (the database is encrypted and not opened from a receiver). Needs a phone check.
 */
object TrainingReminders {
    private const val CHANNEL = "training"
    private fun p(c: Context) = c.getSharedPreferences("reminders", Context.MODE_PRIVATE)

    fun setPlanned(c: Context, dates: Set<String>) = p(c).edit().putStringSet("planned", dates.filter { it >= LocalDate.now().toString() }.toSet()).apply()
    fun markPhoto(c: Context, ms: Long = System.currentTimeMillis()) = p(c).edit().putLong("last_photo", ms).apply()

    fun schedule(c: Context) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val hour = uk.woozy.fit.ui.WorkoutPrefs.trainReminder(c)
        val photo = uk.woozy.fit.ui.WorkoutPrefs.photoReminderDays(c)
        if (hour < 0 && photo <= 0) { am.cancel(intent(c)); return }
        val h = if (hour >= 0) hour else 9
        val now = LocalDateTime.now()
        var t = now.withHour(h).withMinute(0).withSecond(0).withNano(0)
        if (!t.isAfter(now)) t = t.plusDays(1)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), intent(c))
    }

    internal fun fire(c: Context) {
        schedule(c)
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Training reminders", NotificationManager.IMPORTANCE_DEFAULT))
        val today = LocalDate.now().toString()
        if (uk.woozy.fit.ui.WorkoutPrefs.trainReminder(c) >= 0 && today in p(c).getStringSet("planned", emptySet()).orEmpty()) {
            post(c, 4301, "Training today", "Your workout is planned for today.")
        }
        val days = uk.woozy.fit.ui.WorkoutPrefs.photoReminderDays(c)
        val last = p(c).getLong("last_photo", 0L)
        if (days > 0 && last > 0 && System.currentTimeMillis() - last > days * 86_400_000L) {
            post(c, 4302, "Progress photo", "${(System.currentTimeMillis() - last) / 86_400_000L} days since the last one. Same pose, same light.")
        }
    }

    private fun post(c: Context, id: Int, title: String, text: String) {
        val open = PendingIntent.getActivity(
            c, id, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(c, CHANNEL).setSmallIcon(R.drawable.ic_notify).setContentTitle(title).setContentText(text)
            .setAutoCancel(true).setContentIntent(open).build()
        runCatching { NotificationManagerCompat.from(c).notify(id, n) }
    }

    private fun intent(c: Context): PendingIntent =
        PendingIntent.getBroadcast(c, 5, Intent(c, TrainingReminderReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}

class TrainingReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) TrainingReminders.schedule(context) else TrainingReminders.fire(context)
    }
}
