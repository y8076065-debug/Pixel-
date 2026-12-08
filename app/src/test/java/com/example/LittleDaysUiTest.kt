package com.example

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.domain.model.PastelPaletteTheme
import com.example.domain.model.ThemeMode
import com.example.ui.components.ActiveSessionMiniBar
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.theme.LittleDaysTheme
import com.example.timer.ActiveTimerUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class LittleDaysUiTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `onboarding renders cleanly in dark mode`() {
    composeTestRule.setContent {
      LittleDaysTheme(
        themeMode = ThemeMode.DARK,
        paletteTheme = PastelPaletteTheme.COZY_PASTEL,
      ) {
        OnboardingScreen(onFinishOnboarding = {})
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Your day, your pace").assertExists()
    composeTestRule.onNodeWithTag("onboarding_continue_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("onboarding_skip_button").assertIsDisplayed()
  }

  @Test
  fun `active session mini bar displays across pastel palettes`() {
    composeTestRule.setContent {
      LittleDaysTheme(
        themeMode = ThemeMode.LIGHT,
        paletteTheme = PastelPaletteTheme.PEACH_BLOSSOM,
      ) {
        ActiveSessionMiniBar(
          state =
            ActiveTimerUiState(
              sessionId = 1L,
              activityName = "Morning Sketch",
              categoryName = "Personal",
              remainingSeconds = 900L,
              targetDurationSeconds = 1200L,
            ),
          onOpenTimer = {},
          onTogglePauseResume = {},
          onFinish = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("active_session_mini_bar").assertIsDisplayed()
    composeTestRule.onNodeWithText("Morning Sketch").assertIsDisplayed()
    composeTestRule.onNodeWithText("15:00").assertIsDisplayed()
  }

  @Test
  fun `all four pastel themes render cleanly`() {
    composeTestRule.setContent {
      PastelPaletteTheme.entries.forEach { palette ->
        LittleDaysTheme(themeMode = ThemeMode.LIGHT, paletteTheme = palette) {
          Text(palette.title)
        }
      }
    }
    composeTestRule.waitForIdle()
    PastelPaletteTheme.entries.forEach { palette ->
      composeTestRule.onNodeWithText(palette.title).assertIsDisplayed()
    }
  }
}
