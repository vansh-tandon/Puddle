package com.maverick.puddle.data

import android.content.Context
import com.maverick.puddle.shared.config.BehaviourConfig
import com.maverick.puddle.shared.config.BehaviourConfigJson
import com.maverick.puddle.shared.config.BehaviourConfigValidation
import com.maverick.puddle.shared.config.ConfigProblem
import com.maverick.puddle.shared.config.ParsedBehaviourConfig

data class PuddleConfig(
    val behaviour: BehaviourConfig,
    val timing: AndroidTiming,
)

sealed interface ConfigLoad {
    data class Loaded(val config: PuddleConfig) : ConfigLoad
    data class BehaviourRejected(val problem: ConfigProblem) : ConfigLoad
    data class TimingRejected(val problem: TimingProblem) : ConfigLoad
}

object PuddleConfigReader {

    fun read(text: String): ConfigLoad {
        val behaviour = when (val parsed = BehaviourConfigJson.parse(text)) {
            is ParsedBehaviourConfig.Failure -> return ConfigLoad.BehaviourRejected(parsed.problem)
            is ParsedBehaviourConfig.Success -> parsed.config
        }
        BehaviourConfigValidation.problemWith(behaviour)?.let { return ConfigLoad.BehaviourRejected(it) }

        val timing = AndroidTimingJson.parse(text)
            ?: return ConfigLoad.TimingRejected(TimingProblem.MalformedJson)
        AndroidTimingValidation.problemWith(timing)?.let { return ConfigLoad.TimingRejected(it) }

        return ConfigLoad.Loaded(PuddleConfig(behaviour, timing))
    }
}

fun interface ConfigSource {
    fun load(): ConfigLoad
}

class ConfigLoader(private val context: Context) : ConfigSource {

    override fun load(): ConfigLoad {
        val text = context.assets.open(BUNDLED_CONFIG_FILE).bufferedReader().use { it.readText() }
        return PuddleConfigReader.read(text)
    }

    companion object {
        const val BUNDLED_CONFIG_FILE = "pet_config.json"
    }
}
