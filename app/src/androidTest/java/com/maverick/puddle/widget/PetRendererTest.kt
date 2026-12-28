package com.maverick.puddle.widget

import android.content.ComponentName
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PetRendererTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun aTapGoesToThePetsOwnProvider() {
        for (pet in Pet.entries) {
            val tap = PetRenderer.tapIntent(context, pet)

            assertEquals(ComponentName(context, pet.provider), tap.component)
            assertEquals(PetRenderer.ACTION_PET_TAPPED, tap.action)
        }
    }
}
