package com.maverick.puddle.widget

// Android queues taps while a reaction plays and delivers them just after it ends.
// Those late arrivals are what this drops.
class TapGate {

    private var lastReactionEndedAt: Long? = null

    fun shouldReact(nowMillis: Long, ignoreWindowMillis: Int): Boolean {
        val endedAt = lastReactionEndedAt ?: return true
        return nowMillis - endedAt >= ignoreWindowMillis
    }

    fun reactionEnded(nowMillis: Long) {
        lastReactionEndedAt = nowMillis
    }
}
