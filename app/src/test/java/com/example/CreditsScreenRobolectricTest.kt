package com.example

import android.content.Intent
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.prefs.GameSettings
import com.example.ui.screens.CreditsAcknowledgementsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.openExternalHttpsUrl
import com.example.ui.theme.PokeRealmTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h915dp-xxhdpi", application = PokeRealmApp::class)
class CreditsScreenRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun settingsNavigatesToCreditsAndBackWithoutMutatingSettings() {
    val initialSettings =
      GameSettings(
        bgmEnabled = true,
        sfxEnabled = false,
        audioVolume = 0.65f,
        hapticsEnabled = true,
        notificationsEnabled = false,
        immersiveMode = false,
        darkTheme = true,
      )
    var currentSettings = initialSettings
    var settingsBackCalled = false

    composeTestRule.setContent {
      var settingsState by remember { mutableStateOf(initialSettings) }
      PokeRealmTheme(darkTheme = settingsState.darkTheme) {
        SettingsScreen(
          settings = settingsState,
          trainerName = "Red",
          trainerBadges = 3,
          isOnline = true,
          isCloudAccount = true,
          snackbarHostState = remember { SnackbarHostState() },
          onBack = { settingsBackCalled = true },
          onSetBgm = {
            settingsState = settingsState.copy(bgmEnabled = it)
            currentSettings = settingsState
          },
          onSetSfx = {
            settingsState = settingsState.copy(sfxEnabled = it)
            currentSettings = settingsState
          },
          onSetVolume = {
            settingsState = settingsState.copy(audioVolume = it)
            currentSettings = settingsState
          },
          onSetHaptics = {
            settingsState = settingsState.copy(hapticsEnabled = it)
            currentSettings = settingsState
          },
          onSetNotifications = {
            settingsState = settingsState.copy(notificationsEnabled = it)
            currentSettings = settingsState
          },
          onSetImmersive = {
            settingsState = settingsState.copy(immersiveMode = it)
            currentSettings = settingsState
          },
          onSetDarkTheme = {
            settingsState = settingsState.copy(darkTheme = it)
            currentSettings = settingsState
          },
          onSaveGame = {},
        )
      }
    }

    // Open Credits & Acknowledgements from Settings
    composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()
    composeTestRule
      .onNode(hasScrollAction())
      .performScrollToNode(hasTestTag("settings_credits_button"))
    composeTestRule
      .onNodeWithTag("settings_credits_button")
      .performClick()

    composeTestRule.onNodeWithTag("credits_screen").assertIsDisplayed()
    composeTestRule.onNodeWithText("Free API Server").assertIsDisplayed()
    composeTestRule.onNodeWithText("PokéAPI").assertIsDisplayed()

    // Navigate back to Settings (must not exit Settings itself)
    composeTestRule.onNodeWithTag("credits_back_button").performClick()
    composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()
    assertFalse("Back from Credits should return to Settings, not exit Settings", settingsBackCalled)
    assertEquals("Settings state must remain untouched", initialSettings, currentSettings)
  }

  @Test
  fun creditsExternalLinksInvokeCorrectHttpsUrlsAndScrollToFooter() {
    val openedUrls = mutableListOf<String>()

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        CreditsAcknowledgementsScreen(
          onBack = {},
          onOpenExternalUrl = { url ->
            openedUrls += url
            true
          },
        )
      }
    }

    composeTestRule.onNodeWithTag("credits_free_api_link").performClick()
    composeTestRule.onNodeWithTag("credits_pokeapi_link").performClick()

    assertEquals(
      listOf("https://free-api-server.vercel.app/", "https://pokeapi.co/"),
      openedUrls,
    )

    // Scroll to bottom disclaimer & footer
    composeTestRule
      .onNodeWithTag("credits_list")
      .performScrollToNode(hasTestTag("credits_footer"))
    composeTestRule.onNodeWithTag("credits_footer").assertIsDisplayed()
  }

  @Test
  fun creditsRendersInLightThemeWithAllPrimarySections() {
    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = false) {
        CreditsAcknowledgementsScreen(onBack = {})
      }
    }

    composeTestRule.onNodeWithTag("credits_screen").assertIsDisplayed()
    composeTestRule.onNodeWithText("Free API Server").assertIsDisplayed()
    composeTestRule.onNodeWithText("https://free-api-server.vercel.app/").assertIsDisplayed()
    composeTestRule.onNodeWithText("PokéAPI").assertIsDisplayed()
    composeTestRule.onNodeWithText("https://pokeapi.co/").assertIsDisplayed()
  }

  @Test
  fun openExternalHttpsUrlFiresBrowserIntentAndRejectsInsecureHttp() {
    val appContext = ApplicationProvider.getApplicationContext<PokeRealmApp>()

    assertFalse(openExternalHttpsUrl(appContext, "http://pokeapi.co/"))
    assertFalse(openExternalHttpsUrl(appContext, "javascript:alert(1)"))

    val launched = openExternalHttpsUrl(appContext, "https://pokeapi.co/")
    assertTrue(launched)
    val startedIntent = Shadows.shadowOf(appContext).nextStartedActivity
    assertNotNull(startedIntent)
    assertEquals(Intent.ACTION_VIEW, startedIntent.action)
    assertEquals("https://pokeapi.co/", startedIntent.dataString)
    assertTrue(startedIntent.hasCategory(Intent.CATEGORY_BROWSABLE))
  }
}
