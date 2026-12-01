package com.muthukumar.atlas.model

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * FSRS-6 with the default parameters, written to match py-fsrs 6 (learning steps 1m/10m,
 * relearning 10m, desired retention 0.9, no fuzz). Nothing here is user-tunable (principle 5).
 */
object Scheduler {
    val W = doubleArrayOf(
        0.212, 1.2931, 2.3065, 8.2956, 6.4133, 0.8334, 3.0194, 0.001, 1.8722, 0.1666, 0.796,
        1.4835, 0.0614, 0.2629, 1.6483, 0.6014, 1.8729, 0.5425, 0.0912, 0.0658, 0.1542,
    )
    const val RETENTION = 0.9
    const val MAX_DAYS = 36500
    const val MATURE_DAYS = 21
    private val LEARNING_STEPS = longArrayOf(60_000L, 600_000L)
    private val RELEARNING_STEPS = longArrayOf(600_000L)
    private const val DAY = 86_400_000L

    private val decay = -W[20]
    private val factor = 0.9.pow(1 / decay) - 1

    fun retrievability(f: Fsrs, now: Long): Double {
        if (f.state == CardState.New || f.stability <= 0) return 0.0
        val days = max(0.0, (now - f.lastReview).toDouble() / DAY)
        return (1 + factor * days / f.stability).pow(decay)
    }

    private fun clampD(d: Double) = d.coerceIn(1.0, 10.0)
    private fun clampS(s: Double) = max(s, 0.001)
    private fun initS(g: Grade) = clampS(W[g.value - 1])
    private fun initD(g: Grade) = clampD(W[4] - exp(W[5] * (g.value - 1)) + 1)

    private fun nextD(d: Double, g: Grade): Double {
        val delta = -(W[6] * (g.value - 3))
        val damped = d + (10.0 - d) * delta / 9.0
        return clampD(W[7] * initD(Grade.Easy) + (1 - W[7]) * damped)
    }

    private fun shortTermS(s: Double, g: Grade): Double {
        var inc = exp(W[17] * (g.value - 3 + W[18])) * s.pow(-W[19])
        if (g == Grade.Good || g == Grade.Easy) inc = max(inc, 1.0)
        return clampS(s * inc)
    }

    private fun recallS(d: Double, s: Double, r: Double, g: Grade): Double {
        val hard = if (g == Grade.Hard) W[15] else 1.0
        val easy = if (g == Grade.Easy) W[16] else 1.0
        return clampS(s * (1 + exp(W[8]) * (11 - d) * s.pow(-W[9]) * (exp((1 - r) * W[10]) - 1) * hard * easy))
    }

    private fun forgetS(d: Double, s: Double, r: Double): Double {
        val long = W[11] * d.pow(-W[12]) * ((s + 1).pow(W[13]) - 1) * exp((1 - r) * W[14])
        val short = s / exp(W[17] * W[18])
        return clampS(min(long, short))
    }

    private fun nextS(d: Double, s: Double, r: Double, g: Grade) =
        if (g == Grade.Again) forgetS(d, s, r) else recallS(d, s, r, g)

    fun intervalDays(s: Double): Int {
        val i = s / factor * (RETENTION.pow(1 / decay) - 1)
        return i.roundToInt().coerceIn(1, MAX_DAYS)
    }

