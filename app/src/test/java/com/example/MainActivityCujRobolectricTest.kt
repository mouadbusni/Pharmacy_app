package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToLog
import androidx.compose.ui.test.printToString
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityCujRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchApp_andNavigateAcrossAllScreensWithoutCrash() {
        composeRule.waitForIdle()

        // Direct Hero Intro or auto-admin mode depending on FirebaseApp init in test
        val hasDirectIntroSignIn = composeRule
            .onAllNodes(androidx.compose.ui.test.hasTestTag("google_sign_in_button"))
            .fetchSemanticsNodes()
            .isNotEmpty()
        if (hasDirectIntroSignIn) {
            composeRule.onNodeWithTag("login_admin_skip_button").performClick()
            composeRule.waitForIdle()
        }

        // Home screen visible
        composeRule.onNodeWithTag("home_search_bar").assertIsDisplayed()

        // Open Notifications tab & mark all read when unread items are present
        composeRule.onNodeWithTag("tab_notifications").performClick()
        composeRule.waitForIdle()
        if (composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("mark_all_notifications_read"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        ) {
            composeRule.onNodeWithTag("mark_all_notifications_read").performClick()
            composeRule.waitForIdle()
        }

        // Open Favorites tab
        composeRule.onNodeWithTag("tab_favorites").performClick()
        composeRule.waitForIdle()

        // Open Profile tab & Orders screen
        composeRule.onNodeWithTag("tab_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_orders_row").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        // Back to Home
        composeRule.onNodeWithTag("tab_home").performClick()
        composeRule.waitForIdle()

        // Open Pharmacies directory & filters
        composeRule.onNodeWithTag("home_shortcut_directory").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("filter_open_now_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pharmacy_card_pharm_du_lys").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pharmacy_chat_button").performClick()
        composeRule.waitForIdle()
        System.err.println("CUJ_DEBUG_TREE:\n" + composeRule.onRoot(useUnmergedTree = true).printToString())
        composeRule.onNodeWithTag("chat_message_input").performTextInput("Hello")
        composeRule.onNodeWithTag("chat_send_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        // Open Cart & Checkout
        composeRule.onNodeWithTag("bottom_cart_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("proceed_checkout_button").performClick()
        composeRule.waitForIdle()
    }
}
