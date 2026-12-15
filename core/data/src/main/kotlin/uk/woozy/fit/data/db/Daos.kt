package uk.woozy.fit.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NutrientDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rows: List<NutrientEntity>)

    @Query("SELECT * FROM nutrient ORDER BY sort")
    suspend fun all(): List<NutrientEntity>

    @Query("SELECT COUNT(*) FROM nutrient")
    suspend fun count(): Int
}

@Dao
interface TargetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rows: List<TargetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(row: TargetEntity)

    @Query("SELECT * FROM target")
    suspend fun all(): List<TargetEntity>

    @Query("DELETE FROM target WHERE `key` = :key")
    suspend fun delete(key: String)

    @Query("SELECT * FROM target WHERE `key` = :key")
    suspend fun get(key: String): TargetEntity?
}

@Dao
interface ExerciseDao {
    @Insert
    suspend fun insert(row: ExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rows: List<ExerciseEntity>)

    @Query("SELECT * FROM exercise ORDER BY name")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercise WHERE name LIKE '%' || :text || '%' ORDER BY name LIMIT 50")
    suspend fun search(text: String): List<ExerciseEntity>

    @Query(
        "SELECT * FROM exercise WHERE name LIKE '%' || :text || '%' " +
            "AND (:muscle = '' OR muscle = :muscle) AND (:equipment = '' OR equipment = :equipment) ORDER BY name LIMIT 100",
    )
    suspend fun searchFiltered(text: String, muscle: String, equipment: String): List<ExerciseEntity>

    @Query("SELECT DISTINCT muscle FROM exercise WHERE muscle != '' ORDER BY muscle")
    suspend fun muscles(): List<String>

    @Query("SELECT DISTINCT equipment FROM exercise WHERE equipment != '' ORDER BY equipment")
    suspend fun equipments(): List<String>

    @Query("SELECT COUNT(*) FROM exercise")
    suspend fun count(): Int

    @Query("SELECT * FROM exercise WHERE id = :id")
    suspend fun findById(id: Long): ExerciseEntity?

    @androidx.room.Update
    suspend fun update(row: ExerciseEntity)

    /** Only exercises you made yourself can be deleted. */
    @Query("DELETE FROM exercise WHERE id = :id AND custom = 1")
    suspend fun deleteCustom(id: Long)

    @Query("SELECT COUNT(*) FROM template_item WHERE exerciseId = :id")
    suspend fun planUses(id: Long): Int

    @Query("SELECT * FROM exercise WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): ExerciseEntity?

    /** Other exercises for the same muscle, same equipment first, for "Similar" on the exercise page. */
    @Query("SELECT * FROM exercise WHERE muscle = :muscle COLLATE NOCASE AND id != :id ORDER BY (equipment = :equipment) DESC, name LIMIT :limit")
    suspend fun similar(muscle: String, equipment: String, id: Long, limit: Int = 6): List<ExerciseEntity>
}

@Dao
interface WeightDao {
    @Insert
    suspend fun insert(row: WeightEntryEntity): Long

    @Query("SELECT * FROM weight_entry ORDER BY epochMs DESC")
    fun observeAll(): Flow<List<WeightEntryEntity>>

    @Query("SELECT * FROM weight_entry ORDER BY epochMs DESC LIMIT 1")
    suspend fun latest(): WeightEntryEntity?

    @Query("SELECT * FROM weight_entry ORDER BY epochMs DESC")
    suspend fun observeAllOnce(): List<WeightEntryEntity>

    @Query("SELECT COUNT(*) FROM weight_entry WHERE epochMs BETWEEN :from AND :to")
    suspend fun countBetween(from: Long, to: Long): Int

    @Query("SELECT * FROM weight_entry WHERE epochMs >= :from AND source != 'import' ORDER BY epochMs")
    suspend fun ownSince(from: Long): List<WeightEntryEntity>

    @Query("DELETE FROM weight_entry WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM weight_entry WHERE epochMs >= :from ORDER BY epochMs")
    suspend fun since(from: Long): List<WeightEntryEntity>
}

@Dao
interface WaterDao {
    @Insert
    suspend fun insert(row: WaterEntryEntity): Long

    @Query("SELECT * FROM water_entry WHERE epochMs >= :from ORDER BY epochMs")
    suspend fun since(from: Long): List<WaterEntryEntity>

