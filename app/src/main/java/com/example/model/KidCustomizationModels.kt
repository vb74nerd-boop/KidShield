package com.example.model

enum class AppSkin(
    val displayName: String,
    val tagline: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val tertiaryHex: Long,
    val lightBgHex: Long,
    val darkBgHex: Long
) {
    CLASSIC_SHIELD(
        displayName = "KidShield Classic",
        tagline = "Cobalt navy & guardian teal",
        primaryHex = 0xFF163B8A,
        secondaryHex = 0xFF0D8A7B,
        tertiaryHex = 0xFFD97706,
        lightBgHex = 0xFFF5F7FB,
        darkBgHex = 0xFF0B1320
    ),
    COSMIC_GALAXY(
        displayName = "Cosmic Galaxy",
        tagline = "Nebula indigo & starlight cyan",
        primaryHex = 0xFF4F46E5,
        secondaryHex = 0xFF06B6D4,
        tertiaryHex = 0xFFF59E0B,
        lightBgHex = 0xFFF3F4FF,
        darkBgHex = 0xFF0B0A1F
    ),
    CANDY_POP(
        displayName = "Candy Pop",
        tagline = "Berry magenta & mint splash",
        primaryHex = 0xFFDB2777,
        secondaryHex = 0xFF10B981,
        tertiaryHex = 0xFFF59E0B,
        lightBgHex = 0xFFFFF5FA,
        darkBgHex = 0xFF1C0C18
    ),
    DINO_JUNGLE(
        displayName = "Dino Jungle",
        tagline = "Emerald canopy & sunny lime",
        primaryHex = 0xFF059669,
        secondaryHex = 0xFF65A30D,
        tertiaryHex = 0xFFEA580C,
        lightBgHex = 0xFFF2FBF6,
        darkBgHex = 0xFF071A12
    ),
    SUNSET_ARCADE(
        displayName = "Sunset Arcade",
        tagline = "Coral arcade & electric violet",
        primaryHex = 0xFFEA580C,
        secondaryHex = 0xFF7C3AED,
        tertiaryHex = 0xFF0EA5E9,
        lightBgHex = 0xFFFFF7F2,
        darkBgHex = 0xFF1B100B
    )
}

enum class WidgetAnimationStyle(
    val displayName: String,
    val description: String
) {
    BOUNCY_SPRING("Bouncy Spring", "Playful spring pop & energetic lift"),
    FLOATING_CLOUD("Floating Cloud", "Gentle gliding wave across cards"),
    JELLY_WOBBLE("Jelly Wobble", "Squishy tilt & elastic card motion"),
    SPARKLE_PULSE("Sparkle Pulse", "Twinkling star aura & shimmer glow"),
    CALM_MINIMAL("Calm Mode", "Steady layout with minimal motion")
}

enum class AvatarCharacter(
    val displayName: String,
    val emoji: String,
    val accentHex: Long
) {
    ASTRONAUT("Astronaut", "🧑‍🚀", 0xFF4F46E5),
    FOX("Super Fox", "🦊", 0xFFEA580C),
    ROBOT("Robo Buddy", "🤖", 0xFF0EA5E9),
    DINO("Dino Pal", "🦖", 0xFF059669),
    UNICORN("Star Unicorn", "🦄", 0xFFDB2777),
    CAT("Cyber Cat", "🐱", 0xFF7C3AED),
    NINJA("Shadow Ninja", "🥷", 0xFF1E293B),
    OWL("Wise Owl", "🦉", 0xFFD97706)
}

enum class AvatarAccessory(
    val displayName: String,
    val badgeEmoji: String
) {
    NONE("None", ""),
    CROWN("Royal Crown", "👑"),
    HEADPHONES("DJ Phones", "🎧"),
    SUNGLASSES("Cool Shades", "🕶️"),
    STAR_HALO("Star Aura", "✨"),
    CAP("Arcade Cap", "🧢")
}

enum class AvatarFrameStyle(val displayName: String) {
    GLOW_RING("Glow Ring"),
    RAINBOW_PRISM("Rainbow Prism"),
    GALAXY_DOTS("Starlight Orbit"),
    SHIELD_CREST("Guardian Crest")
}

enum class CustomMediaSlot(val fileName: String) {
    LOGO("custom_logo.jpg"),
    AVATAR("custom_avatar.jpg"),
    BANNER("custom_banner.jpg")
}

object KidEmoticonLibrary {
    val defaultMoods: List<String> = listOf(
        "😊", "🤩", "🎮", "🚀", "🎨", "🎵", "🦖", "🦄", "📚", "🏆", "🌈", "🍕"
    )
}

data class KidCustomizationConfig(
    val skin: AppSkin = AppSkin.CLASSIC_SHIELD,
    val animationStyle: WidgetAnimationStyle = WidgetAnimationStyle.BOUNCY_SPRING,
    val useUploadedAvatar: Boolean = false,
    val avatarCharacter: AvatarCharacter = AvatarCharacter.ASTRONAUT,
    val avatarAccessory: AvatarAccessory = AvatarAccessory.STAR_HALO,
    val avatarFrameStyle: AvatarFrameStyle = AvatarFrameStyle.RAINBOW_PRISM,
    val avatarBgHex: Long = 0xFF4F46E5,
    val uploadedLogoPath: String? = null,
    val uploadedAvatarPath: String? = null,
    val uploadedBannerPath: String? = null,
    val activeEmoticon: String = "🚀"
)
