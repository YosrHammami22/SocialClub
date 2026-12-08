package com.yosrhammami.socialclub.ui.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.yosrhammami.socialclub.R
import com.yosrhammami.socialclub.ui.components.AppNavigationBarItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * T6 · Presentation (UI) · Covers AC1 (double tap)
 *
 * Tests the stateless SettingsContent composable, not the full screen:
 * we pass a state in and check what is drawn. No ViewModel, no Hilt.
 */
class SettingsContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loggingOut_disablesLogoutButton_andShowsLoader() {
        composeRule.setContent {
            SettingsContent(uiState = SettingsUiState.LoggingOut, onLogoutClick = {})
        }

        composeRule.onNodeWithTag(SettingsTestTags.LOGOUT_BUTTON).assertIsNotEnabled()
        composeRule.onNodeWithTag(SettingsTestTags.LOGOUT_LOADER).assertIsDisplayed()
    }

    @Test
    fun idle_enablesLogoutButton_andHidesLoader() {
        composeRule.setContent {
            SettingsContent(uiState = SettingsUiState.Idle, onLogoutClick = {})
        }

        composeRule.onNodeWithTag(SettingsTestTags.LOGOUT_BUTTON).assertIsEnabled()
        composeRule.onNodeWithTag(SettingsTestTags.LOGOUT_LOADER).assertDoesNotExist()
    }

    // T12 · AC8 (revised) — Settings has no Back button of its own, in any state. It is looked
    // for by its spoken label, the same way TalkBack would find it.
    private val backLabel =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.navigate_back)

    @Test
    fun idle_showsNoBackButton() {
        composeRule.setContent {
            SettingsContent(uiState = SettingsUiState.Idle, onLogoutClick = {})
        }

        composeRule.onNodeWithContentDescription(backLabel).assertDoesNotExist()
    }

    @Test
    fun loggingOut_showsNoBackButton() {
        composeRule.setContent {
            SettingsContent(uiState = SettingsUiState.LoggingOut, onLogoutClick = {})
        }

        composeRule.onNodeWithContentDescription(backLabel).assertDoesNotExist()
    }

    // T14 · AC8 — bottom bar. Tabs are found by their visible label, which is also what
    // TalkBack reads (the icons are decorative).
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val homeLabel = context.getString(R.string.nav_home)
    private val profileLabel = context.getString(R.string.nav_profile)

    @Test
    fun idle_showsBottomBar_withProfileSelected() {
        composeRule.setContent {
            SettingsContent(uiState = SettingsUiState.Idle, onLogoutClick = {})
        }

        composeRule.onNodeWithText(profileLabel).assertIsSelected()
        composeRule.onNodeWithText(homeLabel).assertIsNotSelected()
    }

    @Test
    fun idle_tappingHome_reportsHomeItem() {
        val clicked = mutableListOf<AppNavigationBarItem>()
        composeRule.setContent {
            SettingsContent(
                uiState = SettingsUiState.Idle,
                onLogoutClick = {},
                onNavigationItemClick = { clicked += it }
            )
        }

        composeRule.onNodeWithText(homeLabel).performClick()

        assertEquals(listOf(AppNavigationBarItem.Home), clicked)
    }

    @Test
    fun loggingOut_hidesBottomBar() {
        composeRule.setContent {
            SettingsContent(uiState = SettingsUiState.LoggingOut, onLogoutClick = {})
        }

        composeRule.onNodeWithText(homeLabel).assertDoesNotExist()
        composeRule.onNodeWithText(profileLabel).assertDoesNotExist()
    }
}
