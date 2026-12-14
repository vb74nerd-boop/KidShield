package com.example

import com.example.data.ai.GeneratedTrack
import com.example.data.local.AuthorizedConsoleEntity
import com.example.model.AppLimitStatus
import com.example.model.AppSkin
import com.example.model.AppUsageInfo
import com.example.model.ConsolePlatform
import com.example.model.KidCustomizationConfig
import com.example.model.WidgetAnimationStyle
import com.example.ui.KidShieldViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun appUsageStatusComputesCorrectThresholds() {
    val base = AppUsageInfo(
      packageName = "com.test.app",
      appName = "Test App",
      categoryLabel = "Games",
      usageMillisToday = 20 * 60_000L,
      lastUsedTimestamp = 0L,
      iconBitmap = null,
      dailyLimitMinutes = 60,
      isBlocked = false
    )
    assertEquals(AppLimitStatus.WITHIN_LIMIT, base.status)

    val nearLimit = base.copy(usageMillisToday = 50 * 60_000L)
    assertEquals(AppLimitStatus.NEAR_LIMIT, nearLimit.status)

    val reached = base.copy(usageMillisToday = 65 * 60_000L)
    assertEquals(AppLimitStatus.LIMIT_REACHED, reached.status)

    val blocked = base.copy(isBlocked = true)
    assertEquals(AppLimitStatus.BLOCKED, blocked.status)
  }

  @Test
  fun generatedTrackComputesDurationFromBeatsAndBpm() {
    val track = GeneratedTrack(
      title = "Starlight Lullaby",
      mood = "Calm",
      styleTag = "Chimes",
      bpm = 120,
      musicalKey = "C Major",
      waveformStyle = "CHIME_BELL",
      notesMidi = listOf(60, 64, 67, 72),
      durationsBeats = listOf(4.0, 4.0, 4.0, 4.0),
      bassMidi = listOf(48, 45),
      promptSummary = "Calm lullaby"
    )
    assertEquals(8, track.durationSeconds)
  }

  @Test
  fun consolePlatformAndEntityDefaultsAreValid() {
    val console = AuthorizedConsoleEntity(
      platform = ConsolePlatform.PLAYSTATION.name,
      consoleName = "Living Room PS5",
      companionUrl = ConsolePlatform.PLAYSTATION.defaultCompanionUrl,
      dailyLimitMinutes = 60
    )
    assertTrue(console.isAuthorized)
    assertEquals("PlayStation", ConsolePlatform.PLAYSTATION.displayName)
    assertTrue(ConsolePlatform.NINTENDO_SWITCH.defaultCompanionUrl.startsWith("https://"))
  }

  @Test
  fun spotifyLinksNormalizeAndConvertToEmbedUrls() {
    assertEquals(
      "https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT",
      KidShieldViewModel.normalizeSpotifyLink("spotify:track:4cOdK2wGLETKBW3PvgPWqT")
    )
    assertEquals(
      "https://open.spotify.com/embed/playlist/37i9dQZF1DXcBWIGoYBM5M",
      KidShieldViewModel.toSpotifyEmbedUrl("open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M")
    )
  }

  @Test
  fun kidCustomizationConfigHasSensibleDefaults() {
    val defaults = KidCustomizationConfig()
    assertEquals(AppSkin.CLASSIC_SHIELD, defaults.skin)
    assertEquals(WidgetAnimationStyle.BOUNCY_SPRING, defaults.animationStyle)
    assertTrue(defaults.activeEmoticon.isNotBlank())
  }
}
