package com.maverick.puddle.widget

// Android queues taps while a reaction plays and delivers them just after it ends, without
// saying when they were made. So each pet reacts once, until the queue has run dry.
class TapGate {

    private val alreadyReacted = mutableSetOf<Pet>()
    private var queueLastSeenAt = 0L

    fun shouldReact(pet: Pet, nowMillis: Long, ignoreWindowMillis: Int): Boolean {
        val queueHasRunDry = nowMillis - queueLastSeenAt >= ignoreWindowMillis
        if (queueHasRunDry) alreadyReacted.clear()
        if (pet !in alreadyReacted) return true
        queueLastSeenAt = nowMillis
        return false
    }

    fun reactionEnded(pet: Pet, nowMillis: Long) {
        alreadyReacted += pet
        queueLastSeenAt = nowMillis
    }
}
