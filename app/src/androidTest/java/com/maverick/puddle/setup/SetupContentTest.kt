package com.maverick.puddle.setup

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.maverick.puddle.R
import com.maverick.puddle.ui.theme.PuddleTheme
import com.maverick.puddle.widget.Pet
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SetupContentTest {

    @get:Rule
    val screen = createAndroidComposeRule<ComponentActivity>()

    private fun text(id: Int): String = screen.activity.getString(id)

    private fun addButton(pet: Pet): String = screen.activity.getString(R.string.setup_add_widget, text(pet.displayName))

    private fun show(canPinWidget: Boolean, onAddWidget: (Pet) -> Unit = {}) {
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

        screen.onNodeWithText(addButton(Pet.Puddle)).assertIsDisplayed()
        screen.onNodeWithText(text(R.string.setup_manual_heading_with_button)).assertIsDisplayed()
        assertManualStepsAreShown()
    }

    @Test
    fun showsOnlyTheManualSteps_whenTheLauncherCannotAddTheWidget() {
        show(canPinWidget = false)

        screen.onNodeWithText(addButton(Pet.Puddle)).assertDoesNotExist()
        screen.onNodeWithText(text(R.string.setup_manual_heading_alone)).assertIsDisplayed()
        assertManualStepsAreShown()
    }

    @Test
    fun tappingTheButton_asksOnceForThePetInView() {
        val asked = mutableListOf<Pet>()
        show(canPinWidget = true, onAddWidget = { asked += it })

        for (pet in Pet.entries) {
            screen.onNode(hasScrollToIndexAction()).performScrollToIndex(pet.ordinal)
            screen.onNodeWithText(addButton(pet)).performClick()
        }

        assertEquals(Pet.entries.toList(), asked)
    }

    @Test
    fun swiping_showsTheNextPet() {
        show(canPinWidget = true)

        screen.onNode(hasScrollToIndexAction()).performTouchInput { swipeLeft(startX = width * 0.7f, endX = width * 0.3f) }

        screen.onNodeWithText(text(Pet.Mint.displayName)).assertIsDisplayed()
        screen.onNodeWithText(addButton(Pet.Mint)).assertIsDisplayed()
    }

    @Test
    fun choosingANeighbour_bringsItIntoView() {
        show(canPinWidget = true)
        screen.onNodeWithContentDescription(text(Pet.Puddle.displayName)).assertIsSelected()

        screen.onNodeWithContentDescription(text(Pet.Mint.displayName)).assertIsNotSelected().performClick()

        screen.onNodeWithContentDescription(text(Pet.Mint.displayName)).assertIsSelected()
        screen.onNodeWithText(addButton(Pet.Mint)).assertIsDisplayed()
    }
}
