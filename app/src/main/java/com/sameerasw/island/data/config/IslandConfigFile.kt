package com.sameerasw.island.data.config

import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.sameerasw.island.data.IslandSettings
import java.time.Instant
import java.time.temporal.ChronoUnit

enum class ConfigError { INVALID, WRONG_FEATURE, NEWER_SCHEMA, EMPTY }

sealed interface ConfigReadResult {
    data class Success(val values: Map<String, Any>, val replacesAll: Boolean) : ConfigReadResult

    data class Failure(val error: ConfigError) : ConfigReadResult
}

// These formats are shared with Essentials, so files must stay readable in both apps
object IslandConfigFile {
    const val ESSENTIALS_SECTION = "essentials_prefs"
    const val SHARED_FORMAT = "essentials-config"
    const val SHARED_SCHEMA = 1
    const val SHARED_FEATURE = "Island"

    private val gson = GsonBuilder().setPrettyPrinting().create()

    private val deviceState = setOf(
        IslandSettings.KEY_ONBOARDING_DONE,
        IslandSettings.KEY_MAC_BATTERY_LEVEL,
        IslandSettings.KEY_MAC_BATTERY_IS_CHARGING,
        IslandSettings.KEY_AIRSYNC_MAC_CONNECTED,
        IslandSettings.KEY_ISLAND_PREVIEW_RING,
        IslandSettings.KEY_ISLAND_PREVIEW_STAGE,
    )

    // Settings Island uses that Essentials keeps outside the island_ prefix
    private val sharedWithEssentials = setOf(
        "app_haptics_enabled",
        "app_haptics_mode",
        "flashlight_fade_enabled",
        IslandSettings.KEY_FREEZE_SELECTED_APPS,
        IslandSettings.KEY_USE_SYSTEM_FONT,
        IslandSettings.KEY_AIRSYNC_CONNECTION_ENABLED,
        IslandSettings.KEY_SHOW_BLUETOOTH_DEVICES,
        IslandSettings.KEY_BATTERY_SEPARATE_CHANNELS,
        IslandSettings.KEY_BATTERY_SHOW_PERCENTAGE,
        IslandSettings.KEY_BATTERY_WIDGET_MAX_DEVICES,
        IslandSettings.KEY_MARQUEE_SPEED,
        IslandSettings.KEY_DUO_BATTERY_CHARGING_COLOR_ENABLED,
        IslandSettings.KEY_DUO_BATTERY_CHARGING_COLOR,
        IslandSettings.KEY_DUO_BATTERY_POWER_SAVE_COLOR_ENABLED,
        IslandSettings.KEY_DUO_BATTERY_POWER_SAVE_COLOR,
        IslandSettings.KEY_DUO_BATTERY_LOW_COLOR_ENABLED,
        IslandSettings.KEY_DUO_BATTERY_LOW_COLOR,
        IslandSettings.KEY_DUO_BATTERY_CRITICAL_COLOR_ENABLED,
        IslandSettings.KEY_DUO_BATTERY_CRITICAL_COLOR,
        IslandSettings.KEY_DUO_BATTERY_LOW_LEVEL,
        IslandSettings.KEY_DUO_BATTERY_CRITICAL_LEVEL,
        IslandSettings.KEY_STATUS_GLANCE_CALENDAR_TIMEFRAME,
        IslandSettings.KEY_STATUS_GLANCE_CALENDAR_SELECTED_CALENDARS,
        IslandSettings.KEY_STATUS_GLANCE_CALENDAR_SHOW_ALL_DAY,
    )

    private val retired = setOf("island_statusbar_aware_width", "island_statusbar_aware_width_reset_v1")

    fun isPortable(key: String): Boolean = key !in deviceState

    fun acceptsFromEssentials(key: String): Boolean {
        val base = key.substringBefore('@')
        return isPortable(base) && base !in retired && (base.startsWith("island_") || base in sharedWithEssentials)
    }

