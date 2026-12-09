package uk.woozy.fit.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A tracked nutrient. [hcField] names the matching Health Connect NutritionRecord field, when there is one. */
@Entity(tableName = "nutrient")
data class NutrientEntity(
    @PrimaryKey val key: String,
    val name: String,
    val unit: String,
    val grp: String,
    val hcField: String?,
    val sort: Int,
)

/** One target per nutrient (or per other measure such as steps). [kind] is "goal" or "max". */
@Entity(tableName = "target")
data class TargetEntity(
    @PrimaryKey val key: String,
    val value: Double,
    val kind: String,
)

@Entity(tableName = "exercise", indices = [Index("name")])
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val muscle: String,
    val equipment: String,
    val instructions: String = "",
    val custom: Boolean = false,
)

@Entity(tableName = "weight_entry", indices = [Index("epochMs")])
data class WeightEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochMs: Long,
    val kg: Double,
    /** "manual", "scale" or "import". */
    val source: String,
    /** Body fat %, when known (desktop weigh-ins can carry it). Added in schema 7. */
    val fatPct: Double? = null,
)

@Entity(tableName = "water_entry", indices = [Index("epochMs")])
data class WaterEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochMs: Long,
    val ml: Int,
)

/** Small key-value rows for things like the seed version. */
@Entity(tableName = "meta")
data class MetaEntity(
    @PrimaryKey val key: String,
    val value: String,
)

/** A saved workout: sections and exercises live in [TemplateItemEntity]. */
@Entity(tableName = "workout_template")
data class WorkoutTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val focus: String = "",
)

@Entity(
    tableName = "template_item",
    foreignKeys = [
        ForeignKey(WorkoutTemplateEntity::class, parentColumns = ["id"], childColumns = ["templateId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(ExerciseEntity::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.RESTRICT),
    ],
    indices = [Index("templateId"), Index("exerciseId")],
)
data class TemplateItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val templateId: Long,
    /** Section key: warm_up, workout or cool_down. */
    val section: String,
    val position: Int,
    val exerciseId: Long,
    val sets: Int,
    val repsMin: Int?,
    val repsMax: Int?,
    val durationSec: Int?,
    val weightKg: Double?,
    val restSec: Int,
    /** Items sharing a non-null group within a template are a superset. */
    val supersetGroup: Int?,
    val note: String,
)

@Entity(tableName = "programme")
data class ProgrammeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val startDate: String,
    val weeks: Int,
    val active: Boolean,
)

/** A weekday rule: [weekday] is 1 (Monday) to 7 (Sunday). */
@Entity(
    tableName = "programme_day",
    foreignKeys = [ForeignKey(ProgrammeEntity::class, parentColumns = ["id"], childColumns = ["programmeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("programmeId")],
)
data class ProgrammeDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programmeId: Long,
    val weekday: Int,
    val templateId: Long,
)

/**
 * One dated workout on the calendar. No foreign keys on purpose: deleting a programme or a template must never
 * remove a day that was already trained. [date] moves when rescheduled; [originalDate] never does.
 */
@Entity(tableName = "scheduled_workout", indices = [Index("date")])
data class ScheduledWorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programmeId: Long?,
    val templateId: Long,
    val templateName: String,
    val date: String,
    val originalDate: String,
    /** planned, done or skipped. */
    val status: String = "planned",
)

/** One time you trained. Sets are written the moment they change, so a killed app resumes where it was. */
@Entity(tableName = "workout_session", indices = [Index("status")])
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scheduledId: Long?,
    val templateId: Long?,
    val name: String,
    val startedMs: Long,
    val endedMs: Long? = null,
    /** active or done. */
    val status: String = "active",
    /** 1 to 5, how it felt. */
    val feeling: Int? = null,
    /** 1 to 5, last night's sleep and today's energy, rated on the finish screen (optional). */
    val sleep: Int? = null,
    val energy: Int? = null,
    /** Light session (bad day, deload): counts in your stats but is left out when working out next targets. */
    @androidx.room.ColumnInfo(defaultValue = "0") val light: Boolean = false,
)

/**
 * Your settings for one exercise, wherever it appears (GymMane's "Settings for this exercise"). Null fields fall
 * back to the programme or the app setting. [rule] is "auto" (rep range -> double progression, else linear),
 * "double", "linear" or "manual" (no suggestions).
 */
@Entity(tableName = "exercise_pref")
data class ExercisePrefEntity(
    @PrimaryKey val exerciseId: Long,
    val rule: String = "auto",
    val repsMin: Int? = null,
    val repsMax: Int? = null,
    val stepKg: Double? = null,
    val restSec: Int? = null,
    /** Sessions in a row without every rep before it suggests going lighter; 0 never. */
    val deloadAfter: Int = 3,
    /** Assisted machines: less weight is the harder direction. */
    val assisted: Boolean = false,
    /** Add warm-up sets automatically when a workout starts. */
    val warmups: Boolean = false,
    val barKg: Double? = null,
)

