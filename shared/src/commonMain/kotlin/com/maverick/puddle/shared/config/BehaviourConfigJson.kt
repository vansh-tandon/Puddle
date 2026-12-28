package com.maverick.puddle.shared.config

import com.maverick.puddle.shared.pet.PetReaction
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

sealed interface ParsedBehaviourConfig {
    data class Success(val config: BehaviourConfig) : ParsedBehaviourConfig
    data class Failure(val problem: ConfigProblem) : ParsedBehaviourConfig
}

object BehaviourConfigJson {

    const val SUPPORTED_SCHEMA_VERSION = 1

    private val json = Json { ignoreUnknownKeys = true }

    private val timeFormat = Regex("""\d{2}:\d{2}""")

    private val reactionsByName = mapOf(
        "bounce" to PetReaction.Bounce,
        "wobble" to PetReaction.Wobble,
        "spin" to PetReaction.Spin,
        "treat" to PetReaction.Treat,
        "grumpy" to PetReaction.Grumpy,
    )

    fun parse(text: String): ParsedBehaviourConfig {
        val file = try {
            json.decodeFromString<ConfigFileDto>(text)
        } catch (e: IllegalArgumentException) {
            return ParsedBehaviourConfig.Failure(ConfigProblem.MalformedJson)
        }
        if (file.schemaVersion != SUPPORTED_SCHEMA_VERSION) {
            return ParsedBehaviourConfig.Failure(ConfigProblem.UnsupportedSchemaVersion)
        }

        val behaviour = file.behaviour
        val from = parseTime(behaviour.sleep.from)
        val until = parseTime(behaviour.sleep.until)
        if (from == null || until == null) {
            return ParsedBehaviourConfig.Failure(ConfigProblem.InvalidSleepTime)
        }

        val reactions = behaviour.tapReactions.map { name ->
            reactionsByName[name] ?: return ParsedBehaviourConfig.Failure(ConfigProblem.UnknownReaction)
        }

        return ParsedBehaviourConfig.Success(
            BehaviourConfig(
                sleep = SleepWindow(from = from, until = until),
                treatsEnabled = behaviour.treat.enabled,
                tapReactions = reactions,
            ),
        )
    }

    private fun parseTime(text: String): LocalTime? {
        if (!timeFormat.matches(text)) return null
        return try {
            LocalTime.parse(text)
        } catch (e: IllegalArgumentException) {
            null
        }
    }
}

// No defaults on purpose: a missing key must fail instead of falling back to a value in code.

@Serializable
private data class ConfigFileDto(
    val schemaVersion: Int,
    val behaviour: BehaviourDto,
)

@Serializable
private data class BehaviourDto(
    val sleep: SleepDto,
    val treat: TreatDto,
    val tapReactions: List<String>,
)

@Serializable
private data class SleepDto(
    val from: String,
    val until: String,
)

@Serializable
private data class TreatDto(
    val enabled: Boolean,
)
