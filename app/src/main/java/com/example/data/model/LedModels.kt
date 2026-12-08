package com.example.data.model

import kotlin.math.roundToInt

enum class WriteMode(val iniValue: String, val label: String) {
    AUTO("auto", "自动 (直写优先，授权后回退 Root)"),
    DIRECT("direct", "仅直接写入 (系统签名 / chmod)"),
    ROOT("root", "仅 Root (su) 写入");

    companion object {
        fun fromIni(value: String?): WriteMode {
            return when (value?.trim()?.lowercase()) {
                "direct" -> DIRECT
                "root" -> ROOT
                else -> AUTO
            }
        }
    }
}

data class LedNodeProfile(
    val id: String,
    val name: String,
    val rgbNodePath: String,
    val rgbPrefix: String = "0xff",
    val brightnessNodePath: String,
    val brightnessMin: Int = 0x0a,
    val brightnessMax: Int = 0xff,
    val writeMode: WriteMode = WriteMode.AUTO
) {
    val normalizedRgbNodePath: String
        get() = LedFormatters.normalizeSysfsPath(rgbNodePath)

    val normalizedBrightnessNodePath: String
        get() = LedFormatters.normalizeSysfsPath(brightnessNodePath)

    val brightnessMinHex: String
        get() = LedFormatters.formatHexByte(brightnessMin)

    val brightnessMaxHex: String
        get() = LedFormatters.formatHexByte(brightnessMax)
}

data class IniConfigDocument(
    val activeProfileId: String,
    val profiles: List<LedNodeProfile>
) {
    val activeProfile: LedNodeProfile
        get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.first()
}

enum class NodeAccessStatus {
    WRITABLE_DIRECT,
    WRITABLE_ROOT,
    NEEDS_AUTHORIZATION,
    NODE_NOT_FOUND
}

data class ProfileProbeReport(
    val rgbNodeStatus: NodeAccessStatus,
    val brightnessNodeStatus: NodeAccessStatus,
    val rootAuthorized: Boolean
) {
    val overallStatus: NodeAccessStatus
        get() = when {
            rgbNodeStatus == NodeAccessStatus.WRITABLE_DIRECT &&
                brightnessNodeStatus == NodeAccessStatus.WRITABLE_DIRECT ->
                NodeAccessStatus.WRITABLE_DIRECT

            (rgbNodeStatus == NodeAccessStatus.WRITABLE_ROOT || rgbNodeStatus == NodeAccessStatus.WRITABLE_DIRECT) &&
                (brightnessNodeStatus == NodeAccessStatus.WRITABLE_ROOT || brightnessNodeStatus == NodeAccessStatus.WRITABLE_DIRECT) ->
                NodeAccessStatus.WRITABLE_ROOT

            rgbNodeStatus == NodeAccessStatus.NEEDS_AUTHORIZATION ||
                brightnessNodeStatus == NodeAccessStatus.NEEDS_AUTHORIZATION ->
                NodeAccessStatus.NEEDS_AUTHORIZATION

            else -> NodeAccessStatus.NODE_NOT_FOUND
        }
}

enum class WriteNodeType(val label: String) {
    RGB("RGB"),
    BRIGHTNESS("GCC")
}

enum class WriteChannel(val label: String) {
    DIRECT("Direct"),
    ROOT("Root"),
    PREVIEW_ONLY("Preview")
}

sealed interface WriteResult {
    val command: String

    data class Success(
        val channel: WriteChannel,
        override val command: String
    ) : WriteResult

    data class PermissionRequired(
        override val command: String,
        val reason: String
    ) : WriteResult

    data class NodeMissing(
        override val command: String,
        val path: String
    ) : WriteResult

    data class Error(
        override val command: String,
        val message: String
    ) : WriteResult
}

data class WriteLogEntry(
    val id: Long,
    val timestamp: String,
    val nodeType: WriteNodeType,
    val command: String,
    val channel: WriteChannel,
    val success: Boolean,
    val message: String
)

object LedFormatters {
    private val SAFE_PATH_REGEX = Regex("^/[a-zA-Z0-9._/\\-]+$")
    private val SAFE_HEX_PREFIX_REGEX = Regex("^0[xX][0-9a-fA-F]{1,4}$")

    fun normalizeSysfsPath(rawPath: String): String {
        val trimmed = rawPath.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("/")) trimmed else "/$trimmed"
    }

    fun isSafeSysfsPath(rawPath: String): Boolean {
        val normalized = normalizeSysfsPath(rawPath)
        return normalized.isNotEmpty() &&
            !normalized.contains("..") &&
            SAFE_PATH_REGEX.matches(normalized)
    }

    fun normalizeHexPrefix(rawPrefix: String): String {
        val trimmed = rawPrefix.trim().lowercase()
        return if (trimmed.startsWith("0x")) trimmed else "0x$trimmed"
    }

    fun isValidHexPrefix(rawPrefix: String): Boolean {
        val normalized = normalizeHexPrefix(rawPrefix)
        return SAFE_HEX_PREFIX_REGEX.matches(normalized)
    }

    fun formatHexByte(value: Int): String {
        val clamped = value.coerceIn(0, 255)
        return "0x%02x".format(clamped)
    }

    fun formatRgbHex6(r: Int, g: Int, b: Int): String {
        return "%02x%02x%02x".format(
            r.coerceIn(0, 255),
            g.coerceIn(0, 255),
            b.coerceIn(0, 255)
        )
    }

    fun formatRgbPayload(prefix: String, r: Int, g: Int, b: Int): String {
        val cleanPrefix = normalizeHexPrefix(prefix.ifBlank { "0xff" })
        return "$cleanPrefix 0x${formatRgbHex6(r, g, b)}"
    }

    fun formatBrightnessPayload(value: Int): String {
        return formatHexByte(value)
    }

    fun formatEchoCommand(payload: String, nodePath: String): String {
        return "echo $payload > ${normalizeSysfsPath(nodePath)}"
    }

    fun parseHexByte(raw: String): Int? {
        val cleaned = raw.trim()
            .removePrefix("0x")
            .removePrefix("0X")
            .removePrefix("#")
        if (cleaned.isEmpty() || cleaned.length > 2) return null
        return cleaned.toIntOrNull(16)?.takeIf { it in 0..255 }
    }

    fun parseHexRgb(raw: String): Triple<Int, Int, Int>? {
        val cleaned = raw.trim()
            .removePrefix("#")
            .removePrefix("0x")
            .removePrefix("0X")
        if (cleaned.length != 6) return null
        val r = cleaned.substring(0, 2).toIntOrNull(16) ?: return null
        val g = cleaned.substring(2, 4).toIntOrNull(16) ?: return null
        val b = cleaned.substring(4, 6).toIntOrNull(16) ?: return null
        return Triple(r, g, b)
    }

    fun brightnessToPercent(value: Int, minVal: Int = 0x0a, maxVal: Int = 0xff): Int {
        val safeMin = minVal.coerceIn(0, 254)
        val safeMax = maxVal.coerceIn(safeMin + 1, 255)
        val clamped = value.coerceIn(safeMin, safeMax)
        val ratio = (clamped - safeMin).toFloat() / (safeMax - safeMin).toFloat()
        return (10f + ratio * 90f).roundToInt().coerceIn(10, 100)
    }
}
