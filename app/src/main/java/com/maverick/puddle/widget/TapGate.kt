package com.maverick.puddle.widget

/**
 * Decides whether a tap should be answered or dropped.
 *
 * While a reaction plays, the app holds its tap handler open, and Android does not
 * deliver further taps: it queues them. When the handler is released, each queued tap
 * arrives a few milliseconds later. Without this gate, five quick taps would play five
 * reactions in a row.
 *
 * A queued tap cannot say when the finger actually touched the screen. But it always
 * arrives just after a reaction ends, so that is what the gate looks for.
 *
 * Times are milliseconds on a clock that only moves forward (time since boot).
 */
class TapGate {

    private var lastReactionEndedAt: Long? = null

    /** True if a tap arriving at [nowMillis] should get a reaction. */
    fun shouldReact(nowMillis: Long, ignoreWindowMillis: Int): Boolean {
        val endedAt = lastReactionEndedAt ?: return true // no reaction yet in this app process
        return nowMillis - endedAt >= ignoreWindowMillis
    }

    fun reactionEnded(nowMillis: Long) {
        lastReactionEndedAt = nowMillis
    }
}
