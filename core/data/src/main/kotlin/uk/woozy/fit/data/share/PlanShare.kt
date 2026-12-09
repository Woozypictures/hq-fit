package uk.woozy.fit.data.share

import org.json.JSONArray
import org.json.JSONObject
import uk.woozy.fit.data.db.Diary
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.data.db.MetaEntity
import uk.woozy.fit.model.Meal
import uk.woozy.fit.model.Nutrients
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * What HQ (phone, tablet and, through HQ, the desktop) shows for planning:
 * - the dinner plan, kept in `meta` as {date: {n: name, f: food id or null}},
 * - this week's planned workouts by day,
 * - six months of monthly figures for "Improving or slipping".
 */
object PlanShare {
    private const val DINNERS = "dinner_plan"

    suspend fun dinners(db: HqFitDatabase): JSONObject = db.meta().get(DINNERS)?.let { runCatching { JSONObject(it) }.getOrNull() } ?: JSONObject()

    /** Sets (or with a blank name clears) the dinner for [date]. Keeps the last 60 days and anything ahead. */
    suspend fun setDinner(db: HqFitDatabase, date: String, name: String, foodId: Long?, today: LocalDate = LocalDate.now()) {
        LocalDate.parse(date)
        val o = dinners(db)
        if (name.isBlank()) o.remove(date) else o.put(date, JSONObject().put("n", name.trim().take(80)).put("f", foodId ?: JSONObject.NULL))
        val cut = today.minusDays(60).toString()
        o.keys().asSequence().toList().filter { it < cut }.forEach { o.remove(it) }
        db.meta().put(MetaEntity(DINNERS, o.toString()))
    }

    /** Logs [date]'s planned dinner into the food diary (a recipe or saved food at its serving size). */
    suspend fun logDinner(db: HqFitDatabase, date: String, nowMs: Long): Boolean {
        val d = dinners(db).optJSONObject(date) ?: return false
        val fid = if (d.isNull("f")) null else d.optLong("f")
        val food = fid?.let { db.foods().get(it) } ?: return false
        Diary.log(db, food, food.servingG ?: 100.0, date, Meal.DINNER, nowMs)
        return true
    }

    suspend fun export(db: HqFitDatabase, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): JSONObject {
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val monday = today.with(DayOfWeek.MONDAY)
        val out = JSONObject().put("v", 1).put("at", nowMs)

        // Dinners from this Monday for two weeks.
        val all = dinners(db)
        val din = JSONObject()
        for (i in 0 until 14) {
            val d = monday.plusDays(i.toLong()).toString()
            all.optJSONObject(d)?.let { din.put(d, it) }
        }
        out.put("dinners", din)

        // Planned workouts from last Monday to this Sunday: {date: [[name, status]]}. HQ's week strip can go back a week.
        val wk = JSONObject()
        db.schedule().between(monday.minusWeeks(1).toString(), monday.plusDays(6).toString()).forEach { s ->
            val a = wk.optJSONArray(s.date) ?: JSONArray().also { wk.put(s.date, it) }
            a.put(JSONArray().put(s.templateName).put(s.status))
        }
        out.put("workouts", wk)
        // Workouts done without a plan still count for that day.
        val doneOn = JSONArray()
        db.sessions().doneSince(monday.minusWeeks(1).atStartOfDay(zone).toInstant().toEpochMilli())
            .map { Instant.ofEpochMilli(it.startedMs).atZone(zone).toLocalDate().toString() }.distinct().forEach { doneOn.put(it) }
        out.put("done_on", doneOn)

        // Food and water per day from last Monday to today, for HQ's "today done" figure: {date: {k: kcal, w: ml}}.
        val dayLog = JSONObject()
        var d0 = monday.minusWeeks(1)
        while (!d0.isAfter(today)) {
            val kcal = Diary.totals(db.diary().day(d0.toString()))[Nutrients.ENERGY] ?: 0.0
            val w = db.water().totalBetween(d0.atStartOfDay(zone).toInstant().toEpochMilli(), d0.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
            if (kcal > 0 || w > 0) dayLog.put(d0.toString(), JSONObject().put("k", Math.round(kcal)).put("w", w))
            d0 = d0.plusDays(1)
        }
        out.put("days", dayLog)
        out.put("water_target", db.targets().all().firstOrNull { it.key == "water" }?.value?.toInt() ?: uk.woozy.fit.model.Targets().waterMl)

        // Six whole months before this one, plus this month so far, oldest first.
        val now = YearMonth.from(today)
        val months = (6 downTo 0).map { now.minusMonths(it.toLong()) }
        val from = months.first().atDay(1)
        val fromMs = from.atStartOfDay(zone).toInstant().toEpochMilli()
        fun ym(ms: Long) = YearMonth.from(Instant.ofEpochMilli(ms).atZone(zone).toLocalDate())

        val weights = db.weights().since(fromMs).groupBy { ym(it.epochMs) }
        val sessions = db.sessions().doneSince(fromMs).groupBy { ym(it.startedMs) }
        val days = db.diary().between(from.toString(), today.toString()).groupBy { it.date }
        // Only days with a real amount logged count, so a forgotten day does not drag the average down.
        val logged = days.mapValues { (_, rows) ->
            var kcal = 0.0; var p = 0.0
            rows.forEach { r -> val n = Nutrients.decode(r.nutrients); kcal += n[Nutrients.ENERGY] ?: 0.0; p += n[Nutrients.PROTEIN] ?: 0.0 }
            kcal to p
        }.filter { it.value.first >= 600 }
        val byMonth = logged.entries.groupBy { YearMonth.from(LocalDate.parse(it.key)) }

        out.put("months", JSONArray(months.map { it.toString() }))
        out.put("weight", JSONArray(months.map { m -> weights[m]?.map { it.kg }?.average()?.let { Math.round(it * 10) / 10.0 } ?: JSONObject.NULL }))
        out.put("workouts_n", JSONArray(months.map { m -> sessions[m]?.size ?: 0 }))
        out.put("protein", JSONArray(months.map { m -> byMonth[m]?.map { it.value.second }?.average()?.let { Math.round(it).toInt() } ?: JSONObject.NULL }))
        out.put("kcal", JSONArray(months.map { m -> byMonth[m]?.map { it.value.first }?.average()?.let { Math.round(it).toInt() } ?: JSONObject.NULL }))
        out.put("logged_days", JSONArray(months.map { m -> byMonth[m]?.size ?: 0 }))
        out.put("recipes", JSONArray(db.foods().recipes().map { JSONArray().put(it.id).put(it.name) }))
        return out
    }
}
