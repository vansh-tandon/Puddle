package com.maverick.puddle.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WidgetSizeTest {

    private val widgetInfo = File("src/main/res/xml/puddle_widget_info.xml").readText()
    private val resources = File("src/main/res")
    private val baseSizeFile = File(resources, "values/widget_size.xml")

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
        val baseNames = dimensFrom(baseSizeFile).keys
        for (file in sizeFiles) {
            val unknown = dimensFrom(file).keys - baseNames
            assertTrue("${file.parentFile!!.name}: unknown sizes $unknown", unknown.isEmpty())
        }
    }

    @Test
    fun `every pet's widget settings are Puddle's, with its own pictures`() {
        for (pet in Pet.entries - Pet.Puddle) {
            val name = pet.name.lowercase()
            val settings = File(resources, "xml/${name}_widget_info.xml").readText()

            assertEquals("$pet", widgetInfo.replace("/pet_", "/pet_${name}_"), settings)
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
