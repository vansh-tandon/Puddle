package com.maverick.puddle.shared

import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class SharedModuleSmokeTest {

    @Test
    fun dateLibraryWorksOnThisTarget() {
        assertEquals(7, LocalTime.parse("07:00").hour)
    }
}
