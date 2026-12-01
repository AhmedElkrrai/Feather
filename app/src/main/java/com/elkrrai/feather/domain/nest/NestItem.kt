package com.elkrrai.feather.domain.nest

/**
 * The things that can come to the bird's nest, each earned by an ordinary milestone. They are only
 * decoration: permanent once earned, never time-limited, never paid for, never random.
 */
enum class NestItem(val id: String) {
    /** A scarf, after the tenth finished task. */
    SCARF("scarf"),

    /** Fairy lights, after the first backup. */
    FAIRY_LIGHTS("fairy_lights"),

    /** Bunting, after a habit has met its weekly goal four weeks in a row. */
    BUNTING("bunting"),

    /** A lantern, after ten reminders have been set. */
    LANTERN("lantern"),

    /** A patch of moss, after three tags of your own. */
    MOSS("moss"),

    /** Tiny glasses, after the 25th finished task. */
    GLASSES("glasses"),

    /** A flower pot, after the first task added by voice. */
    FLOWER_POT("flower_pot"),

    /** A party hat, after the 100th finished task. */
    PARTY_HAT("party_hat"),

    /** A basket of acorns, once a habit's tree is full: its weekly goal met in thirteen weeks. */
    ACORN_BASKET("acorn_basket"),

    /** Mushrooms, after habits were logged on a hundred different days. */
    MUSHROOMS("mushrooms"),

    /** A wind chime, after something was finished in ten different weeks. */
    WIND_CHIME("wind_chime"),

    /** Books, after the 25th finished subtask. */
    BOOKS("books");

    companion object {
        fun fromId(id: String): NestItem? = entries.firstOrNull { it.id == id }
    }
}

const val SCARF_AT = 10
const val GLASSES_AT = 25
const val PARTY_HAT_AT = 100
const val LANTERN_REMINDERS = 10
const val MOSS_TAGS = 3
const val BUNTING_WEEKS = 4
const val BASKET_WEEKS = 13
const val MUSHROOM_DAYS = 100
const val CHIME_WEEKS = 10
const val BOOKS_SUBTASKS = 25

/** What the person has done so far, as far as the nest cares. */
data class NestFacts(
    val tasksFinished: Int = 0,
    val backedUp: Boolean = false,
    val habitKeptFourWeeks: Boolean = false,
    val remindersSet: Int = 0,
    val tagsMade: Int = 0,
    val voiceUsed: Boolean = false,
    /** The most weeks any one habit has met its goal. */
    val habitWeeksMet: Int = 0,
    /** The days on which any habit was logged. */
    val habitDays: Int = 0,
    /** The weeks in which a task was finished or a habit logged. */
    val activeWeeks: Int = 0,
    val subtasksDone: Int = 0,
)

/** Whether [fact]s are enough to have earned this item. */
fun NestItem.isEarnedBy(fact: NestFacts): Boolean = when (this) {
    NestItem.SCARF -> fact.tasksFinished >= SCARF_AT
    NestItem.FAIRY_LIGHTS -> fact.backedUp
    NestItem.BUNTING -> fact.habitKeptFourWeeks
    NestItem.LANTERN -> fact.remindersSet >= LANTERN_REMINDERS
    NestItem.MOSS -> fact.tagsMade >= MOSS_TAGS
    NestItem.GLASSES -> fact.tasksFinished >= GLASSES_AT
    NestItem.FLOWER_POT -> fact.voiceUsed
    NestItem.PARTY_HAT -> fact.tasksFinished >= PARTY_HAT_AT
    NestItem.ACORN_BASKET -> fact.habitWeeksMet >= BASKET_WEEKS
    NestItem.MUSHROOMS -> fact.habitDays >= MUSHROOM_DAYS
    NestItem.WIND_CHIME -> fact.activeWeeks >= CHIME_WEEKS
    NestItem.BOOKS -> fact.subtasksDone >= BOOKS_SUBTASKS
}

/** Everything [fact]s have earned so far. */
fun earnedNestItems(fact: NestFacts): Set<NestItem> = NestItem.entries.filter { it.isEarnedBy(fact) }.toSet()

/** How far along a milestone is, as (done, needed), for the items that count something; null for the rest. */
fun NestItem.progress(fact: NestFacts): Pair<Int, Int>? = when (this) {
    NestItem.SCARF -> fact.tasksFinished.coerceAtMost(SCARF_AT) to SCARF_AT
    NestItem.LANTERN -> fact.remindersSet.coerceAtMost(LANTERN_REMINDERS) to LANTERN_REMINDERS
    NestItem.MOSS -> fact.tagsMade.coerceAtMost(MOSS_TAGS) to MOSS_TAGS
    NestItem.GLASSES -> fact.tasksFinished.coerceAtMost(GLASSES_AT) to GLASSES_AT
    NestItem.PARTY_HAT -> fact.tasksFinished.coerceAtMost(PARTY_HAT_AT) to PARTY_HAT_AT
    NestItem.ACORN_BASKET -> fact.habitWeeksMet.coerceAtMost(BASKET_WEEKS) to BASKET_WEEKS
    NestItem.MUSHROOMS -> fact.habitDays.coerceAtMost(MUSHROOM_DAYS) to MUSHROOM_DAYS
    NestItem.WIND_CHIME -> fact.activeWeeks.coerceAtMost(CHIME_WEEKS) to CHIME_WEEKS
    NestItem.BOOKS -> fact.subtasksDone.coerceAtMost(BOOKS_SUBTASKS) to BOOKS_SUBTASKS
    NestItem.FAIRY_LIGHTS, NestItem.BUNTING, NestItem.FLOWER_POT -> null
}