/**
 * One set of one exercise inside a session. Rows are created when the session starts from the template,
 * with the name copied in so later edits to the library never change a past workout.
 */
@Entity(
    tableName = "set_log",
    foreignKeys = [ForeignKey(WorkoutSessionEntity::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionId"), Index("exerciseId")],
)
data class SetLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    /** Order of the exercise within the session. */
    val position: Int,
    val setIndex: Int,
    val section: String,
    val exerciseId: Long,
    val exerciseName: String,
    val supersetGroup: Int?,
    /** Timed items (treadmill, stretches) use this instead of reps. */
    val durationSec: Int?,
    val targetRepsMin: Int?,
    val targetRepsMax: Int?,
    val restSec: Int,
    val note: String,
    /** normal, warmup, drop or failure. */
    val setType: String = "normal",
    val weightKg: Double?,
    val reps: Int?,
    val done: Boolean = false,
    val doneAtMs: Long? = null,
    /** Rate of perceived exertion, 6 to 10, when you chose to note it. */
    val rpe: Double? = null,
)

/**
 * A food, with its nutrients per 100 g in [per100] ("key=value;key=value", see Nutrients). [source] is custom,
 * off (Open Food Facts), cronometer or bundled. [servingG] is the usual serving, when there is one.
 */
@Entity(tableName = "food", indices = [Index("name"), Index("barcode")])
data class FoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val brand: String = "",
    val barcode: String? = null,
    val source: String,
    val servingG: Double? = null,
    val servingLabel: String = "",
    val per100: String,
    /** True when the source left out figures, so totals may be low. */
    val incomplete: Boolean = false,
    val createdMs: Long,
)

/**
 * One thing eaten. [nutrients] is a snapshot of the amounts actually eaten, taken when it was logged, so editing
 * or deleting the food later never changes a past day. [foodId] and [grams] are null for a quick add.
 */
@Entity(tableName = "diary_entry", indices = [Index("date"), Index("recurringId")])
data class DiaryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val meal: String,
    val foodId: Long?,
    val name: String,
    val grams: Double?,
    val nutrients: String,
    val createdMs: Long,
    /** Set when a repeat rule added this entry, so a day gets each rule once. */
    val recurringId: Long? = null,
)

/** A food logged automatically once a day (supplements, a daily coffee). */
@Entity(tableName = "recurring_food")
data class RecurringFoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val foodId: Long,
    val grams: Double,
    val meal: String,
    val active: Boolean = true,
    /** First date it applies from (ISO). */
    val fromDate: String,
)

/** Sunday check-in tick boxes. One row per date and item; [item] is mood, metrics or photo. */
@Entity(tableName = "check_in", primaryKeys = ["date", "item"])
data class CheckInEntity(
    val date: String,
    val item: String,
    val done: Boolean,
)

/** A body measurement, in centimetres. [part] is one of [Measure.PARTS]. Added in schema 10. */
@Entity(tableName = "measurement", indices = [Index("epochMs"), Index("part")])
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochMs: Long,
    val part: String,
    val cm: Double,
)

/**
 * A progress photo, kept inside the encrypted database (so it is in every backup and never leaves the phone).
 * [jpeg] is at most about 1,440 px on the long side; [thumb] is a small copy for lists. Added in schema 10.
 */
@Entity(tableName = "progress_photo", indices = [Index("epochMs")])
class ProgressPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochMs: Long,
    /** "front", "side" or "back". */
    val pose: String,
    val thumb: ByteArray,
    val jpeg: ByteArray,
)

/** The list view of a photo, without the full picture. */
class PhotoThumb(val id: Long, val epochMs: Long, val pose: String, val thumb: ByteArray)

/** Body measurement names, in the order they are shown. */
object Measure {
    val PARTS = listOf("waist", "chest", "hips", "neck", "arm", "thigh", "calf")
    val NAMES = mapOf("waist" to "Waist", "chest" to "Chest", "hips" to "Hips", "neck" to "Neck", "arm" to "Arm", "thigh" to "Thigh", "calf" to "Calf")
}


/** A journal note for a day (GymMane's Journal): a title and free text. */
@Entity(tableName = "journal_entry", indices = [Index("date")])
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** yyyy-MM-dd */
    val date: String,
    val title: String,
    val body: String,
    val createdMs: Long,
    val updatedMs: Long,
)