    /** The card's next state after [g] at [now]. */
    fun review(f: Fsrs, g: Grade, now: Long): Fsrs {
        val sinceDays = if (f.lastReview == 0L) Double.MAX_VALUE else (now - f.lastReview).toDouble() / DAY
        var s: Double
        var d: Double
        if (f.state == CardState.New || f.stability <= 0) {
            s = initS(g); d = initD(g)
        } else if (sinceDays < 1) {
            s = shortTermS(f.stability, g); d = nextD(f.difficulty, g)
        } else {
            val r = retrievability(f, now)
            s = nextS(f.difficulty, f.stability, r, g); d = nextD(f.difficulty, g)
        }

        var state: CardState
        var step = f.step
        val intervalMs: Long
        when (f.state) {
            CardState.New, CardState.Learning, CardState.Relearning -> {
                val steps = if (f.state == CardState.Relearning) RELEARNING_STEPS else LEARNING_STEPS
                state = if (f.state == CardState.Relearning) CardState.Relearning else CardState.Learning
                if (f.state == CardState.New) step = 0
                if (step >= steps.size && g != Grade.Again) {
                    state = CardState.Review; intervalMs = intervalDays(s) * DAY
                } else when (g) {
                    Grade.Again -> { step = 0; intervalMs = steps[0] }
                    Grade.Hard -> intervalMs = when {
                        step == 0 && steps.size == 1 -> (steps[0] * 1.5).toLong()
                        step == 0 -> (steps[0] + steps[1]) / 2
                        else -> steps[step]
                    }
                    Grade.Good -> if (step + 1 >= steps.size) {
                        state = CardState.Review; step = 0; intervalMs = intervalDays(s) * DAY
                    } else { step += 1; intervalMs = steps[step] }
                    Grade.Easy -> { state = CardState.Review; step = 0; intervalMs = intervalDays(s) * DAY }
                }
            }
            CardState.Review -> {
                if (g == Grade.Again) {
                    state = CardState.Relearning; step = 0; intervalMs = RELEARNING_STEPS[0]
                } else {
                    state = CardState.Review; intervalMs = intervalDays(s) * DAY
                }
            }
        }
        val days = if (state == CardState.Review) (intervalMs / DAY).toInt() else 0
        return f.copy(
            state = state, step = step, stability = s, difficulty = d,
            due = now + intervalMs, lastReview = now,
            reps = f.reps + 1,
            lapses = f.lapses + if (f.state == CardState.Review && g == Grade.Again) 1 else 0,
            scheduledDays = days,
            learned = f.learned || state == CardState.Review,
            matured = f.matured || days >= MATURE_DAYS,
        )
    }

    /** "10m", "2d", "5mo" for each grade button. */
    fun preview(f: Fsrs, now: Long): Map<Grade, String> = Grade.entries.associateWith { g -> formatInterval(review(f, g, now).due - now) }

    fun formatInterval(ms: Long): String {
        val m = ms / 60_000.0
        return when {
            m < 60 -> "${max(1, m.roundToInt())}m"
            m < 60 * 24 -> "${(m / 60).roundToInt()}h"
            m < 60 * 24 * 30 -> "${(m / 1440).roundToInt()}d"
            m < 60 * 24 * 365 -> "${(m / 43200).roundToInt()}mo"
            else -> {
                val y = m / 525600
                if (y < 10) "%.1fy".format(y).replace(".0y", "y") else "${y.roundToInt()}y"
            }
        }
    }
}

/**
 * The day's queue (flow 5): due cards first, most overdue first, then new cards up to the daily
 * limit, one new card after every 4 reviews.
 */
object ReviewQueue {
    fun build(cards: List<Card>, now: Long, newLeftToday: Int, dayStart: Long, topicId: String? = null, all: Boolean = topicId == null): List<Card> {
        val scoped = cards.filter { it.deletedAt == null && (all || it.topicId == topicId) }
        val due = scoped.filter { !it.isNew && it.fsrs.due <= now }.sortedBy { it.fsrs.due }
        val fresh = scoped.filter { it.isNew && it.createdAt < dayStart }.sortedBy { it.createdAt }.take(max(0, newLeftToday))
        val out = ArrayList<Card>(due.size + fresh.size)
        var d = 0; var n = 0
        while (d < due.size || n < fresh.size) {
            repeat(4) { if (d < due.size) out += due[d++] }
            if (n < fresh.size) out += fresh[n++]
            if (d >= due.size) while (n < fresh.size) out += fresh[n++]
        }
        return out
    }

    /** Cards still waiting in today's queue, for counts on Today and the tab bar. */
    fun dueCount(cards: List<Card>, now: Long, newLeftToday: Int, dayStart: Long): Int =
        cards.count { it.deletedAt == null && !it.isNew && it.fsrs.due <= now } +
            min(max(0, newLeftToday), cards.count { it.deletedAt == null && it.isNew && it.createdAt < dayStart })
}
