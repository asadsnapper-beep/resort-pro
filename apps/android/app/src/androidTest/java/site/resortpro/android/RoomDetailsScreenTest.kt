package site.resortpro.android

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.resortpro.android.core.network.RoomDto
import site.resortpro.android.feature.rooms.RoomDetailsSelection
import site.resortpro.android.ui.RoomDetailsContent
import site.resortpro.android.ui.theme.ResortProTheme

@RunWith(AndroidJUnit4::class)
class RoomDetailsScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun room() = RoomDto(
        id = "r1", number = "101", name = "Garden Suite", type = "DELUXE",
        maxOccupancy = 2, basePrice = 5500.0, status = "OCCUPIED",
    )

    @Test fun cachedRoomShowsAStaleStatusWarningNotAnAvailabilityClaim() {
        compose.setContent {
            ResortProTheme { RoomDetailsContent(RoomDetailsSelection(room(), null, 1000L, true)) {} }
        }
        compose.onNodeWithText("Room 101").assertIsDisplayed()
        compose.onNodeWithText("Current room status").assertIsDisplayed()
        compose.onNodeWithText("Occupied").assertIsDisplayed()
        compose.onNodeWithText("Offline room data", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Available for", substring = true).assertDoesNotExist()
    }

    @Test fun availabilityShowsTheSelectedDatesSeparatelyFromCurrentStatus() {
        compose.setContent {
            ResortProTheme {
                RoomDetailsContent(RoomDetailsSelection(room(), "2026-11-22" to "2026-11-24", 1000L, false)) {}
            }
        }
        compose.onNodeWithText("Current room status").assertIsDisplayed()
        compose.onNodeWithText("Occupied").assertIsDisplayed()
        compose.onNodeWithText("Available for 2026-11-22 to 2026-11-24").assertIsDisplayed()
    }

    @Test fun missingRoomOffersBackRatherThanInventingInformation() {
        compose.setContent { ResortProTheme { RoomDetailsContent(null) {} } }
        compose.onNodeWithText("Room details are no longer available.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Room 101").assertDoesNotExist()
    }
}
