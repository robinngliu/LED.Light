package com.example.data.ini

import com.example.data.model.IniConfigDocument
import com.example.data.model.LedFormatters
import com.example.data.model.LedNodeProfile
import com.example.data.model.WriteMode

sealed interface IniParseResult {
    data class Success(val document: IniConfigDocument) : IniParseResult
    data class Failure(val errorMessage: String) : IniParseResult
}

object IniConfigParser {

    val defaultProfile = LedNodeProfile(
        id = "aw20198_led",
        name = "AW20198 RGB LED",
        rgbNodePath = "/sys/class/leds/aw20198_led/on",
        rgbPrefix = "0xff",
        brightnessNodePath = "/sys/class/leds/aw20198_led/gcc",
        brightnessMin = 0x0a,
        brightnessMax = 0xff,
        writeMode = WriteMode.AUTO
    )

    val defaultDocument = IniConfigDocument(
        activeProfileId = defaultProfile.id,
        profiles = listOf(defaultProfile)
    )

    fun serialize(document: IniConfigDocument): String {
        val sb = StringBuilder()
        sb.appendLine("# LumaSys LED sysfs 节点配置文件")
        sb.appendLine("# 可定义多个 [profile_id] 方案，通过 [active] 指定当前生效节点")
        sb.appendLine()
        sb.appendLine("[active]")
        sb.appendLine("profile = ${document.activeProfile.id}")

        document.profiles.forEach { profile ->
            sb.appendLine()
            sb.appendLine("[${profile.id}]")
            sb.appendLine("name = ${profile.name}")
            sb.appendLine("rgb_node = ${profile.normalizedRgbNodePath}")
            sb.appendLine("rgb_prefix = ${LedFormatters.normalizeHexPrefix(profile.rgbPrefix)}")
            sb.appendLine("brightness_node = ${profile.normalizedBrightnessNodePath}")
            sb.appendLine("brightness_min_hex = ${profile.brightnessMinHex}")
            sb.appendLine("brightness_max_hex = ${profile.brightnessMaxHex}")
            sb.appendLine("write_mode = ${profile.writeMode.iniValue}")
        }
        return sb.toString().trimEnd() + "\n"
    }

    fun parse(rawText: String): IniParseResult {
        val sections = linkedMapOf<String, LinkedHashMap<String, String>>()
        var currentSection: String? = null

        val lines = rawText.lines()
        for ((index, rawLine) in lines.withIndex()) {
            val lineNumber = index + 1
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith(";")) {
                continue
            }

            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                val sectionName = trimmed.substring(1, trimmed.length - 1).trim()
                if (sectionName.isEmpty()) {
                    return IniParseResult.Failure("第 $lineNumber 行：配置节名称不能为空")
                }
                currentSection = sectionName
                sections.getOrPut(sectionName) { linkedMapOf() }
                continue
            }

            val eqIndex = trimmed.indexOf('=')
            if (eqIndex <= 0) {
                return IniParseResult.Failure("第 $lineNumber 行：格式错误，应为 key = value")
            }
            val section = currentSection
                ?: return IniParseResult.Failure("第 $lineNumber 行：键值对必须位于 [section] 区块内")

            val key = trimmed.substring(0, eqIndex).trim().lowercase()
            val value = trimmed.substring(eqIndex + 1).trim()
            sections.getOrPut(section) { linkedMapOf() }[key] = value
        }

        val activeId = sections["active"]?.get("profile")?.trim().orEmpty()
        val profiles = mutableListOf<LedNodeProfile>()

        for ((sectionId, entries) in sections) {
            if (sectionId.equals("active", ignoreCase = true)) continue

            val rgbNodeRaw = entries["rgb_node"]?.trim().orEmpty()
            val brightnessNodeRaw = entries["brightness_node"]?.trim().orEmpty()
            if (rgbNodeRaw.isEmpty() || brightnessNodeRaw.isEmpty()) {
                return IniParseResult.Failure("方案 [$sectionId] 缺少 rgb_node 或 brightness_node 路径")
            }
            if (!LedFormatters.isSafeSysfsPath(rgbNodeRaw)) {
                return IniParseResult.Failure("方案 [$sectionId] 的 rgb_node 路径包含非法字符")
            }
            if (!LedFormatters.isSafeSysfsPath(brightnessNodeRaw)) {
                return IniParseResult.Failure("方案 [$sectionId] 的 brightness_node 路径包含非法字符")
            }

            val rgbPrefixRaw = entries["rgb_prefix"]?.trim().takeUnless { it.isNullOrEmpty() } ?: "0xff"
            if (!LedFormatters.isValidHexPrefix(rgbPrefixRaw)) {
                return IniParseResult.Failure("方案 [$sectionId] 的 rgb_prefix ($rgbPrefixRaw) 不是有效的十六进制值")
            }

            val minHexRaw = entries["brightness_min_hex"]?.trim().takeUnless { it.isNullOrEmpty() } ?: "0x0a"
            val maxHexRaw = entries["brightness_max_hex"]?.trim().takeUnless { it.isNullOrEmpty() } ?: "0xff"
            val minVal = LedFormatters.parseHexByte(minHexRaw)
                ?: return IniParseResult.Failure("方案 [$sectionId] 的 brightness_min_hex ($minHexRaw) 无效")
            val maxVal = LedFormatters.parseHexByte(maxHexRaw)
                ?: return IniParseResult.Failure("方案 [$sectionId] 的 brightness_max_hex ($maxHexRaw) 无效")

            if (minVal >= maxVal) {
                return IniParseResult.Failure("方案 [$sectionId] 的最小亮度 ($minHexRaw) 必须小于最大亮度 ($maxHexRaw)")
            }

            val name = entries["name"]?.trim().takeUnless { it.isNullOrEmpty() } ?: sectionId
            val writeMode = WriteMode.fromIni(entries["write_mode"])

            profiles += LedNodeProfile(
                id = sectionId,
                name = name,
                rgbNodePath = LedFormatters.normalizeSysfsPath(rgbNodeRaw),
                rgbPrefix = LedFormatters.normalizeHexPrefix(rgbPrefixRaw),
                brightnessNodePath = LedFormatters.normalizeSysfsPath(brightnessNodeRaw),
                brightnessMin = minVal,
                brightnessMax = maxVal,
                writeMode = writeMode
            )
        }

        if (profiles.isEmpty()) {
            return IniParseResult.Failure("INI 文件中未找到有效的 LED 节点配置方案")
        }

        val resolvedActiveId = profiles.firstOrNull { it.id == activeId }?.id ?: profiles.first().id
        return IniParseResult.Success(
            IniConfigDocument(
                activeProfileId = resolvedActiveId,
                profiles = profiles
            )
        )
    }
}
