package com.maverick.puddle.widget

import co.touchlab.kermit.Logger

/**
 * Every widget event is logged under this one tag, so what happened on a device can be
 * read back with: adb logcat -s Puddle
 */
val puddleLog: Logger = Logger.withTag("Puddle")
