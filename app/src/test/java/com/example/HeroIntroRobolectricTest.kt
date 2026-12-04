package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.auth.LoginScreen
import com.example.ui.theme.SaydaliyatiTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class HeroIntroRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun heroIntroRendersDirectGoogleSignInAndGuestPreviewWithoutLogoStep() {
        var guestSkipped = false

        composeRule.setContent {
            SaydaliyatiTheme {
                LoginScreen(
                    onAuthSuccess = {},
                    onAdminSkipSignIn = { guestSkipped = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("login_admin_skip_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        assertTrue(guestSkipped)
    }
}
