package com.localnotes.config

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Path
import java.nio.file.Paths

@Serializable
data class AppConfig(
    val port: Int = 8088,
    val notesDir: String = "",
    val logLevel: String = "INFO"
)

object ConfigLoader {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val homeDir: String = System.getProperty("user.home")
    private val appDir: Path = Paths.get(homeDir, ".local-notes")
    val configFile: File = appDir.resolve("config.json").toFile()

    fun load(): AppConfig {
        // Default config
        val defaultConfig = AppConfig()

        // Try to load from config file
        val fileConfig = if (configFile.exists()) {
            try {
                json.decodeFromString<AppConfig>(configFile.readText())
            } catch (e: Exception) {
                println("Warning: failed to parse config.json, using defaults: ${e.message}")
                null
            }
        } else null

        // Merge: config file overrides defaults, env vars override everything
        val merged = AppConfig(
            port = System.getenv("LOCAL_NOTES_PORT")?.toIntOrNull()
                ?: fileConfig?.port
                ?: defaultConfig.port,
            notesDir = System.getenv("LOCAL_NOTES_DIR")
                ?: fileConfig?.notesDir?.takeIf { it.isNotBlank() }
                ?: appDir.resolve("notes").toString(),
            logLevel = System.getenv("LOCAL_NOTES_LOG_LEVEL")
                ?: fileConfig?.logLevel
                ?: defaultConfig.logLevel
        )

        // Ensure notes directory exists
        val notesPath = Paths.get(merged.notesDir)
        notesPath.toFile().mkdirs()

        // Ensure app directory exists
        appDir.toFile().mkdirs()

        return merged
    }
}
