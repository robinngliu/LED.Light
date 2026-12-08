package com.example.data.sysfs

import com.example.data.model.LedFormatters
import com.example.data.model.LedNodeProfile
import com.example.data.model.NodeAccessStatus
import com.example.data.model.ProfileProbeReport
import com.example.data.model.WriteChannel
import com.example.data.model.WriteMode
import com.example.data.model.WriteResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class SysfsLedWriter {

    suspend fun probeProfile(
        profile: LedNodeProfile,
        rootAuthorized: Boolean
    ): ProfileProbeReport = withContext(Dispatchers.IO) {
        val rgbStatus = probeSingleNode(profile.normalizedRgbNodePath, profile.writeMode, rootAuthorized)
        val brightnessStatus = probeSingleNode(
            profile.normalizedBrightnessNodePath,
            profile.writeMode,
            rootAuthorized
        )
        ProfileProbeReport(
            rgbNodeStatus = rgbStatus,
            brightnessNodeStatus = brightnessStatus,
            rootAuthorized = rootAuthorized
        )
    }

    private fun probeSingleNode(
        normalizedPath: String,
        writeMode: WriteMode,
        rootAuthorized: Boolean
    ): NodeAccessStatus {
        if (!LedFormatters.isSafeSysfsPath(normalizedPath)) {
            return NodeAccessStatus.NODE_NOT_FOUND
        }

        val file = File(normalizedPath)
        if (writeMode != WriteMode.ROOT && file.exists() && file.canWrite()) {
            return NodeAccessStatus.WRITABLE_DIRECT
        }

        if (rootAuthorized && writeMode != WriteMode.DIRECT) {
            val existsViaRoot = runSuCommand("test -e '$normalizedPath'").first
            return if (existsViaRoot) {
                NodeAccessStatus.WRITABLE_ROOT
            } else {
                NodeAccessStatus.NODE_NOT_FOUND
            }
        }

        if (file.exists()) {
            return NodeAccessStatus.NEEDS_AUTHORIZATION
        }

        // In Android SELinux environments, File.exists() on /sys/class/leds/... can return false
        // when the parent directory is restricted. Check parent directory existence to distinguish.
        val parentDir = file.parentFile
        if (parentDir != null && parentDir.exists() && !parentDir.canRead()) {
            return NodeAccessStatus.NEEDS_AUTHORIZATION
        }
        return NodeAccessStatus.NODE_NOT_FOUND
    }

    suspend fun requestRootAuthorization(): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val (ok, output) = runSuCommand("id")
        if (ok && output.contains("uid=0")) {
            true to "Root (su) 授权成功，已启用实时节点写入"
        } else {
            false to "未获得 Root 权限（设备未 Root 或已拒绝授权）"
        }
    }

    suspend fun writeNode(
        nodePath: String,
        payload: String,
        writeMode: WriteMode,
        rootAuthorized: Boolean
    ): WriteResult = withContext(Dispatchers.IO) {
        val normalizedPath = LedFormatters.normalizeSysfsPath(nodePath)
        val command = LedFormatters.formatEchoCommand(payload, normalizedPath)

        if (!LedFormatters.isSafeSysfsPath(normalizedPath)) {
            return@withContext WriteResult.Error(command, "节点路径格式不安全：$normalizedPath")
        }

        val file = File(normalizedPath)

        if (writeMode == WriteMode.DIRECT || writeMode == WriteMode.AUTO) {
            if (file.exists()) {
                if (file.canWrite()) {
                    val directError = tryDirectWrite(file, payload)
                    if (directError == null) {
                        return@withContext WriteResult.Success(WriteChannel.DIRECT, command)
                    }
                    if (writeMode == WriteMode.DIRECT) {
                        return@withContext WriteResult.PermissionRequired(
                            command = command,
                            reason = "直接写入失败：$directError"
                        )
                    }
                } else if (writeMode == WriteMode.DIRECT) {
                    return@withContext WriteResult.PermissionRequired(
                        command = command,
                        reason = "当前应用无 $normalizedPath 的写入权限"
                    )
                }
            } else if (writeMode == WriteMode.DIRECT) {
                return@withContext WriteResult.NodeMissing(command, normalizedPath)
            }
        }

        // AUTO fallback or explicit ROOT mode
        if (!rootAuthorized) {
            return@withContext if (file.exists() || writeMode == WriteMode.ROOT) {
                WriteResult.PermissionRequired(
                    command = command,
                    reason = "写入 $normalizedPath 需要 Root 或 chmod 放权"
                )
            } else {
                WriteResult.NodeMissing(command, normalizedPath)
            }
        }

        val safeCmd = "echo '$payload' > '$normalizedPath'"
        val (ok, output) = runSuCommand(safeCmd)
        if (ok) {
            WriteResult.Success(WriteChannel.ROOT, command)
        } else {
            val lower = output.lowercase()
            when {
                lower.contains("no such file") || lower.contains("not found") ->
                    WriteResult.NodeMissing(command, normalizedPath)
                lower.contains("permission denied") || lower.contains("operation not permitted") ->
                    WriteResult.PermissionRequired(command, "Root 写入被拒绝：$output")
                else ->
                    WriteResult.Error(command, output.ifBlank { "Root 写入失败" })
            }
        }
    }

    fun buildAdbChmodCommand(profile: LedNodeProfile): String {
        return "adb shell chmod 666 ${profile.normalizedRgbNodePath} ${profile.normalizedBrightnessNodePath}"
    }

    private fun tryDirectWrite(file: File, payload: String): String? {
        return try {
            FileOutputStream(file).use { stream ->
                stream.write("$payload\n".toByteArray(Charsets.UTF_8))
                stream.flush()
            }
            null
        } catch (e: Exception) {
            e.message ?: e.javaClass.simpleName
        }
    }

    private fun runSuCommand(shellCommand: String): Pair<Boolean, String> {
        return try {
            val process = ProcessBuilder("su", "-c", shellCommand)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText().trim() }
            val exitCode = process.waitFor()
            (exitCode == 0) to output
        } catch (e: Exception) {
            false to (e.message ?: "无法调用 su")
        }
    }
}
