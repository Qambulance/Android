package com.qambulance.qambulance

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.qambulance.qambulance.data.model.Hospital
import com.qambulance.qambulance.data.model.LocationCoordinates
import com.qambulance.qambulance.data.model.QuickResponse
import com.qambulance.qambulance.data.repository.IHospitalRepository
import com.qambulance.qambulance.location.ILocationProvider
import com.qambulance.qambulance.ui.MainScreen
import com.qambulance.qambulance.ui.MainViewModel
import com.qambulance.qambulance.ui.theme.AndroidAppTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainScreenE2ETest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private class MockRepo : IHospitalRepository {
        val testHospitals =
            listOf(
                Hospital(
                    name = "Charité Campus Mitte",
                    latitude = 52.5255,
                    longitude = 13.3850,
                    distance = 450,
                ),
                Hospital(
                    name = "St. Hedwig Hospital",
                    latitude = 52.5280,
                    longitude = 13.3980,
                    distance = 890,
                ),
            )

        override suspend fun getNearbyHospitals(location: LocationCoordinates): Result<QuickResponse> =
            Result.success(
                QuickResponse(
                    ok = true,
                    hospitals = testHospitals,
                    msg = "Successfully returned hospitals",
                ),
            )
    }

    private class MockLocationProvider : ILocationProvider {
        override fun hasLocationPermission() = true

        override fun isLocationEnabled() = true

        override suspend fun getCurrentLocation(allowRecentFix: Boolean) = LocationCoordinates(52.5200, 13.4050)
    }

    @Test
    fun searchDropdown_isDismissedAfterClearingAndEnteringFullscreen() {
        val viewModel = MainViewModel(repository = MockRepo(), locationProvider = MockLocationProvider())

        composeTestRule.setContent {
            AndroidAppTheme {
                MainScreen(
                    viewModel = viewModel,
                    onRequestLocationPermission = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("enter_app_button").performClick()
        composeTestRule.waitForIdle()

        assertTrue(composeTestRule.onAllNodesWithTag("place_search_dropdown").fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithTag("place_search_input").performTextInput("x")
        composeTestRule.onNodeWithTag("place_search_dropdown").assertIsDisplayed()

        composeTestRule.onNodeWithTag("place_search_close").performClick()
        assertTrue(composeTestRule.onAllNodesWithTag("place_search_dropdown").fetchSemanticsNodes().isEmpty())

        composeTestRule.onNodeWithContentDescription("Clear search").performClick()
        composeTestRule.onNodeWithTag("place_search_input").performTextInput("x")
        composeTestRule.onNodeWithTag("place_search_dropdown").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Clear search").performClick()
        assertTrue(composeTestRule.onAllNodesWithTag("place_search_dropdown").fetchSemanticsNodes().isEmpty())

        composeTestRule.onNodeWithTag("place_search_input").performTextInput("x")
        composeTestRule.onNodeWithTag("place_search_dropdown").assertIsDisplayed()
        composeTestRule.onNodeWithTag("map_fullscreen_toggle").performClick()
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodesWithTag("place_search_dropdown").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun e2e_loadingScreen_thenAmbulanceButton_map_andHospitalVisuals() {
        val viewModel = MainViewModel(repository = MockRepo(), locationProvider = MockLocationProvider())
        var requestedPermission = false

        composeTestRule.setContent {
            AndroidAppTheme {
                MainScreen(
                    viewModel = viewModel,
                    onRequestLocationPermission = { requestedPermission = true },
                )
            }
        }

        // 1. Initial State: Loading screen is displayed
        composeTestRule.onNodeWithTag("loading_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("loading_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("loading_logo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("enter_app_button").assertIsDisplayed()

        // 2. Transition from loading screen
        composeTestRule.onNodeWithTag("enter_app_button").performClick()
        composeTestRule.waitForIdle()

        // 3. Main Screen UI: Ambulance Call button and Map are displayed
        composeTestRule.onNodeWithTag("ambulance_call_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("map_view").assertIsDisplayed()
        composeTestRule.onNodeWithTag("user_location_marker").assertIsDisplayed()

        // 4. Click Ambulance Call Button to fetch hospitals
        composeTestRule.onNodeWithTag("ambulance_call_button").performClick()
        composeTestRule.waitForIdle()

        // 5. Hospital count and markers on map are displayed
        composeTestRule.onNodeWithTag("hospitals_count_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hospital_marker_0").assertIsDisplayed()

        // 6. Click on a hospital marker on the map -> Shows single hospital visual
        composeTestRule.onNodeWithTag("hospital_marker_0").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hospital_detail_visual_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("action_call_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("action_route_button").assertIsDisplayed()

        // Close the detail visual
        composeTestRule.onNodeWithTag("close_hospital_detail_button").performClick()
        composeTestRule.waitForIdle()

        // 7. Open the list using the explicit hospitals control
        composeTestRule.onNodeWithTag("open_hospitals_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hospital_list_visual_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hospitals_lazy_list").assertIsDisplayed()

        // Close the list visual
        composeTestRule.onNodeWithTag("close_hospital_list_button").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun e2e_locationPermissionDialog_triggersCallback() {
        val viewModel = MainViewModel(repository = MockRepo(), locationProvider = null)
        var requestedPermission = false

        composeTestRule.setContent {
            AndroidAppTheme {
                MainScreen(
                    viewModel = viewModel,
                    onRequestLocationPermission = { requestedPermission = true },
                )
            }
        }

        // Dismiss loading screen
        composeTestRule.onNodeWithTag("enter_app_button").performClick()
        composeTestRule.waitForIdle()

        // Simulate permission denied
        viewModel.onLocationPermissionResult(granted = false)
        composeTestRule.waitForIdle()

        // Permission dialog appears
        composeTestRule.onNodeWithTag("permission_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("grant_permission_button").performClick()
        composeTestRule.waitForIdle()

        assert(requestedPermission)
    }

    @Test
    fun e2e_themeSettings_opensAndChangesTheme() {
        val viewModel = MainViewModel(repository = MockRepo(), locationProvider = null)
        var requestedLocationPermission = false

        composeTestRule.setContent {
            AndroidAppTheme {
                MainScreen(
                    viewModel = viewModel,
                    onRequestLocationPermission = { requestedLocationPermission = true },
                )
            }
        }

        // Dismiss loading screen
        composeTestRule.onNodeWithTag("enter_app_button").performClick()
        composeTestRule.waitForIdle()

        // Open settings
        composeTestRule.onNodeWithTag("settings_button").performClick()
        composeTestRule.waitForIdle()

        // Verify settings dialog and theme options are displayed
        composeTestRule.onNodeWithTag("settings_dialog").assertIsDisplayed()
        val themeNames =
            listOf(
                "SYSTEM",
                "LIGHT_ISLANDS",
                "AMBER_SUNRISE",
                "DARK_ISLANDS",
                "CYBER_EMERGENCY",
                "ECLIPSE_STEALTH",
                "ARCTIC_RESPONSE",
                "FOREST_RESOLVE",
                "ROSE_ALERT",
                "MIDNIGHT_AMBER",
            )
        themeNames.forEach { themeName ->
            val themeTag = "theme_option_$themeName"
            composeTestRule
                .onNodeWithTag("theme_options_list")
                .performScrollToNode(hasTestTag(themeTag))
            composeTestRule.onNodeWithTag(themeTag).assertIsDisplayed()
        }

        // Select Cyber Emergency
        composeTestRule
            .onNodeWithTag("theme_options_list")
            .performScrollToNode(hasTestTag("theme_option_CYBER_EMERGENCY"))
        composeTestRule.onNodeWithTag("theme_option_CYBER_EMERGENCY").performClick()
        composeTestRule.waitForIdle()

        assert(viewModel.uiState.value.selectedTheme == com.qambulance.qambulance.ui.theme.AppThemeSetting.CYBER_EMERGENCY)

        composeTestRule.onNodeWithTag("settings_section_CREDITS").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Authors").assertIsDisplayed()
        composeTestRule.onNodeWithText("Kyam").assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_section_LOCATION").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Permission: Not granted").assertIsDisplayed()
        composeTestRule.onNodeWithText("Device location services: Off").assertIsDisplayed()
        composeTestRule.onNodeWithText("Grant Permission").performClick()
        assert(requestedLocationPermission)

        // Close settings
        composeTestRule.onNodeWithTag("close_settings_button").performClick()
        composeTestRule.waitForIdle()
    }
}
