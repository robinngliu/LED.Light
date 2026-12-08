package com.example.data.pantone

import androidx.compose.ui.graphics.Color
import com.example.data.model.LedFormatters
import kotlin.math.sqrt

enum class PantoneCategory(val label: String) {
    ALL("全部"),
    GREEN_TEAL("绿青"),
    RED_CORAL("红橙"),
    YELLOW_GOLD("黄琥珀"),
    BLUE_CYAN("蓝靛"),
    PURPLE_PINK("紫粉"),
    WHITE_LIGHT("白光")
}

data class PantoneSwatch(
    val code: String,
    val nameEn: String,
    val nameZh: String,
    val r: Int,
    val g: Int,
    val b: Int,
    val category: PantoneCategory
) {
    val hexUpper: String
        get() = "#${LedFormatters.formatRgbHex6(r, g, b).uppercase()}"

    val hexLower0x: String
        get() = "0x${LedFormatters.formatRgbHex6(r, g, b)}"

    val composeColor: Color
        get() = Color(r, g, b)
}

data class PantoneMatch(
    val swatch: PantoneSwatch,
    val isExact: Boolean,
    val distance: Double
)

object PantoneCatalog {

    val swatches: List<PantoneSwatch> = listOf(
        // Featured & Green / Teal
        PantoneSwatch("3395 C", "Mint Emerald", "薄荷翡翠绿", 0x00, 0xBF, 0x76, PantoneCategory.GREEN_TEAL),
        PantoneSwatch("3262 C", "Tiffany Teal", "蒂芙尼青", 0x00, 0xBF, 0xB3, PantoneCategory.GREEN_TEAL),
        PantoneSwatch("354 C", "Emerald Green", "祖母绿", 0x00, 0xB1, 0x40, PantoneCategory.GREEN_TEAL),
        PantoneSwatch("375 C", "Fresh Lime", "鲜柠青绿", 0x97, 0xD7, 0x00, PantoneCategory.GREEN_TEAL),
        PantoneSwatch("2417 C", "Malachite", "孔雀石绿", 0x00, 0x8C, 0x5A, PantoneCategory.GREEN_TEAL),
        PantoneSwatch("320 C", "Deep Lagoon", "深湖青", 0x00, 0x9C, 0xA6, PantoneCategory.GREEN_TEAL),
        PantoneSwatch("802 C", "Neon Green", "荧光纯绿", 0x00, 0xFF, 0x00, PantoneCategory.GREEN_TEAL),

        // Red & Coral / Orange
        PantoneSwatch("186 C", "Classic Red", "经典正红", 0xC8, 0x10, 0x2E, PantoneCategory.RED_CORAL),
        PantoneSwatch("032 C", "Bright Red", "明焰红", 0xEF, 0x33, 0x40, PantoneCategory.RED_CORAL),
        PantoneSwatch("16-1546", "Living Coral", "活珊瑚橘", 0xFF, 0x6F, 0x61, PantoneCategory.RED_CORAL),
        PantoneSwatch("18-1750", "Viva Magenta", "非凡洋红", 0xBE, 0x34, 0x55, PantoneCategory.RED_CORAL),
        PantoneSwatch("165 C", "Vibrant Orange", "活力亮橙", 0xFF, 0x67, 0x1F, PantoneCategory.RED_CORAL),
        PantoneSwatch("1505 C", "Tangerine", "柑橘橙", 0xFF, 0x69, 0x00, PantoneCategory.RED_CORAL),
        PantoneSwatch("13-1023", "Peach Fuzz", "柔和桃", 0xFF, 0xBE, 0x98, PantoneCategory.RED_CORAL),
        PantoneSwatch("RGB-R", "Pure Red", "纯红测试", 0xFF, 0x00, 0x00, PantoneCategory.RED_CORAL),

        // Yellow & Amber / Gold
        PantoneSwatch("109 C", "Sun Yellow", "向日葵黄", 0xFF, 0xD1, 0x00, PantoneCategory.YELLOW_GOLD),
        PantoneSwatch("116 C", "Warm Gold", "璀璨暖金", 0xFF, 0xCD, 0x00, PantoneCategory.YELLOW_GOLD),
        PantoneSwatch("1235 C", "Amber Gold", "琥珀金黄", 0xFF, 0xB8, 0x1C, PantoneCategory.YELLOW_GOLD),
        PantoneSwatch("137 C", "Marigold", "万寿菊黄", 0xFF, 0xA3, 0x00, PantoneCategory.YELLOW_GOLD),
        PantoneSwatch("102 C", "Lemon Zest", "柠檬黄", 0xFC, 0xE3, 0x00, PantoneCategory.YELLOW_GOLD),
        PantoneSwatch("13-0647", "Illuminating", "亮丽黄", 0xF5, 0xDF, 0x4D, PantoneCategory.YELLOW_GOLD),

        // Blue & Cyan
        PantoneSwatch("2995 C", "Sky Cyan", "晴空天青", 0x00, 0xA9, 0xE0, PantoneCategory.BLUE_CYAN),
        PantoneSwatch("306 C", "Ice Aqua", "冰川水蓝", 0x00, 0xB5, 0xE2, PantoneCategory.BLUE_CYAN),
        PantoneSwatch("285 C", "Electric Blue", "电光蓝", 0x00, 0x72, 0xCE, PantoneCategory.BLUE_CYAN),
        PantoneSwatch("2728 C", "Cobalt Blue", "宝石钴蓝", 0x00, 0x47, 0xBB, PantoneCategory.BLUE_CYAN),
        PantoneSwatch("19-4052", "Classic Blue", "经典深蓝", 0x0F, 0x4C, 0x81, PantoneCategory.BLUE_CYAN),
        PantoneSwatch("279 C", "Azure Mist", "蔚蓝", 0x41, 0x8F, 0xDE, PantoneCategory.BLUE_CYAN),
        PantoneSwatch("RGB-B", "Pure Blue", "纯蓝测试", 0x00, 0x00, 0xFF, PantoneCategory.BLUE_CYAN),

        // Purple & Pink
        PantoneSwatch("17-3938", "Very Peri", "长春花蓝", 0x66, 0x67, 0xAB, PantoneCategory.PURPLE_PINK),
        PantoneSwatch("266 C", "Royal Violet", "皇室紫罗兰", 0x75, 0x3B, 0xBD, PantoneCategory.PURPLE_PINK),
        PantoneSwatch("2592 C", "Orchid Glow", "兰花紫", 0x9B, 0x26, 0xB6, PantoneCategory.PURPLE_PINK),
        PantoneSwatch("213 C", "Hot Pink", "电光玫红", 0xE3, 0x1C, 0x79, PantoneCategory.PURPLE_PINK),
        PantoneSwatch("2395 C", "Neon Magenta", "霓虹品红", 0xDA, 0x18, 0x84, PantoneCategory.PURPLE_PINK),
        PantoneSwatch("2567 C", "Soft Lavender", "薰衣草紫", 0xA7, 0x7B, 0xCA, PantoneCategory.PURPLE_PINK),
        PantoneSwatch("189 C", "Blossom Pink", "樱花粉", 0xF5, 0x7E, 0xB6, PantoneCategory.PURPLE_PINK),

        // White & Neutral Lighting
        PantoneSwatch("6500K", "Pure White", "纯白冷光", 0xFF, 0xFF, 0xFF, PantoneCategory.WHITE_LIGHT),
        PantoneSwatch("7500K", "Ice White", "冰白冷光", 0xE8, 0xF4, 0xFF, PantoneCategory.WHITE_LIGHT),
        PantoneSwatch("5000K", "Daylight", "自然日光", 0xFF, 0xF8, 0xEB, PantoneCategory.WHITE_LIGHT),
        PantoneSwatch("3000K", "Warm White", "温馨暖白", 0xFF, 0xDC, 0xA8, PantoneCategory.WHITE_LIGHT),
        PantoneSwatch("2200K", "Candle Amber", "烛光柔琥", 0xFF, 0xB5, 0x5A, PantoneCategory.WHITE_LIGHT),
        PantoneSwatch("CG 6 C", "Soft Silver", "柔银灰光", 0xA7, 0xA8, 0xAA, PantoneCategory.WHITE_LIGHT)
    )

