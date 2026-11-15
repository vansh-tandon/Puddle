package com.maverick.puddle.shared

import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Proves the shared module is wired up correctly on every target it compiles for.
 *
 * The module has no code of its own yet. This test uses the date library, so it fails
 * if that library cannot be resolved for the JVM or for iOS.
 */
class SharedModuleSmokeTest {

    @Test
    fun dateLibraryWorksOnThisTarget() {
        assertEquals(7, LocalTime.parse("07:00").hour)
    }
}
