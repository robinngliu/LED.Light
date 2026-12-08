package com.example

import com.example.data.ini.IniConfigParser
import com.example.data.ini.IniParseResult
import com.example.data.model.LedFormatters
import com.example.data.model.WriteMode
import com.example.data.pantone.PantoneCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun formatters_generateExactSysfsEchoCommands() {
        val rgbPayload = LedFormatters.formatRgbPayload("0xff", 0x00, 0xBF, 0x76)
        val rgbCmd = LedFormatters.formatEchoCommand(rgbPayload, "sys/class/leds/aw20198_led/on")
        assertEquals("echo 0xff 0x00bf76 > /sys/class/leds/aw20198_led/on", rgbCmd)

        val gccPayload = LedFormatters.formatBrightnessPayload(0x29)
        val gccCmd = LedFormatters.formatEchoCommand(gccPayload, "sys/class/leds/aw20198_led/gcc")
        assertEquals("echo 0x29 > /sys/class/leds/aw20198_led/gcc", gccCmd)
    }

    @Test
    fun brightness_maps0aToFfAcross10To100Percent() {
        assertEquals(10, LedFormatters.brightnessToPercent(0x0a, 0x0a, 0xff))
        assertEquals(100, LedFormatters.brightnessToPercent(0xff, 0x0a, 0xff))
        assertEquals(0x29, LedFormatters.parseHexByte("0x29"))
        assertEquals(0x0a, LedFormatters.parseHexByte("0a"))
    }

    @Test
    fun iniParser_roundTripsDefaultAndMultiProfileIni() {
        val serialized = IniConfigParser.serialize(IniConfigParser.defaultDocument)
        val parsed = IniConfigParser.parse(serialized)
        assertTrue(parsed is IniParseResult.Success)
        val doc = (parsed as IniParseResult.Success).document
        assertEquals("aw20198_led", doc.activeProfile.id)
        assertEquals("/sys/class/leds/aw20198_led/on", doc.activeProfile.rgbNodePath)
        assertEquals("/sys/class/leds/aw20198_led/gcc", doc.activeProfile.brightnessNodePath)
        assertEquals(0x0a, doc.activeProfile.brightnessMin)
        assertEquals(0xff, doc.activeProfile.brightnessMax)
        assertEquals(WriteMode.AUTO, doc.activeProfile.writeMode)
    }

    @Test
    fun iniParser_rejectsUnsafeSysfsPath() {
        val malicious = """
            [active]
            profile = bad
            [bad]
            rgb_node = /sys/class/leds/a;rm -rf /
            brightness_node = /sys/class/leds/aw20198_led/gcc
        """.trimIndent()
        val parsed = IniConfigParser.parse(malicious)
        assertTrue(parsed is IniParseResult.Failure)
    }

    @Test
    fun pantoneCatalog_matchesExactAndNearestColors() {
        val exact = PantoneCatalog.findClosestMatch(0x00, 0xBF, 0x76)
        assertTrue(exact.isExact)
        assertEquals("3395 C", exact.swatch.code)

        val near = PantoneCatalog.findClosestMatch(0x02, 0xBD, 0x78)
        assertFalse(near.isExact)
        assertEquals("3395 C", near.swatch.code)
    }
}