    val quickRowSwatches: List<PantoneSwatch> = listOf(
        swatches[0],  // 3395 C Mint Emerald (#00BF76)
        swatches[1],  // 3262 C Tiffany Teal
        swatches[9],  // 16-1546 Living Coral
        swatches[11], // 165 C Vibrant Orange
        swatches[15], // 109 C Sun Yellow
        swatches[21], // 2995 C Sky Cyan
        swatches[24], // 2728 C Cobalt Blue
        swatches[28], // 17-3938 Very Peri
        swatches[31], // 213 C Hot Pink
        swatches[35], // 6500K Pure White
        swatches[38], // 3000K Warm White
        swatches[14], // Pure Red
        swatches[6],  // Pure Green
        swatches[27]  // Pure Blue
    )

    fun findClosestMatch(r: Int, g: Int, b: Int): PantoneMatch {
        var best = swatches.first()
        var bestDist = Double.MAX_VALUE

        for (swatch in swatches) {
            if (swatch.r == r && swatch.g == g && swatch.b == b) {
                return PantoneMatch(swatch = swatch, isExact = true, distance = 0.0)
            }
            // Weighted redmean perceptual color distance
            val rMean = (r + swatch.r) / 2.0
            val dr = (r - swatch.r).toDouble()
            val dg = (g - swatch.g).toDouble()
            val db = (b - swatch.b).toDouble()
            val dist = sqrt(
                (2.0 + rMean / 256.0) * dr * dr +
                    4.0 * dg * dg +
                    (2.0 + (255.0 - rMean) / 256.0) * db * db
            )
            if (dist < bestDist) {
                bestDist = dist
                best = swatch
            }
        }
        return PantoneMatch(swatch = best, isExact = false, distance = bestDist)
    }

    fun filter(category: PantoneCategory, query: String): List<PantoneSwatch> {
        val q = query.trim().lowercase()
        return swatches.filter { swatch ->
            val categoryOk = category == PantoneCategory.ALL || swatch.category == category
            val queryOk = q.isEmpty() ||
                swatch.code.lowercase().contains(q) ||
                swatch.nameEn.lowercase().contains(q) ||
                swatch.nameZh.lowercase().contains(q) ||
                swatch.hexUpper.lowercase().contains(q)
            categoryOk && queryOk
        }
    }
}
