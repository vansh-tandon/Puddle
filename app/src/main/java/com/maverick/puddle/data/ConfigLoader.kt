package com.maverick.puddle.data

import android.content.Context
import com.maverick.puddle.shared.config.BehaviourConfig
import com.maverick.puddle.shared.config.BehaviourConfigJson
import com.maverick.puddle.shared.config.BehaviourConfigValidation
import com.maverick.puddle.shared.config.ConfigProblem
import com.maverick.puddle.shared.config.ParsedBehaviourConfig

/** Everything the Android app needs from the config file, already checked. */
data class PuddleConfig(
    val behaviour: BehaviourConfig,
    val timing: AndroidTiming,
)

/**
 * The result of loading the config. If either half is wrong, the whole config is
 * rejected: a half-accepted config would be hard to reason about.
 */
sealed interface ConfigLoad {
    data class Loaded(val config: PuddleConfig) : ConfigLoad
    data class BehaviourRejected(val problem: ConfigProblem) : ConfigLoad
    data class TimingRejected(val problem: TimingProblem) : ConfigLoad
}

/** Turns the text of a config file into a checked [PuddleConfig]. Needs no Android. */
object PuddleConfigReader {

    fun read(text: String): ConfigLoad {
        // The behaviour half is read and checked by the shared module.
        val behaviour = when (val parsed = BehaviourConfigJson.parse(text)) {
            is ParsedBehaviourConfig.Failure -> return ConfigLoad.BehaviourRejected(parsed.problem)
            is ParsedBehaviourConfig.Success -> parsed.config
        }
        BehaviourConfigValidation.problemWith(behaviour)?.let { return ConfigLoad.BehaviourRejected(it) }

        // The timing half belongs to Android.
        val timing = AndroidTimingJson.parse(text)
            ?: return ConfigLoad.TimingRejected(TimingProblem.MalformedJson)
        AndroidTimingValidation.problemWith(timing)?.let { return ConfigLoad.TimingRejected(it) }

        return ConfigLoad.Loaded(PuddleConfig(behaviour, timing))
    }
}

/** Anything that can supply the config. Tests supply one without Android. */
fun interface ConfigSource {
    fun load(): ConfigLoad
}

/** Loads the config file that ships inside the app. */
class ConfigLoader(private val context: Context) : ConfigSource {

    override fun load(): ConfigLoad {
        val text = context.assets.open(BUNDLED_CONFIG_FILE).bufferedReader().use { it.readText() }
        return PuddleConfigReader.read(text)
    }

    companion object {
        const val BUNDLED_CONFIG_FILE = "pet_config.json"
    }
}
