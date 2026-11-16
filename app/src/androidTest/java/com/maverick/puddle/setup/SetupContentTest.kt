package com.maverick.puddle.setup

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.maverick.puddle.R
import com.maverick.puddle.ui.theme.PuddleTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on a device or emulator: it draws the real screen and looks at what is on it. */
@RunWith(AndroidJUnit4::class)
class SetupContentTest {

    @get:Rule
    val screen = createAndroidComposeRule<ComponentActivity>()

    private fun text(id: Int): String = screen.activity.getString(id)

    private fun show(canPinWidget: Boolean, onAddWidget: () -> Unit = {}) {
        screen.setContent {
            PuddleTheme { SetupContent(canPinWidget = canPinWidget, onAddWidget = onAddWidget) }
        }
    }

    private fun assertManualStepsAreShown() {
        screen.onNodeWithText(text(R.string.setup_manual_step_1)).assertIsDisplayed()
        screen.onNodeWithText(text(R.string.setup_manual_step_2)).assertIsDisplayed()
        screen.onNodeWithText(text(R.string.setup_manual_step_3)).assertIsDisplayed()
    }

    @Test
    fun showsTheButtonAndTheManualSteps_whenTheLauncherCanAddTheWidget() {
        show(canPinWidget = true)

        screen.onNodeWithText(text(R.string.setup_add_widget)).assertIsDisplayed()
        screen.onNodeWithText(text(R.string.setup_manual_heading_with_button)).assertIsDisplayed()
        assertManualStepsAreShown()
    }

    @Test
    fun showsOnlyTheManualSteps_whenTheLauncherCannotAddTheWidget() {
        show(canPinWidget = false)

        screen.onNodeWithText(text(R.string.setup_add_widget)).assertDoesNotExist()
        screen.onNodeWithText(text(R.string.setup_manual_heading_alone)).assertIsDisplayed()
        assertManualStepsAreShown()
    }

    @Test
    fun tappingTheButton_asksForTheWidgetOnce() {
        var asked = 0
        show(canPinWidget = true, onAddWidget = { asked++ })

        screen.onNodeWithText(text(R.string.setup_add_widget)).performClick()

        assertEquals(1, asked)
    }
}
