package com.kochbananenchips.getreadydeck.repository

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path.Companion.toPath

@Serializable
data class AppSettings(
    val geminiApiKey: String = ""
)

interface SettingsRepository {
    fun getSettings(): AppSettings
    fun saveSettings(settings: AppSettings)
}

class FileSettingsRepository(
    private val storageDir: String,
    private val fileSystem: FileSystem = FileSystem.SYSTEM
) : SettingsRepository {

    private val filePath = "$storageDir/settings.json".toPath()
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private var cachedSettings: AppSettings? = null

    override fun getSettings(): AppSettings {
        cachedSettings?.let { return it }
        if (!fileSystem.exists(filePath)) {
            return AppSettings()
        }
        return try {
            val jsonStr = fileSystem.read(filePath) {
                readUtf8()
            }
            val settings = json.decodeFromString(AppSettings.serializer(), jsonStr)
            cachedSettings = settings
            settings
        } catch (e: Exception) {
            e.printStackTrace()
            AppSettings()
        }
    }

    override fun saveSettings(settings: AppSettings) {
        cachedSettings = settings
        try {
            val parent = filePath.parent
            if (parent != null && !fileSystem.exists(parent)) {
                fileSystem.createDirectories(parent)
            }
            val jsonStr = json.encodeToString(AppSettings.serializer(), settings)
            fileSystem.write(filePath) {
                writeUtf8(jsonStr)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
