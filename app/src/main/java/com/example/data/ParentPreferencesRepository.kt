package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSkin
import com.example.model.AvatarAccessory
import com.example.model.AvatarCharacter
import com.example.model.AvatarFrameStyle
import com.example.model.KidCustomizationConfig
import com.example.model.ParentSettings
import com.example.model.WidgetAnimationStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.parentDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kidshield_parent_prefs"
)

class ParentPreferencesRepository(private val context: Context) {

    private object Keys {
        val CHILD_NAME = stringPreferencesKey("child_name")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PIN_LOCK_ENABLED = booleanPreferencesKey("pin_lock_enabled")
        val DAILY_SCREEN_LIMIT_MINUTES = intPreferencesKey("daily_screen_limit_minutes")
        val BEDTIME_ENABLED = booleanPreferencesKey("bedtime_enabled")
        val BEDTIME_START_HOUR = intPreferencesKey("bedtime_start_hour")
        val BEDTIME_START_MINUTE = intPreferencesKey("bedtime_start_minute")
        val BEDTIME_END_HOUR = intPreferencesKey("bedtime_end_hour")
        val BEDTIME_END_MINUTE = intPreferencesKey("bedtime_end_minute")
        val BEDTIME_DAYS_MASK = intPreferencesKey("bedtime_days_mask")
        val DEVICE_PAUSED = booleanPreferencesKey("device_paused")
        val LIVE_MONITORING_ENABLED = booleanPreferencesKey("live_monitoring_enabled")
        val COMPLIANCE_ACCEPTED = booleanPreferencesKey("compliance_accepted")
        val SKIN_NAME = stringPreferencesKey("kid_skin_name")
        val WIDGET_ANIMATION = stringPreferencesKey("kid_widget_animation")
        val USE_UPLOADED_AVATAR = booleanPreferencesKey("kid_use_uploaded_avatar")
        val AVATAR_CHARACTER = stringPreferencesKey("kid_avatar_character")
        val AVATAR_ACCESSORY = stringPreferencesKey("kid_avatar_accessory")
        val AVATAR_FRAME = stringPreferencesKey("kid_avatar_frame")
        val AVATAR_BG_HEX = longPreferencesKey("kid_avatar_bg_hex")
        val UPLOADED_LOGO_PATH = stringPreferencesKey("kid_uploaded_logo_path")
        val UPLOADED_AVATAR_PATH = stringPreferencesKey("kid_uploaded_avatar_path")
        val UPLOADED_BANNER_PATH = stringPreferencesKey("kid_uploaded_banner_path")
        val ACTIVE_EMOTICON = stringPreferencesKey("kid_active_emoticon")
    }

