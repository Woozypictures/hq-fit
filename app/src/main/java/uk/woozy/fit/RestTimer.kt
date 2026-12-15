package uk.woozy.fit

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/**
 * The rest timer outside the app. Ticking a set posts a notification with a live countdown and sets an alarm; when
 * the alarm fires the phone vibrates and a "Rest over" notification appears. The end time is also kept in
 * preferences so the screen can pick the countdown up again after the app was closed.
 *
 * This uses a notification and an alarm rather than a foreground service: a rest is at most a few minutes, and
 * nothing needs to run in between. If the phone's battery saver delays the alarm, the countdown notification still
 * shows the right time. Needs a phone check (see HANDOVER.md).
 */
object RestTimer {
    private const val CHANNEL_COUNT = "rest_countdown"
    private const val CHANNEL_DONE = "rest_done"
    private const val ID_COUNT = 4101
    private const val ID_DONE = 4102

    private fun prefs(c: Context) = c.getSharedPreferences("rest", Context.MODE_PRIVATE)

    /** Epoch ms when the current rest ends, or 0. */
    fun endMs(c: Context): Long = prefs(c).getLong("end", 0L)

    /** Epoch ms when the current rest began (kept when +15s extends it), for the pill's progress line. */
    fun startMs(c: Context): Long = prefs(c).getLong("start", 0L)

    /** [extend] is +15s on a running rest (keeps the start); a new rest from a ticked set always restarts the progress line. */
    fun start(c: Context, endMs: Long, exercise: String, extend: Boolean = false, next: String? = null, progress: String? = null) {
        val now = System.currentTimeMillis()
        val running = extend && endMs(c) > now
        val p = prefs(c)
        // +15s keeps what the notification said about the next set.
        val title = if (running) p.getString("ex", exercise) ?: exercise else exercise
        val nextLine = if (running && next == null) p.getString("next", null) else next
        val progLine = if (running && progress == null) p.getString("prog", null) else progress
        val ed = p.edit().putLong("end", endMs).putString("ex", title).putString("next", nextLine).putString("prog", progLine)
        if (!running) ed.putLong("start", now)
        ed.apply()
        ensureChannels(c)
        val nm = NotificationManagerCompat.from(c)
        val open = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        // Our own small layout: "Rest" with the countdown beside it, and what comes next underneath. The header keeps
        // only the app name: no time stamp, so nothing there reads like a second clock.
        val nextText = listOfNotNull(title.takeIf { it.isNotBlank() && it != "Rest" }?.let { "Next: ${short(it)}" }, nextLine).joinToString(" \u00b7 ")
        val views = android.widget.RemoteViews(c.packageName, R.layout.notif_rest).apply {
            setChronometer(R.id.rest_clock, android.os.SystemClock.elapsedRealtime() + (endMs - now), null, true)
            setChronometerCountDown(R.id.rest_clock, true)
            setTextViewText(R.id.rest_next, nextText.ifEmpty { "Last set done" })
        }
        val n = NotificationCompat.Builder(c, CHANNEL_COUNT)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle("Rest")
            .setContentText(nextText.ifEmpty { null })
            .setCustomContentView(views)
            .setCustomBigContentView(views)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .addAction(0, "+15s", action(c, "add"))
            .addAction(0, "Skip rest", action(c, "skip"))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
            .setTimeoutAfter((endMs - System.currentTimeMillis()).coerceAtLeast(1000))
            .build()
        runCatching { nm.notify(ID_COUNT, n) } // no permission means no notification; the in-app timer still works
        nm.cancel(ID_DONE)
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endMs, alarmIntent(c))
    }

    /** "Romanian Deadlift With Dumbbells" reads as "Romanian deadlift, dumbbells": sentence case, short acronyms kept. */
    internal fun short(name: String): String {
        val words = name.trim().replace(Regex("\\s+[Ww]ith\\s+"), ", ").split(' ')
        return words.mapIndexed { i, w -> if (w.length in 2..3 && w.all { it.isUpperCase() }) w else if (i == 0) w.lowercase().replaceFirstChar { it.uppercase() } else w.lowercase() }.joinToString(" ")
    }

    fun cancel(c: Context) {
        prefs(c).edit().putLong("end", 0L).apply()
        (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(alarmIntent(c))
        val nm = NotificationManagerCompat.from(c)
        nm.cancel(ID_COUNT)
        nm.cancel(ID_DONE)
    }

    internal fun fire(c: Context) {
        prefs(c).edit().putLong("end", 0L).apply()
        val nm = NotificationManagerCompat.from(c)
        nm.cancel(ID_COUNT)
        ensureChannels(c)
        val open = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(c, CHANNEL_DONE)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle("Rest over")
            .setContentText(listOfNotNull(prefs(c).getString("ex", null)?.takeIf { it.isNotBlank() && it != "Rest" }?.let { short(it) }, prefs(c).getString("next", null)).joinToString(" \u00b7 ").ifEmpty { null })
            .setAutoCancel(true)
            .setTimeoutAfter(15_000)
            .setContentIntent(open)
            .build()
        runCatching { nm.notify(ID_DONE, n) }
        uk.woozy.fit.designsystem.restOverPulse(c)
    }

    private fun action(c: Context, what: String): PendingIntent =
        PendingIntent.getBroadcast(
            c, if (what == "add") 2 else 3, Intent(c, RestActionReceiver::class.java).setAction("uk.woozy.fit.rest.$what"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun alarmIntent(c: Context): PendingIntent =
        PendingIntent.getBroadcast(
            c, 1, Intent(c, RestAlarmReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun ensureChannels(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_COUNT, "Rest countdown", NotificationManager.IMPORTANCE_LOW)
                .apply { description = "Shows the rest time left between sets" },
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_DONE, "Rest over", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Tells you the rest is finished" },
        )
    }
}

/** +15s and Skip rest from the notification. The screen's timer re-reads the end time from preferences. */
class RestActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            "uk.woozy.fit.rest.add" -> {
                val end = RestTimer.endMs(context).takeIf { it > System.currentTimeMillis() } ?: return
                RestTimer.start(context, end + 15_000, "", extend = true)
            }
            "uk.woozy.fit.rest.skip" -> RestTimer.cancel(context)
        }
    }
}

class RestAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = RestTimer.fire(context)
}