    @Query("SELECT COALESCE(SUM(ml), 0) FROM water_entry WHERE epochMs >= :from AND epochMs < :to")
    suspend fun totalBetween(from: Long, to: Long): Int

    @Query("SELECT COALESCE(SUM(ml), 0) FROM water_entry WHERE epochMs >= :from AND epochMs < :to")
    fun observeTotal(from: Long, to: Long): Flow<Int>

    /** Takes back the most recent drink in a window (a mis-tap). */
    @Query("DELETE FROM water_entry WHERE id = (SELECT id FROM water_entry WHERE epochMs >= :from AND epochMs < :to ORDER BY epochMs DESC LIMIT 1)")
    suspend fun deleteLatestBetween(from: Long, to: Long)

    @Query("SELECT * FROM water_entry WHERE epochMs >= :from AND epochMs < :to ORDER BY epochMs DESC LIMIT 1")
    suspend fun latestBetween(from: Long, to: Long): WaterEntryEntity?

    @Query("DELETE FROM water_entry WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface MetaDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(row: MetaEntity)

    @Query("SELECT value FROM meta WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Query("SELECT value FROM meta WHERE `key` = :key")
    fun observe(key: String): kotlinx.coroutines.flow.Flow<String?>
}

/** A template line joined with its exercise, ready to show. */
data class TemplateItemRow(
    val id: Long,
    val section: String,
    val position: Int,
    val exerciseId: Long,
    val exerciseName: String,
    val sets: Int,
    val repsMin: Int?,
    val repsMax: Int?,
    val durationSec: Int?,
    val weightKg: Double?,
    val restSec: Int,
    val supersetGroup: Int?,
    val note: String,
)

@Dao
interface TemplateDao {
    @Insert
    suspend fun insert(row: WorkoutTemplateEntity): Long

    @Insert
    suspend fun insertItems(rows: List<TemplateItemEntity>)

    @Query("SELECT * FROM workout_template ORDER BY name")
    suspend fun all(): List<WorkoutTemplateEntity>

    @Query("SELECT * FROM workout_template WHERE id = :id")
    suspend fun get(id: Long): WorkoutTemplateEntity?

    @Query(
        "SELECT i.id, i.section, i.position, i.exerciseId, e.name AS exerciseName, i.sets, i.repsMin, i.repsMax, " +
            "i.durationSec, i.weightKg, i.restSec, i.supersetGroup, i.note " +
            "FROM template_item i JOIN exercise e ON e.id = i.exerciseId WHERE i.templateId = :templateId ORDER BY i.position",
    )
    fun observeItems(templateId: Long): Flow<List<TemplateItemRow>>

    @Query(
        "SELECT i.id, i.section, i.position, i.exerciseId, e.name AS exerciseName, i.sets, i.repsMin, i.repsMax, " +
            "i.durationSec, i.weightKg, i.restSec, i.supersetGroup, i.note " +
            "FROM template_item i JOIN exercise e ON e.id = i.exerciseId WHERE i.templateId = :templateId ORDER BY i.position",
    )
    suspend fun items(templateId: Long): List<TemplateItemRow>

    @Query("DELETE FROM workout_template WHERE id = :id")
    suspend fun delete(id: Long)

    @Insert
    suspend fun insertItem(row: TemplateItemEntity): Long

    @Query("SELECT * FROM template_item WHERE id = :id")
    suspend fun item(id: Long): TemplateItemEntity?

    @Query("SELECT * FROM template_item WHERE templateId = :templateId ORDER BY position")
    suspend fun itemEntities(templateId: Long): List<TemplateItemEntity>

    @Query(
        "UPDATE template_item SET section = :section, sets = :sets, repsMin = :repsMin, repsMax = :repsMax, durationSec = :durationSec, " +
            "weightKg = :weightKg, restSec = :restSec, note = :note, supersetGroup = :supersetGroup WHERE id = :id",
    )
    suspend fun updateItem(
        id: Long, section: String, sets: Int, repsMin: Int?, repsMax: Int?, durationSec: Int?, weightKg: Double?,
        restSec: Int, note: String, supersetGroup: Int?,
    )

    @Query("UPDATE template_item SET position = :position WHERE id = :id")
    suspend fun setPosition(id: Long, position: Int)

    @Query("UPDATE template_item SET sets = :sets WHERE id = :id")
    suspend fun setSets(id: Long, sets: Int)

    @Query("DELETE FROM template_item WHERE id = :id")
    suspend fun deleteItem(id: Long)

    @Query("UPDATE workout_template SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("UPDATE workout_template SET focus = :focus WHERE id = :id")
    suspend fun setFocus(id: Long, focus: String)

    @Query("DELETE FROM template_item WHERE templateId = :templateId")
    suspend fun deleteItems(templateId: Long)
}

@Dao
interface ProgrammeDao {
    @Insert
    suspend fun insert(row: ProgrammeEntity): Long

    @Insert
    suspend fun insertDays(rows: List<ProgrammeDayEntity>)

    @Query("SELECT * FROM programme ORDER BY id")
    suspend fun all(): List<ProgrammeEntity>

    @Query("DELETE FROM programme WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ScheduleDao {
    @Insert
    suspend fun insertAll(rows: List<ScheduledWorkoutEntity>)

    @Query("SELECT * FROM scheduled_workout WHERE date >= :from AND date <= :to ORDER BY date, id")
    fun observeBetween(from: String, to: String): Flow<List<ScheduledWorkoutEntity>>

    @Query("SELECT * FROM scheduled_workout WHERE date >= :from AND date <= :to ORDER BY date, id")
    suspend fun between(from: String, to: String): List<ScheduledWorkoutEntity>

    @Query("SELECT * FROM scheduled_workout WHERE id = :id")
    suspend fun get(id: Long): ScheduledWorkoutEntity?

    /** Only [date] changes; originalDate is left as it was first set. */
    @Query("UPDATE scheduled_workout SET date = :date WHERE id = :id")
    suspend fun move(id: Long, date: String)

    @Query("UPDATE scheduled_workout SET status = :status WHERE id = :id")
    suspend fun setStatus(id: Long, status: String)

    @Query("SELECT COUNT(*) FROM scheduled_workout")
    suspend fun count(): Int

    /** Upcoming planned days for these workouts; done and skipped days are never touched. */
    @Query("DELETE FROM scheduled_workout WHERE status = 'planned' AND date >= :from AND templateId IN (:templateIds)")
    suspend fun deletePlanned(from: String, templateIds: List<Long>)

    @Insert
    suspend fun insert(row: ScheduledWorkoutEntity): Long

    /** Removes one planned day (desktop planner). Done or skipped days are history and stay. */
    @Query("DELETE FROM scheduled_workout WHERE id = :id AND status = 'planned'")
    suspend fun deletePlannedById(id: Long)
}

/** The best a lift has done, from finished sessions. */
data class RecordRow(
    val exerciseId: Long,
    val exerciseName: String,
    val bestKg: Double,
    val bestE1rm: Double,
    val sessions: Int,
    val lastMs: Long,
)

data class HistoryRow(val sessionId: Long, val startedMs: Long, val setIndex: Int, val weightKg: Double, val reps: Int, val sessionName: String = "")

@Dao
interface SessionDao {
    @Insert
    suspend fun insertSession(row: WorkoutSessionEntity): Long

    /** Early Everfit imports numbered sets from 0; the app numbers from 1. Shifts only imported sessions that still contain a set 0. */
    @Query(
        "UPDATE set_log SET setIndex = setIndex + 1 WHERE sessionId IN (" +
            "SELECT w.id FROM workout_session w WHERE w.scheduledId = -1 AND EXISTS (SELECT 1 FROM set_log z WHERE z.sessionId = w.id AND z.setIndex = 0))",
    )
    suspend fun repairImportedSetIndex()

    @Insert
    suspend fun insertSets(rows: List<SetLogEntity>)

    @Insert
    suspend fun insertSet(row: SetLogEntity): Long

    @Query("SELECT * FROM workout_session WHERE status = 'active' ORDER BY startedMs DESC LIMIT 1")
    fun observeActive(): Flow<WorkoutSessionEntity?>

    @Query("SELECT * FROM workout_session WHERE status = 'active' ORDER BY startedMs DESC LIMIT 1")
    suspend fun active(): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_session WHERE id = :id")
    suspend fun get(id: Long): WorkoutSessionEntity?

    @Query("SELECT * FROM set_log WHERE sessionId = :sessionId ORDER BY position, setIndex")
    fun observeSets(sessionId: Long): Flow<List<SetLogEntity>>

    @Query("SELECT * FROM set_log WHERE sessionId = :sessionId ORDER BY position, setIndex")
    suspend fun sets(sessionId: Long): List<SetLogEntity>

    /** Pause: moves the start later by the paused time, so the workout's length leaves the pause out. */
    @Query("UPDATE workout_session SET startedMs = startedMs + :ms WHERE id = :id")
    suspend fun shiftStart(id: Long, ms: Long)

    /** Every exercise you have ever ticked a set of, so lists can put yours first. */
    @Query("SELECT DISTINCT exerciseId FROM set_log WHERE done = 1")
    suspend fun usedExerciseIds(): List<Long>

    @Query("UPDATE set_log SET weightKg = :weightKg, reps = :reps WHERE id = :id")
    suspend fun updateValues(id: Long, weightKg: Double?, reps: Int?)

    @Query("UPDATE set_log SET done = :done, doneAtMs = :doneAtMs WHERE id = :id")
    suspend fun updateDone(id: Long, done: Boolean, doneAtMs: Long?)

    @Query("DELETE FROM set_log WHERE id = :id")
    suspend fun deleteSet(id: Long)

    @Query("UPDATE set_log SET setType = :type WHERE id = :id")
    suspend fun updateType(id: Long, type: String)

    @Query("UPDATE set_log SET note = :note WHERE sessionId = :sessionId AND position = :position")
    suspend fun updateNote(sessionId: Long, position: Int, note: String)

    @Query("UPDATE set_log SET rpe = :rpe WHERE id = :id")
    suspend fun updateRpe(id: Long, rpe: Double?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreSet(row: SetLogEntity)

    /** Makes room for a duplicated set: working sets after [afterIndex] move down one (warm-ups keep their numbers). */
    @Query("UPDATE set_log SET setIndex = setIndex + :by WHERE sessionId = :sessionId AND position = :position AND setIndex > :afterIndex AND setType != 'warmup'")
    suspend fun shiftSets(sessionId: Long, position: Int, afterIndex: Int, by: Int)

    @Query("UPDATE set_log SET exerciseId = :exerciseId, exerciseName = :name, done = 0, doneAtMs = NULL, reps = NULL WHERE sessionId = :sessionId AND position = :position")
    suspend fun replaceExercise(sessionId: Long, position: Int, exerciseId: Long, name: String)

    @Query("UPDATE set_log SET position = position + 1 WHERE sessionId = :sessionId AND position > :position")
    suspend fun shiftAfter(sessionId: Long, position: Int)

    @Query("UPDATE set_log SET position = position + 1 WHERE sessionId = :sessionId AND position >= :position")
    suspend fun shiftFrom(sessionId: Long, position: Int)

    @Query("UPDATE set_log SET supersetGroup = :group WHERE sessionId = :sessionId AND position = :position")
    suspend fun setSuperset(sessionId: Long, position: Int, group: Int?)

    @Query("SELECT COALESCE(MAX(supersetGroup), 0) FROM set_log WHERE sessionId = :sessionId")
    suspend fun maxSuperset(sessionId: Long): Int

    @Query("SELECT COALESCE(MAX(position), -1) FROM set_log WHERE sessionId = :sessionId")
    suspend fun maxPosition(sessionId: Long): Int

    @Query("SELECT * FROM exercise WHERE id = :id")
    suspend fun exercise(id: Long): ExerciseEntity?

    @Query("SELECT COUNT(*) FROM workout_session WHERE startedMs = :startedMs AND name = :name")
    suspend fun countAt(startedMs: Long, name: String): Int

    @Query("SELECT * FROM workout_session WHERE status = 'done' AND endedMs IS NOT NULL AND startedMs >= :from ORDER BY startedMs")
    suspend fun doneSince(from: Long): List<WorkoutSessionEntity>

    @Query("UPDATE workout_session SET status = 'done', endedMs = :endedMs, feeling = :feeling WHERE id = :id")
    suspend fun finish(id: Long, endedMs: Long, feeling: Int?)

    @Query("UPDATE workout_session SET feeling = :feeling WHERE id = :id")
    suspend fun setFeeling(id: Long, feeling: Int?)

    /** A renamed exercise of your own keeps one name across its logged sets. */
    @Query("UPDATE set_log SET exerciseName = :name WHERE exerciseId = :exerciseId")
    suspend fun renameExercise(exerciseId: Long, name: String)

    @Query("UPDATE workout_session SET light = :light WHERE id = :id")
    suspend fun setLight(id: Long, light: Boolean)

    @Query("UPDATE set_log SET position = :to WHERE sessionId = :sessionId AND position = :from")
    suspend fun movePosition(sessionId: Long, from: Int, to: Int)

    @Query("UPDATE workout_session SET sleep = :sleep, energy = :energy WHERE id = :id")
    suspend fun setSleepEnergy(id: Long, sleep: Int?, energy: Int?)

    @Query("DELETE FROM workout_session WHERE id = :id")
    suspend fun deleteSession(id: Long)

    /** The same set number from the last time this exercise was done (finished sessions only). */
    @Query(
        "SELECT l.* FROM set_log l JOIN workout_session s ON s.id = l.sessionId " +
            "WHERE l.exerciseId = :exerciseId AND l.setIndex = :setIndex AND l.done = 1 AND s.status = 'done' AND l.setType != 'warmup' " +
            "AND l.sessionId != :excludeSession ORDER BY l.doneAtMs DESC LIMIT 1",
    )
    suspend fun previous(exerciseId: Long, setIndex: Int, excludeSession: Long): SetLogEntity?

    /** The most recent non-empty exercise note from a finished session, so a pinned note carries to the next time. */
    @Query(
        "SELECT l.note FROM set_log l JOIN workout_session s ON s.id = l.sessionId " +
            "WHERE l.exerciseId = :exerciseId AND l.note != '' AND s.status = 'done' AND l.sessionId != :excludeSession " +
            "ORDER BY s.startedMs DESC LIMIT 1",
    )
    suspend fun lastNote(exerciseId: Long, excludeSession: Long): String?

    /** The newest working set row of an exercise, for its programme rep targets outside a workout. */
    @Query("SELECT * FROM set_log WHERE exerciseId = :exerciseId AND setType != 'warmup' ORDER BY id DESC LIMIT 1")
    suspend fun latestRow(exerciseId: Long): SetLogEntity?

    @Query("DELETE FROM set_log WHERE sessionId = :sessionId AND position = :position AND setType = 'warmup' AND done = 0")
    suspend fun deleteOpenWarmups(sessionId: Long, position: Int)

    /** Every finished set of this exercise from other sessions, for records. */
    @Query(
        "SELECT l.* FROM set_log l JOIN workout_session s ON s.id = l.sessionId " +
            "WHERE l.exerciseId = :exerciseId AND l.done = 1 AND s.status = 'done' AND l.sessionId != :excludeSession AND l.setType != 'warmup' " +
            "AND l.weightKg IS NOT NULL AND l.reps IS NOT NULL",
    )
    suspend fun history(exerciseId: Long, excludeSession: Long): List<SetLogEntity>

    @Query(
        "SELECT l.exerciseId AS exerciseId, l.exerciseName AS exerciseName, MAX(l.weightKg) AS bestKg, " +
            "MAX(CASE WHEN l.reps <= 1 THEN l.weightKg ELSE l.weightKg * (1 + l.reps / 30.0) END) AS bestE1rm, " +
            "COUNT(DISTINCT l.sessionId) AS sessions, MAX(l.doneAtMs) AS lastMs " +
            "FROM set_log l JOIN workout_session s ON s.id = l.sessionId " +
            "WHERE l.done = 1 AND s.status = 'done' AND l.durationSec IS NULL AND l.weightKg > 0 AND l.reps > 0 AND l.setType != 'warmup' " +
            "GROUP BY l.exerciseId ORDER BY lastMs DESC",
    )
    fun observeRecords(): Flow<List<RecordRow>>

    @Query(
        "SELECT l.sessionId AS sessionId, s.startedMs AS startedMs, l.setIndex AS setIndex, l.weightKg AS weightKg, l.reps AS reps, s.name AS sessionName " +
            "FROM set_log l JOIN workout_session s ON s.id = l.sessionId " +
            "WHERE l.exerciseId = :exerciseId AND l.done = 1 AND s.status = 'done' AND l.weightKg IS NOT NULL AND l.reps IS NOT NULL AND l.setType != 'warmup' " +
            "ORDER BY s.startedMs DESC, l.setIndex",
    )
    suspend fun exerciseHistory(exerciseId: Long): List<HistoryRow>

    /** As [exerciseHistory] but without light sessions, for working out next targets. */
    @Query(
        "SELECT l.sessionId AS sessionId, s.startedMs AS startedMs, l.setIndex AS setIndex, l.weightKg AS weightKg, l.reps AS reps, s.name AS sessionName " +
            "FROM set_log l JOIN workout_session s ON s.id = l.sessionId " +
            "WHERE l.exerciseId = :exerciseId AND l.done = 1 AND s.status = 'done' AND s.light = 0 AND l.weightKg IS NOT NULL AND l.reps IS NOT NULL AND l.setType != 'warmup' " +
            "ORDER BY s.startedMs DESC, l.setIndex",
    )
    suspend fun progressionHistory(exerciseId: Long): List<HistoryRow>
}

@Dao
interface FoodDao {
    @Insert
    suspend fun insert(row: FoodEntity): Long

    @Insert
    suspend fun insertAll(rows: List<FoodEntity>)

    @Update
    suspend fun update(row: FoodEntity)

    @Query("SELECT * FROM food WHERE id = :id")
    suspend fun get(id: Long): FoodEntity?

    @Query("SELECT * FROM food WHERE barcode = :barcode LIMIT 1")
    suspend fun byBarcode(barcode: String): FoodEntity?

    @Query("SELECT * FROM food WHERE name LIKE '%' || :text || '%' OR brand LIKE '%' || :text || '%' ORDER BY (source IN ('custom', 'recipe')) DESC, (name LIKE :text || '%') DESC, length(name), name LIMIT 80")
    suspend fun search(text: String): List<FoodEntity>

    @Query("DELETE FROM food WHERE source = :source AND id NOT IN (SELECT foodId FROM diary_entry WHERE foodId IS NOT NULL)")
    suspend fun deleteSource(source: String)

    /** Saved meals (recipes), by name. */
    @Query("SELECT * FROM food WHERE source = 'recipe' AND (name LIKE '%' || :text || '%') ORDER BY name")
    suspend fun recipes(text: String): List<FoodEntity>

    @Query("SELECT COUNT(*) FROM food WHERE source = 'recipe'")
    suspend fun recipeCount(): Int

    /** Foods eaten before, most recently logged first. */
    @Query("SELECT f.* FROM food f JOIN diary_entry d ON d.foodId = f.id WHERE f.name LIKE '%' || :text || '%' OR f.brand LIKE '%' || :text || '%' GROUP BY f.id ORDER BY MAX(d.createdMs) DESC LIMIT 40")
    suspend fun recent(text: String): List<FoodEntity>

    @Query("SELECT * FROM food WHERE id IN (:ids) AND (name LIKE '%' || :text || '%' OR brand LIKE '%' || :text || '%') ORDER BY name")
    suspend fun byIds(ids: List<Long>, text: String): List<FoodEntity>

    @Query("SELECT COUNT(*) FROM food")
    suspend fun count(): Int

    @Query("SELECT * FROM food WHERE name = :name AND source = :source LIMIT 1")
    suspend fun byNameSource(name: String, source: String): FoodEntity?

    @Query("SELECT * FROM food WHERE source IN ('custom', 'cronometer', 'off') ORDER BY createdMs DESC LIMIT :limit")
    suspend fun own(limit: Int): List<FoodEntity>

    @Query("SELECT * FROM food WHERE source = 'recipe' ORDER BY name")
    suspend fun recipes(): List<FoodEntity>

    @Query("SELECT f.* FROM food f JOIN diary_entry d ON d.foodId = f.id GROUP BY f.id ORDER BY MAX(d.createdMs) DESC LIMIT :limit")
    suspend fun recentlyLogged(limit: Int): List<FoodEntity>

    @Query("SELECT COUNT(*) FROM food WHERE name = :name AND source = 'custom'")
    suspend fun countCustom(name: String): Int
}

@Dao
interface DiaryDao {
    @Insert
    suspend fun insert(row: DiaryEntryEntity): Long

    @Insert
    suspend fun insertAll(rows: List<DiaryEntryEntity>)

    @Query("SELECT * FROM diary_entry WHERE date = :date ORDER BY createdMs, id")
    fun observeDay(date: String): Flow<List<DiaryEntryEntity>>

    @Query("SELECT * FROM diary_entry WHERE date = :date ORDER BY createdMs, id")
    suspend fun day(date: String): List<DiaryEntryEntity>

    @Query("SELECT * FROM diary_entry WHERE id = :id")
    suspend fun get(id: Long): DiaryEntryEntity?

    @Query("UPDATE diary_entry SET grams = :grams, nutrients = :nutrients, meal = :meal WHERE id = :id")
    suspend fun update(id: Long, grams: Double?, nutrients: String, meal: String)

    @Query("DELETE FROM diary_entry WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT COUNT(*) FROM diary_entry WHERE date = :date AND recurringId = :recurringId")
    suspend fun countForRule(date: String, recurringId: Long): Int

    @Query("SELECT * FROM diary_entry WHERE date >= :from AND date <= :to ORDER BY date, createdMs")
    fun observeBetween(from: String, to: String): Flow<List<DiaryEntryEntity>>

    @Query("SELECT * FROM diary_entry WHERE date >= :from AND date <= :to ORDER BY date, createdMs")
    suspend fun between(from: String, to: String): List<DiaryEntryEntity>
}

@Dao
interface RecurringDao {
    @Insert
    suspend fun insert(row: RecurringFoodEntity): Long

    @Query("SELECT * FROM recurring_food WHERE active = 1 AND fromDate <= :date")
    suspend fun activeOn(date: String): List<RecurringFoodEntity>

    @Query("SELECT * FROM recurring_food ORDER BY id")
    suspend fun all(): List<RecurringFoodEntity>

    @Query("UPDATE recurring_food SET active = 0 WHERE id = :id")
    suspend fun stop(id: Long)

    @Query("UPDATE recurring_food SET active = 1 WHERE id = :id")
    suspend fun resume(id: Long)

    @Query("SELECT * FROM recurring_food WHERE id = :id")
    suspend fun get(id: Long): RecurringFoodEntity?
}

@Dao
interface CheckInDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(row: CheckInEntity)

    @Query("SELECT * FROM check_in WHERE date = :date")
    fun observe(date: String): Flow<List<CheckInEntity>>

    @Query("SELECT * FROM check_in WHERE date = :date")
    suspend fun forDate(date: String): List<CheckInEntity>
}

@Dao
interface ExercisePrefDao {
    @Query("SELECT * FROM exercise_pref WHERE exerciseId = :exerciseId")
    suspend fun get(exerciseId: Long): ExercisePrefEntity?

    @Query("SELECT * FROM exercise_pref WHERE exerciseId = :exerciseId")
    fun observe(exerciseId: Long): Flow<ExercisePrefEntity?>

    @Query("SELECT * FROM exercise_pref")
    suspend fun all(): List<ExercisePrefEntity>

    @androidx.room.Upsert
    suspend fun upsert(row: ExercisePrefEntity)
}

@Dao
interface MeasurementDao {
    @Insert
    suspend fun add(row: MeasurementEntity): Long

    @Query("DELETE FROM measurement WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM measurement ORDER BY epochMs")
    fun observeAll(): Flow<List<MeasurementEntity>>

    @Query("SELECT * FROM measurement WHERE epochMs >= :fromMs ORDER BY epochMs")
    suspend fun since(fromMs: Long): List<MeasurementEntity>

    @Query("SELECT COUNT(*) FROM measurement WHERE part = :part AND epochMs BETWEEN :a AND :b")
    suspend fun countBetween(part: String, a: Long, b: Long): Int
}

@Dao
interface PhotoDao {
    @Insert
    suspend fun add(row: ProgressPhotoEntity): Long

    @Query("DELETE FROM progress_photo WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT id, epochMs, pose, thumb FROM progress_photo ORDER BY epochMs DESC")
    fun observeThumbs(): Flow<List<PhotoThumb>>

    @Query("SELECT id, epochMs, pose, thumb FROM progress_photo ORDER BY epochMs DESC")
    suspend fun thumbs(): List<PhotoThumb>

    @Query("SELECT jpeg FROM progress_photo WHERE id = :id")
    suspend fun full(id: Long): ByteArray?

    @Query("SELECT COUNT(*) FROM progress_photo")
    suspend fun count(): Int
}


@Dao
interface JournalDao {
    @Insert
    suspend fun insert(row: JournalEntryEntity): Long

    @androidx.room.Update
    suspend fun update(row: JournalEntryEntity)

    @Query("DELETE FROM journal_entry WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM journal_entry WHERE id = :id")
    suspend fun get(id: Long): JournalEntryEntity?

    @Query("SELECT * FROM journal_entry WHERE date >= :from AND date <= :to ORDER BY date, createdMs")
    fun observeBetween(from: String, to: String): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entry ORDER BY date DESC, createdMs DESC")
    fun observeAll(): Flow<List<JournalEntryEntity>>
}