    fun write(values: Map<String, Any?>, versionName: String, versionCode: Int): String {
        val portable = values.toSortedMap().filterKeys(::isPortable)
        val entries = portable.mapNotNull { (key, value) -> value?.let(::entryOf)?.let { key to it } }.toMap()
        val shared = portable.mapNotNull { (key, value) ->
            SharedSettingSchema.clean(key, gson.toJsonTree(value))?.let(::entryOf)?.let { key to it }
        }.toMap()
        return gson.toJson(
            linkedMapOf(
                "format" to SHARED_FORMAT,
                "schema" to SHARED_SCHEMA,
                "feature" to SHARED_FEATURE,
                "appVersionName" to versionName,
                "appVersionCode" to versionCode,
                "createdAt" to Instant.now().truncatedTo(ChronoUnit.SECONDS).toString(),
                "data" to shared,
                IslandSettings.PREFS_NAME to entries,
            ),
        )
    }

    fun read(json: String): ConfigReadResult {
        val root = runCatching { JsonParser.parseString(json) as? JsonObject }.getOrNull()
            ?: return ConfigReadResult.Failure(ConfigError.INVALID)
        root.section(IslandSettings.PREFS_NAME)?.let { return backup(it, ::isPortable) }
        root.section(ESSENTIALS_SECTION)?.let { section ->
            // Island is usually turned off in Essentials once this app takes over
            return backup(section) { it != IslandSettings.KEY_ISLAND_ENABLED && acceptsFromEssentials(it) }
        }
        return shared(root)
    }

    private fun backup(section: JsonObject, accepts: (String) -> Boolean): ConfigReadResult {
        val values = section.entrySet().filter { accepts(it.key) }.mapNotNull { (key, element) ->
            runCatching { valueOf(element.asJsonObject) }.getOrNull()?.let { key to it }
        }.toMap()
        if (values.isEmpty()) return ConfigReadResult.Failure(ConfigError.EMPTY)
        return ConfigReadResult.Success(values, replacesAll = true)
    }

    private fun shared(root: JsonObject): ConfigReadResult {
        if (root.text("format") != SHARED_FORMAT) return ConfigReadResult.Failure(ConfigError.INVALID)
        val schema = runCatching { root.get("schema").asInt }.getOrNull()
            ?: return ConfigReadResult.Failure(ConfigError.INVALID)
        if (schema > SHARED_SCHEMA) return ConfigReadResult.Failure(ConfigError.NEWER_SCHEMA)
        if (root.text("feature") != SHARED_FEATURE) return ConfigReadResult.Failure(ConfigError.WRONG_FEATURE)
        val data = root.section("data") ?: return ConfigReadResult.Failure(ConfigError.INVALID)
        // Per-display values belong to the phone that shared them
        val values = data.entrySet().filter { '@' !in it.key && acceptsFromEssentials(it.key) }.mapNotNull { (key, element) ->
            (element as? JsonObject)?.get("value")?.let { SharedSettingSchema.clean(key, it) }?.let { key to it }
        }.toMap()
        if (values.isEmpty()) return ConfigReadResult.Failure(ConfigError.EMPTY)
        return ConfigReadResult.Success(values, replacesAll = false)
    }

    private fun entryOf(value: Any): Map<String, Any>? {
        val type = when (value) {
            is Boolean -> "Boolean"
            is Int -> "Int"
            is Long -> "Long"
            is Float -> "Float"
            is String -> "String"
            is Set<*> -> "StringSet"
            else -> return null
        }
        return linkedMapOf("type" to type, "value" to value)
    }

    private fun valueOf(entry: JsonObject): Any? {
        val value = entry.get("value")
        return when (entry.get("type").asString) {
            "Boolean" -> value.asBoolean
            "Int" -> value.asInt
            "Long" -> value.asLong
            "Float" -> value.asFloat
            "String" -> value.asString
            "StringSet" -> value.asJsonArray.map { it.asString }.toSet()
            else -> null
        }
    }

    private fun JsonObject.section(name: String): JsonObject? = get(name) as? JsonObject

    private fun JsonObject.text(name: String): String? =
        get(name)?.takeIf { it.isJsonPrimitive }?.asString
}
