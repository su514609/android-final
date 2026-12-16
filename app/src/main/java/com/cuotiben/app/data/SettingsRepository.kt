package com.cuotiben.app.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * 设置项存储：API Key、模型服务商与每日提醒配置。
 * 优先使用 EncryptedSharedPreferences 加密落盘；设备不支持时回退普通存储。
 * 首次启动时把旧版本明文存储的配置迁移到加密存储。
 */
class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences

    init {
        val legacy = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
        val encrypted = runCatching { buildEncrypted(context) }.getOrNull()
        if (encrypted != null) {
            prefs = encrypted
            migrateFrom(legacy)
        } else {
            Log.w(TAG, "EncryptedSharedPreferences 不可用，回退普通存储")
            prefs = legacy
        }
    }

    var apiKey: String
        get() = prefs.getString(KEY_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_API_KEY, value).apply()

    /** 大模型服务商（取值见 ai.AiProvider.prefValue，默认智谱） */
    var provider: String
        get() = prefs.getString(KEY_PROVIDER, DEFAULT_PROVIDER) ?: DEFAULT_PROVIDER
        set(value) = prefs.edit().putString(KEY_PROVIDER, value).apply()

    var reminderEnabled: Boolean
        get() = prefs.getBoolean(KEY_REMINDER_ENABLED, DEFAULT_REMINDER_ENABLED)
        set(value) = prefs.edit().putBoolean(KEY_REMINDER_ENABLED, value).apply()

    var reminderHour: Int
        get() = prefs.getInt(KEY_REMINDER_HOUR, DEFAULT_REMINDER_HOUR)
        set(value) = prefs.edit().putInt(KEY_REMINDER_HOUR, value).apply()

    var reminderMinute: Int
        get() = prefs.getInt(KEY_REMINDER_MINUTE, DEFAULT_REMINDER_MINUTE)
        set(value) = prefs.edit().putInt(KEY_REMINDER_MINUTE, value).apply()

    private fun buildEncrypted(context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            context,
            SECURE_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private fun migrateFrom(legacy: SharedPreferences) {
        if (prefs.getBoolean(KEY_MIGRATED, false)) return
        val editor = prefs.edit()
        LEGACY_KEYS.forEach { key ->
            if (legacy.contains(key)) {
                when (key) {
                    KEY_API_KEY, KEY_PROVIDER -> editor.putString(key, legacy.getString(key, ""))
                    KEY_REMINDER_ENABLED -> editor.putBoolean(key, legacy.getBoolean(key, false))
                    else -> editor.putInt(key, legacy.getInt(key, 0))
                }
            }
        }
        editor.putBoolean(KEY_MIGRATED, true).apply()
        legacy.edit().clear().apply()
    }

    companion object {
        private const val TAG = "SettingsRepository"
        private const val LEGACY_PREFS_NAME = "settings"
        private const val SECURE_PREFS_NAME = "settings_secure"
        private const val KEY_MIGRATED = "migrated"
        private const val KEY_API_KEY = "api_key"
        private const val KEY_PROVIDER = "provider"
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_REMINDER_MINUTE = "reminder_minute"
        private val LEGACY_KEYS = listOf(
            KEY_API_KEY, KEY_PROVIDER, KEY_REMINDER_ENABLED, KEY_REMINDER_HOUR, KEY_REMINDER_MINUTE
        )
        private const val DEFAULT_PROVIDER = "zhipu"
        private const val DEFAULT_REMINDER_ENABLED = true
        private const val DEFAULT_REMINDER_HOUR = 20
        private const val DEFAULT_REMINDER_MINUTE = 0
    }
}
