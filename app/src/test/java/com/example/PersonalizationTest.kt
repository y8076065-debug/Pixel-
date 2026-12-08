package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.model.AnimationConfig
import com.example.domain.model.AnimationSpeed
import com.example.domain.model.CardStyleOption
import com.example.domain.model.ClockConfig
import com.example.domain.model.ClockStyle
import com.example.domain.model.ColorCustomization
import com.example.domain.model.CustomSavedTheme
import com.example.domain.model.DesignMode
import com.example.domain.model.FontPersonality
import com.example.domain.model.FontWeightBias
import com.example.domain.model.PastelPaletteTheme
import com.example.domain.model.ThemeMode
import com.example.domain.model.TypographyConfig
import com.example.domain.model.UserPreferences
import com.example.ui.components.HomeClockWidget
import com.example.ui.components.LittleDaysBackdrop
import com.example.ui.components.PastelCard
import com.example.ui.components.VectorHeartIcon
import com.example.ui.theme.LittleDaysTheme
import com.example.ui.theme.buildLittleDaysTypography
import com.example.ui.theme.resolveDesignTokens
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class PersonalizationTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `all 8 design modes resolve tokens and render backdrop cleanly`() {
    composeTestRule.setContent {
      Column {
        DesignMode.entries.forEach { mode ->
          val prefs = UserPreferences(designMode = mode)
          LittleDaysTheme(preferences = prefs) {
            LittleDaysBackdrop {
              PastelCard {
                Text(mode.title)
              }
            }
          }
        }
      }
    }
    composeTestRule.waitForIdle()
    DesignMode.entries.forEach { mode ->
      composeTestRule.onNodeWithText(mode.title).assertExists()
    }
  }

  @Test
  fun `liquid glass and midnight design token resolution checks`() {
    val liquidTokens =
      resolveDesignTokens(
        prefs = UserPreferences(designMode = DesignMode.LIQUID_GLASS),
        systemIsDark = false,
        systemAnimatorScale = 1f,
      )
    assertEquals(CardStyleOption.GLASS_PANEL, liquidTokens.effectiveCardStyle)
    assertTrue(liquidTokens.isFloatingNavBar)
    assertTrue(liquidTokens.cardFill.alpha < 0.85f)

    val midnightTokens =
      resolveDesignTokens(
        prefs = UserPreferences(designMode = DesignMode.MIDNIGHT, themeMode = ThemeMode.LIGHT),
        systemIsDark = false,
      )
    assertTrue(midnightTokens.isDark)

    val reducedTokens =
      resolveDesignTokens(
        prefs =
          UserPreferences(
            animationConfig = AnimationConfig(speed = AnimationSpeed.GENTLE, respectSystemReducedMotion = true)
          ),
        systemIsDark = false,
        systemAnimatorScale = 0f,
      )
    assertEquals(0f, reducedTokens.effectiveAnimationScale, 0.001f)
    assertFalse(reducedTokens.enableCardEntrance)
  }

  @Test
  fun `typography builder scales all font personalities`() {
    FontPersonality.entries.forEach { personality ->
      val typography =
        buildLittleDaysTypography(
          TypographyConfig(
            fontPersonality = personality,
            headingScale = 1.15f,
            bodyScale = 1.1f,
            smallScale = 0.9f,
            weightBias = FontWeightBias.MEDIUM,
            letterSpacingEm = 0.02f,
            lineHeightMultiplier = 1.15f,
          )
        )
      assertTrue(typography.displayMedium.fontSize.value > 32f)
      assertTrue(typography.bodyMedium.fontSize.value > 14f)
    }
  }

  @Test
  fun `all 7 clock styles render cleanly`() {
    val date = LocalDate.of(2026, 12, 7)
    composeTestRule.setContent {
      LittleDaysTheme(preferences = UserPreferences(designMode = DesignMode.LIQUID_GLASS)) {
        Column(modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())) {
          ClockStyle.entries.forEach { style ->
            HomeClockWidget(
              clockConfig = ClockConfig(clockStyle = style, showSeconds = true, showDate = true),
              use24HourFormat = style.ordinal % 2 == 0,
              today = date,
            )
          }
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onAllNodesWithTag("home_clock_widget").assertCountEquals(ClockStyle.entries.size)
  }

  @Test
  fun `vector heart icon exposes accessible semantics`() {
    composeTestRule.setContent {
      LittleDaysTheme {
        Column {
          Text("Made by Om")
          VectorHeartIcon(color = androidx.compose.ui.graphics.Color.Red)
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Made by Om").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("Handcrafted heart").assertIsDisplayed()
  }

  @Test
  fun `preferences repository persists draft preview and custom themes`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = UserPreferencesRepository(context)
    repo.resetAll()

    // Draft preview overrides emitted preferences without overwriting persisted until applied
    val draft =
      UserPreferences(
        designMode = DesignMode.LIQUID_GLASS,
        paletteTheme = PastelPaletteTheme.POWDER_SKY,
        colorCustomization = ColorCustomization(customAccentHex = 0xFF7DA8F5L),
      )
    repo.setDraftPreview(draft)
    assertEquals(DesignMode.LIQUID_GLASS, repo.preferences.first().designMode)
    assertEquals(DesignMode.COZY_PASTEL, repo.persistedPreferences.first().designMode)

    repo.applyDraftPreview()
    assertEquals(DesignMode.LIQUID_GLASS, repo.persistedPreferences.first().designMode)
    assertEquals(0xFF7DA8F5L, repo.persistedPreferences.first().colorCustomization.customAccentHex)

    // Save custom Theme Studio item
    val starterCount = repo.savedThemes.first().size
    assertTrue(starterCount >= 5)
    val custom =
      CustomSavedTheme(
        id = "custom_1",
        name = "Aurora Dusk",
        designMode = DesignMode.AURORA,
        themeMode = ThemeMode.DARK,
        paletteTheme = PastelPaletteTheme.MIDNIGHT_ELECTRIC,
        colorCustomization = ColorCustomization(),
        typographyConfig = TypographyConfig(fontPersonality = FontPersonality.ELEGANT_SERIF),
      )
    repo.saveCustomThemes(listOf(custom) + repo.savedThemes.first())
    assertEquals("Aurora Dusk", repo.savedThemes.first().first().name)
  }
}
