package com.maverick.puddle.shared.config

import com.maverick.puddle.shared.pet.PetReaction
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The result of reading a config from JSON text. */
sealed interface ParsedBehaviourConfig {
    data class Success(val config: BehaviourConfig) : ParsedBehaviourConfig
    data class Failure(val problem: ConfigProblem) : ParsedBehaviourConfig
}

/**
 * Reads the `behaviour` section of the config file.
 *
 * This only turns text into a [BehaviourConfig]. Whether that config makes sense is
 * decided afterwards by [BehaviourConfigValidation].
 *
 * The file looks like this. Sections this module does not know, such as `android`,
 * are ignored:
 *
 *     {
 *       "schemaVersion": 1,
 *       "behaviour": {
 *         "sleep": { "from": "22:00", "until": "07:00" },
 *         "treat": { "enabled": true },
 *         "tapReactions": ["bounce", "wobble", "spin"]
 *       }
 *     }
 */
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
            // The JSON library reports every reading failure (not JSON, a missing key,
            // a wrong type) as a kind of IllegalArgumentException.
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

    /** Accepts exactly HH:MM, such as "07:00". Returns null for anything else. */
    private fun parseTime(text: String): LocalTime? {
        if (!timeFormat.matches(text)) return null
        return try {
            LocalTime.parse(text)
        } catch (e: IllegalArgumentException) {
            null // the right shape, but not a real time, such as "25:00"
        }
    }
}

// The shape of the JSON file. These classes exist only to be read from JSON.
//
// No field has a default value. A missing key is therefore an error, and no behaviour
// value can hide in this code instead of being written in the config.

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
