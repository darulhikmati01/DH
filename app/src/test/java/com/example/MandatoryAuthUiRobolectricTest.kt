package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.components.ExitAppConfirmationDialog
import com.example.ui.components.LogoutConfirmationDialog
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.DarulHikamTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MandatoryAuthUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `logout dialog shows required prompt and handles Cancel vs Yes Log Out`() {
        var cancelCount = 0
        var confirmCount = 0

        composeRule.setContent {
            DarulHikamTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    LogoutConfirmationDialog(
                        onConfirm = { confirmCount++ },
                        onDismiss = { cancelCount++ }
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Are you sure you want to log out?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").assertIsDisplayed()
        composeRule.onNodeWithText("Yes, Log Out").assertIsDisplayed()

        // Cancel keeps the current session active
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()
        assertEquals(1, cancelCount)
        assertEquals(0, confirmCount)

        // Confirm triggers logout
        composeRule.onNodeWithTag("confirm_sign_out_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(1, confirmCount)
    }

    @Test
    fun `exit dialog shows required prompt and handles Stay in App vs Exit`() {
        var stayCount = 0
        var exitCount = 0

        composeRule.setContent {
            DarulHikamTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    ExitAppConfirmationDialog(
                        onConfirm = { exitCount++ },
                        onDismiss = { stayCount++ }
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Are you sure you want to exit DARUL HIKAM01?").assertIsDisplayed()
        composeRule.onNodeWithText("Stay in App").assertIsDisplayed()
        composeRule.onNodeWithText("Exit").assertIsDisplayed()

        // Stay in App keeps the session and app open
        composeRule.onNodeWithText("Stay in App").performClick()
        composeRule.waitForIdle()
        assertEquals(1, stayCount)
        assertEquals(0, exitCount)

        // Confirm Exit terminates session and closes app
        composeRule.onNodeWithTag("confirm_exit_app_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(1, exitCount)
    }
}
