package com.example.hrhostclone.data.config

import android.content.Context
import com.example.hrhostclone.core.model.AppConfig
import com.example.hrhostclone.core.model.AppLanguage
import java.util.Locale
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

interface ConfigRepository {
    val config: StateFlow<AppConfig>
    fun load(): AppConfig
    fun update(transform: (AppConfig) -> AppConfig)
    fun importJson(json: String): AppConfig
    fun exportJson(): String
}

@Singleton
class SharedPreferencesConfigRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val codec: AppConfigCodec,
) : ConfigRepository {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val mutableConfig = MutableStateFlow(readStoredConfig())

    override val config: StateFlow<AppConfig> = mutableConfig.asStateFlow()

    override fun load(): AppConfig = mutableConfig.value

    override fun update(transform: (AppConfig) -> AppConfig) {
        val updated = transform(mutableConfig.value)
        mutableConfig.value = updated
        persist(updated)
    }

    override fun importJson(json: String): AppConfig {
        val decoded = codec.decode(JSONObject(json), mutableConfig.value)
        mutableConfig.value = decoded
        persist(decoded)
        return decoded
    }

    override fun exportJson(): String = codec.encode(mutableConfig.value).toString(2)

    private fun readStoredConfig(): AppConfig {
        val fallback = defaultConfig()
        val raw = preferences.getString(CONFIG_KEY, null) ?: return fallback
        return runCatching { codec.decode(JSONObject(raw), fallback) }.getOrDefault(fallback)
    }

    private fun persist(config: AppConfig) {
        preferences.edit().putString(CONFIG_KEY, codec.encode(config).toString()).apply()
    }

    private fun defaultConfig(): AppConfig {
        val locale = Locale.getDefault()
        val language = when {
            locale.language.equals("zh", ignoreCase = true) && locale.country.uppercase(Locale.ROOT) in setOf("TW", "HK", "MO") ->
                AppLanguage.TraditionalChinese
            locale.language.equals("zh", ignoreCase = true) -> AppLanguage.SimplifiedChinese
            else -> AppLanguage.English
        }
        return AppConfig(appearance = AppConfig().appearance.copy(language = language))
    }

    private companion object {
        const val PREFERENCES_NAME = "hx_host_prefs"
        const val CONFIG_KEY = "app_auto_config_json"
    }
}