    val settingsFlow: Flow<ParentSettings> = context.parentDataStore.data.map { prefs ->
        val pinHash = prefs[Keys.PIN_HASH]
        val hasPin = !pinHash.isNullOrBlank()
        val skin = prefs[Keys.SKIN_NAME]
            ?.let { raw -> runCatching { AppSkin.valueOf(raw) }.getOrNull() }
            ?: AppSkin.CLASSIC_SHIELD
        val animationStyle = prefs[Keys.WIDGET_ANIMATION]
            ?.let { raw -> runCatching { WidgetAnimationStyle.valueOf(raw) }.getOrNull() }
            ?: WidgetAnimationStyle.BOUNCY_SPRING
        val avatarCharacter = prefs[Keys.AVATAR_CHARACTER]
            ?.let { raw -> runCatching { AvatarCharacter.valueOf(raw) }.getOrNull() }
            ?: AvatarCharacter.ASTRONAUT
        val avatarAccessory = prefs[Keys.AVATAR_ACCESSORY]
            ?.let { raw -> runCatching { AvatarAccessory.valueOf(raw) }.getOrNull() }
            ?: AvatarAccessory.STAR_HALO
        val avatarFrame = prefs[Keys.AVATAR_FRAME]
            ?.let { raw -> runCatching { AvatarFrameStyle.valueOf(raw) }.getOrNull() }
            ?: AvatarFrameStyle.RAINBOW_PRISM

        ParentSettings(
            childName = prefs[Keys.CHILD_NAME] ?: "Alex",
            isPinConfigured = hasPin,
            isPinLockEnabled = hasPin && (prefs[Keys.PIN_LOCK_ENABLED] ?: true),
            dailyScreenLimitMinutes = prefs[Keys.DAILY_SCREEN_LIMIT_MINUTES] ?: 120,
            bedtimeEnabled = prefs[Keys.BEDTIME_ENABLED] ?: true,
            bedtimeStartHour = prefs[Keys.BEDTIME_START_HOUR] ?: 21,
            bedtimeStartMinute = prefs[Keys.BEDTIME_START_MINUTE] ?: 0,
            bedtimeEndHour = prefs[Keys.BEDTIME_END_HOUR] ?: 7,
            bedtimeEndMinute = prefs[Keys.BEDTIME_END_MINUTE] ?: 0,
            bedtimeDaysMask = prefs[Keys.BEDTIME_DAYS_MASK] ?: 0b1111111,
            isDevicePaused = prefs[Keys.DEVICE_PAUSED] ?: false,
            isLiveMonitoringEnabled = prefs[Keys.LIVE_MONITORING_ENABLED] ?: false,
            hasAcceptedCompliance = prefs[Keys.COMPLIANCE_ACCEPTED] ?: false,
            customization = KidCustomizationConfig(
                skin = skin,
                animationStyle = animationStyle,
                useUploadedAvatar = prefs[Keys.USE_UPLOADED_AVATAR] ?: false,
                avatarCharacter = avatarCharacter,
                avatarAccessory = avatarAccessory,
                avatarFrameStyle = avatarFrame,
                avatarBgHex = prefs[Keys.AVATAR_BG_HEX] ?: 0xFF4F46E5,
                uploadedLogoPath = prefs[Keys.UPLOADED_LOGO_PATH],
                uploadedAvatarPath = prefs[Keys.UPLOADED_AVATAR_PATH],
                uploadedBannerPath = prefs[Keys.UPLOADED_BANNER_PATH],
                activeEmoticon = prefs[Keys.ACTIVE_EMOTICON] ?: "🚀"
            )
        )
    }

    suspend fun setComplianceAccepted(accepted: Boolean) {
        context.parentDataStore.edit { it[Keys.COMPLIANCE_ACCEPTED] = accepted }
    }

