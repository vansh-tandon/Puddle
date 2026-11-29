package com.maverick.puddle.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The widget's sizes are kept in one file of their own, so they are easy to change.
 * Android reads them from the widget metadata when the app is installed,
 * so a mistake there, such as a maximum smaller than the minimum, would only show up as
 * a widget that cannot be resized. These tests catch that before a release.
 */
class WidgetSizeTest {

    // Unit tests run from the app module's folder, so these are the real files.
    private val widgetInfo = File("src/main/res/xml/puddle_widget_info.xml").readText()
    private val resources = File("src/main/res")
    private val baseSizeFile = File(resources, "values/widget_size.xml")

    /** The base file and every screen-size override (values-sw600dp and so on). */
    private val sizeFiles: List<File> = resources.listFiles()!!
        .filter { it.name.startsWith("values") }
        .map { File(it, "widget_size.xml") }
        .filter { it.exists() }

    private val sizeAttributes = listOf(
        "minWidth", "minHeight",
        "minResizeWidth", "minResizeHeight",
        "maxResizeWidth", "maxResizeHeight",
    )

    @Test
    fun `every size in the widget metadata comes from the size file`() {
        for (attribute in sizeAttributes) {
            val value = attributeValue(attribute)
            assertTrue("$attribute is \"$value\"; it must point at @dimen/...", value.startsWith("@dimen/"))
        }
    }

    @Test
    fun `on every screen size the sizes are in order, smallest to largest`() {
        val base = dimensFrom(baseSizeFile)

        for (file in sizeFiles) {
            // A screen-size file may override only some values; the rest come from the base file.
            val dimens = base + dimensFrom(file)
            fun dp(attribute: String): Int = dimens.getValue(attributeValue(attribute).removePrefix("@dimen/"))

            val where = file.parentFile!!.name
            assertTrue("$where: minResizeWidth must not exceed minWidth", dp("minResizeWidth") <= dp("minWidth"))
            assertTrue("$where: minResizeHeight must not exceed minHeight", dp("minResizeHeight") <= dp("minHeight"))
            assertTrue("$where: maxResizeWidth must be at least minWidth", dp("maxResizeWidth") >= dp("minWidth"))
            assertTrue("$where: maxResizeHeight must be at least minHeight", dp("maxResizeHeight") >= dp("minHeight"))
        }
    }

    @Test
    fun `a screen-size file only overrides sizes that exist in the base file`() {
        // A misspelled name would otherwise be ignored, and that screen size would quietly
        // keep the base value.
        val baseNames = dimensFrom(baseSizeFile).keys
        for (file in sizeFiles) {
            val unknown = dimensFrom(file).keys - baseNames
            assertTrue("${file.parentFile!!.name}: unknown sizes $unknown", unknown.isEmpty())
        }
    }

    @Test
    fun `the widget can be resized both ways`() {
        assertEquals("horizontal|vertical", attributeValue("resizeMode"))
    }

    private fun attributeValue(name: String): String {
        val match = Regex("""android:$name="([^"]+)"""").find(widgetInfo)
        assertTrue("the widget metadata must set android:$name", match != null)
        return match!!.groupValues[1]
    }

    /**
     * Reads `<dimen name="x">123dp</dimen>` entries. Only whole dp values are allowed, so any
     * other entry (such as `90.5dp` or `100px`) fails the test instead of being skipped.
     */
    private fun dimensFrom(file: File): Map<String, Int> {
        val text = file.readText()
        val dimens = Regex("""<dimen name="([^"]+)">(\d+)dp</dimen>""")
            .findAll(text)
            .associate { it.groupValues[1] to it.groupValues[2].toInt() }
        val entries = Regex("""<dimen\b""").findAll(text).count()
        assertEquals("${file.parentFile!!.name}: every size must be a whole number of dp", entries, dimens.size)
        return dimens
    }
}
