package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class SaydaliyatiCujRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainActivityLaunchAndNavigateCoreFlowsWithoutCrash() {
        composeRule.waitForIdle()

        // Splash -> Login -> Admin bypass -> Home (or direct Home when FirebaseApp is uninitialized in Robolectric)
        val hasSplashStart = composeRule
            .onAllNodes(androidx.compose.ui.test.hasTestTag("start_now_button"))
            .fetchSemanticsNodes()
            .isNotEmpty()
        if (hasSplashStart) {
            composeRule.onNodeWithTag("start_now_button").assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("login_admin_skip_button").performScrollTo().performClick()
            composeRule.waitForIdle()
        }

        // Home is displayed + active pharmacy selector pill works
        composeRule.onNodeWithTag("home_search_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("home_shortcut_map").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_select_closest_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_selected_pharmacy_card").assertIsDisplayed()
        composeRule.onNodeWithTag("map_confirm_fastest_pharmacy_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("active_pharmacy_selector").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pick_pharmacy_pharm_khouloud").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_notifications_button").performClick()
        composeRule.waitForIdle()

        // Notifications screen & mark all read (when unread items remain)
        if (composeRule.onAllNodes(hasTestTag("mark_all_notifications_read")).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("mark_all_notifications_read").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        // Search Products & Product Detail (pack size + stock badge)
        composeRule.onNodeWithTag("home_search_bar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("products_lazy_list")
            .performScrollToNode(hasTestTag("product_card_prod_magneb6"))
        composeRule.onNodeWithTag("product_card_prod_magneb6").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_pack_size_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_stock_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("add_to_cart_cta").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        // Open pharmacies list & filters & verify Map View entry point
        composeRule.onNodeWithTag("home_shortcut_directory").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pharmacies_open_map_button").assertIsDisplayed()
        composeRule.onNodeWithTag("filter_open_now_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pharmacy_card_pharm_du_lys").performClick()
        composeRule.waitForIdle()

        // Pharmacy profile -> chat
        composeRule.onNodeWithTag("pharmacy_directions_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pharmacy_chat_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_message_input").performTextInput("هل فيتامين سي متوفر؟")
        composeRule.onNodeWithTag("chat_send_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        // Cart -> Checkout -> Validate invalid phone blocked then valid Moroccan phone -> Order -> Orders screen
        composeRule.onNodeWithTag("bottom_cart_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("proceed_checkout_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("checkout_address_input").performScrollTo().performTextInput("Rue Zerktouni 18")
        composeRule.onNodeWithTag("payment_method_cash").performScrollTo().performClick()
        composeRule.onNodeWithTag("checkout_phone_input").performScrollTo().performTextInput("12345")
        composeRule.onNodeWithTag("confirm_order_button").performClick()
        composeRule.waitForIdle()
        // Order confirmation dialog should NOT appear for invalid phone
        assert(
            composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("checkout_track_order_btn"))
                .fetchSemanticsNodes()
                .isEmpty()
        )
        // Enter valid Moroccan phone after clearing via replacement
        composeRule.onNodeWithTag("checkout_phone_input").performScrollTo()
            .performTextReplacement("0612345678")
        composeRule.onNodeWithTag("confirm_order_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("checkout_track_order_btn").performClick()
        composeRule.waitForIdle()

        // Back home -> Profile -> Two-Tier Updates dialog -> Orders
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_updates_row").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_updates_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("updates_live_sync_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("updates_dev_diagnostics_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("updates_repo_input").performScrollTo().assertIsDisplayed()
    }
}