    suspend fun setupPin(pin: String) {
        require(pin.length == 4 && pin.all { it.isDigit() }) {
            "PIN must be exactly 4 digits"
        }
        val salt = generateSalt()
        val hash = hashPin(pin, salt)
        context.parentDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = salt
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.PIN_LOCK_ENABLED] = true
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.parentDataStore.data.first()
        val savedHash = prefs[Keys.PIN_HASH] ?: return false
        val savedSalt = prefs[Keys.PIN_SALT] ?: return false
        val candidateHash = hashPin(pin, savedSalt)
        return MessageDigest.isEqual(
            savedHash.toByteArray(Charsets.UTF_8),
            candidateHash.toByteArray(Charsets.UTF_8)
        )
    }

    suspend fun changePin(currentPin: String, newPin: String): Boolean {
        if (!verifyPin(currentPin)) return false
        setupPin(newPin)
        return true
    }

    suspend fun setPinLockEnabled(enabled: Boolean) {
        context.parentDataStore.edit { prefs ->
            if (!prefs[Keys.PIN_HASH].isNullOrBlank()) {
                prefs[Keys.PIN_LOCK_ENABLED] = enabled
            }
        }
    }

    suspend fun clearPin() {
        context.parentDataStore.edit { prefs ->
            prefs.remove(Keys.PIN_HASH)
            prefs.remove(Keys.PIN_SALT)
            prefs[Keys.PIN_LOCK_ENABLED] = false
        }
    }

    suspend fun updateChildName(name: String) {
        val trimmed = name.trim().take(24)
        if (trimmed.isNotEmpty()) {
            context.parentDataStore.edit { it[Keys.CHILD_NAME] = trimmed }
        }
    }

    suspend fun updateDailyScreenLimit(minutes: Int) {
        context.parentDataStore.edit {
            it[Keys.DAILY_SCREEN_LIMIT_MINUTES] = minutes.coerceIn(15, 720)
        }
    }

    suspend fun updateBedtimeSchedule(
        enabled: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        daysMask: Int
    ) {
        context.parentDataStore.edit { prefs ->
            prefs[Keys.BEDTIME_ENABLED] = enabled
            prefs[Keys.BEDTIME_START_HOUR] = startHour.coerceIn(0, 23)
            prefs[Keys.BEDTIME_START_MINUTE] = startMinute.coerceIn(0, 59)
            prefs[Keys.BEDTIME_END_HOUR] = endHour.coerceIn(0, 23)
            prefs[Keys.BEDTIME_END_MINUTE] = endMinute.coerceIn(0, 59)
            prefs[Keys.BEDTIME_DAYS_MASK] = daysMask
        }
    }

    suspend fun setDevicePaused(paused: Boolean) {
        context.parentDataStore.edit { it[Keys.DEVICE_PAUSED] = paused }
    }

    suspend fun setLiveMonitoringEnabled(enabled: Boolean) {
        context.parentDataStore.edit { it[Keys.LIVE_MONITORING_ENABLED] = enabled }
    }

    suspend fun setAppSkin(skin: AppSkin) {
        context.parentDataStore.edit { it[Keys.SKIN_NAME] = skin.name }
    }

    suspend fun setWidgetAnimationStyle(style: WidgetAnimationStyle) {
        context.parentDataStore.edit { it[Keys.WIDGET_ANIMATION] = style.name }
    }

    suspend fun updateAvatarCreator(
        character: AvatarCharacter,
        accessory: AvatarAccessory,
        frameStyle: AvatarFrameStyle,
        bgHex: Long
    ) {
        context.parentDataStore.edit { prefs ->
            prefs[Keys.AVATAR_CHARACTER] = character.name
            prefs[Keys.AVATAR_ACCESSORY] = accessory.name
            prefs[Keys.AVATAR_FRAME] = frameStyle.name
            prefs[Keys.AVATAR_BG_HEX] = bgHex
            prefs[Keys.USE_UPLOADED_AVATAR] = false
        }
    }

    suspend fun setUseUploadedAvatar(useUploaded: Boolean) {
        context.parentDataStore.edit { it[Keys.USE_UPLOADED_AVATAR] = useUploaded }
    }

    suspend fun setUploadedLogoPath(path: String?) {
        context.parentDataStore.edit { prefs ->
            if (path == null) prefs.remove(Keys.UPLOADED_LOGO_PATH)
            else prefs[Keys.UPLOADED_LOGO_PATH] = path
        }
    }

    suspend fun setUploadedAvatarPath(path: String?) {
        context.parentDataStore.edit { prefs ->
            if (path == null) {
                prefs.remove(Keys.UPLOADED_AVATAR_PATH)
                prefs[Keys.USE_UPLOADED_AVATAR] = false
            } else {
                prefs[Keys.UPLOADED_AVATAR_PATH] = path
                prefs[Keys.USE_UPLOADED_AVATAR] = true
            }
        }
    }

    suspend fun setUploadedBannerPath(path: String?) {
        context.parentDataStore.edit { prefs ->
            if (path == null) prefs.remove(Keys.UPLOADED_BANNER_PATH)
            else prefs[Keys.UPLOADED_BANNER_PATH] = path
        }
    }

    suspend fun setActiveEmoticon(emoticon: String) {
        context.parentDataStore.edit { it[Keys.ACTIVE_EMOTICON] = emoticon }
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$pin".toByteArray(Charsets.UTF_8)
        val hashed = digest.digest(input)
        return Base64.encodeToString(hashed, Base64.NO_WRAP)
    }
}
