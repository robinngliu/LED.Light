package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ini.IniConfigParser
import com.example.data.ini.IniConfigRepository
import com.example.data.ini.IniParseResult
import com.example.data.model.IniConfigDocument
import com.example.data.model.LedFormatters
import com.example.data.model.LedNodeProfile
import com.example.data.model.NodeAccessStatus
import com.example.data.model.ProfileProbeReport
import com.example.data.model.WriteChannel
import com.example.data.model.WriteLogEntry
import com.example.data.model.WriteNodeType
import com.example.data.model.WriteResult
import com.example.data.pantone.PantoneCatalog
import com.example.data.pantone.PantoneMatch
import com.example.data.pantone.PantoneSwatch
import com.example.data.sysfs.SysfsLedWriter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

enum class StudioTab {
    CONTROL,
    INI_CONFIG
}

data class LedStudioUiState(
    val selectedTab: StudioTab = StudioTab.CONTROL,
    val r: Int = 0x00,
    val g: Int = 0xBF,
    val b: Int = 0x76,
    val brightness: Int = 0x29,
    val powerOn: Boolean = true,
    val matchedPantone: PantoneMatch = PantoneCatalog.findClosestMatch(0x00, 0xBF, 0x76),
    val iniDocument: IniConfigDocument = IniConfigParser.defaultDocument,
    val rawIniText: String = IniConfigParser.serialize(IniConfigParser.defaultDocument),
    val configFilePath: String = "",
    val iniFeedback: String? = null,
    val iniError: String? = null,
    val probeReport: ProfileProbeReport = ProfileProbeReport(
        rgbNodeStatus = NodeAccessStatus.NODE_NOT_FOUND,
        brightnessNodeStatus = NodeAccessStatus.NODE_NOT_FOUND,
        rootAuthorized = false
    ),
    val rootAuthorized: Boolean = false,
    val previewOnlyMode: Boolean = false,
    val showAuthDialog: Boolean = false,
    val isRequestingRoot: Boolean = false,
    val authDialogReason: String = "",
    val authStatusMessage: String? = null,
    val lastCommand: String = "echo 0xff 0x00bf76 > /sys/class/leds/aw20198_led/on",
    val lastWriteSuccess: Boolean? = null,
    val lastWriteSummary: String = "等待首次写入",
    val logs: List<WriteLogEntry> = emptyList()
) {
    val activeProfile: LedNodeProfile
        get() = iniDocument.activeProfile

    val brightnessPercent: Int
        get() = LedFormatters.brightnessToPercent(
            value = brightness,
            minVal = activeProfile.brightnessMin,
            maxVal = activeProfile.brightnessMax
        )

    val brightnessHexFormatted: String
        get() = LedFormatters.formatHexByte(brightness)

    val rgbHex6Upper: String
        get() = LedFormatters.formatRgbHex6(r, g, b).uppercase()

    val rgbCommandPreview: String
        get() {
            val payload = if (powerOn) {
                LedFormatters.formatRgbPayload(activeProfile.rgbPrefix, r, g, b)
            } else {
                LedFormatters.formatRgbPayload(activeProfile.rgbPrefix, 0, 0, 0)
            }
            return LedFormatters.formatEchoCommand(payload, activeProfile.normalizedRgbNodePath)
        }

    val brightnessCommandPreview: String
        get() = LedFormatters.formatEchoCommand(
            LedFormatters.formatBrightnessPayload(brightness),
            activeProfile.normalizedBrightnessNodePath
        )
}

class LedStudioViewModel(
    private val iniRepository: IniConfigRepository,
    private val sysfsWriter: SysfsLedWriter
) : ViewModel() {

    private val _uiState = MutableStateFlow(LedStudioUiState())
    val uiState: StateFlow<LedStudioUiState> = _uiState.asStateFlow()

    private val logIdGen = AtomicLong(1L)
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())

    private var rgbThrottleJob: Job? = null
    private var brightnessThrottleJob: Job? = null
    private var lastRgbDispatchMs = 0L
    private var lastBrightnessDispatchMs = 0L

    companion object {
        private const val THROTTLE_MS = 40L
        private const val MAX_LOGS = 120
    }

    init {
        viewModelScope.launch {
            val (doc, raw) = iniRepository.loadOrCreateDefault()
            val active = doc.activeProfile
            val clampedBrightness = _uiState.value.brightness.coerceIn(
                active.brightnessMin,
                active.brightnessMax
            )
            _uiState.update { state ->
                state.copy(
                    iniDocument = doc,
                    rawIniText = raw,
                    configFilePath = iniRepository.getConfigFilePath(),
                    brightness = clampedBrightness,
                    lastCommand = LedFormatters.formatEchoCommand(
                        LedFormatters.formatRgbPayload(active.rgbPrefix, state.r, state.g, state.b),
                        active.normalizedRgbNodePath
                    )
                )
            }
            recheckPermissions()
        }
    }

    fun selectTab(tab: StudioTab) {
        _uiState.update { it.copy(selectedTab = tab, iniFeedback = null, iniError = null) }
    }

    fun selectPantoneSwatch(swatch: PantoneSwatch) {
        updateRgb(swatch.r, swatch.g, swatch.b, immediate = true, turnOnIfOff = true)
    }

    fun updateRed(value: Int, immediate: Boolean) {
        val s = _uiState.value
        updateRgb(value.coerceIn(0, 255), s.g, s.b, immediate = immediate, turnOnIfOff = true)
    }

    fun updateGreen(value: Int, immediate: Boolean) {
        val s = _uiState.value
        updateRgb(s.r, value.coerceIn(0, 255), s.b, immediate = immediate, turnOnIfOff = true)
    }

    fun updateBlue(value: Int, immediate: Boolean) {
        val s = _uiState.value
        updateRgb(s.r, s.g, value.coerceIn(0, 255), immediate = immediate, turnOnIfOff = true)
    }

    fun applyHexRgbInput(rawHex: String): Boolean {
        val parsed = LedFormatters.parseHexRgb(rawHex) ?: return false
        updateRgb(parsed.first, parsed.second, parsed.third, immediate = true, turnOnIfOff = true)
        return true
    }

    fun updateRgb(
        r: Int,
        g: Int,
        b: Int,
        immediate: Boolean,
        turnOnIfOff: Boolean = false
    ) {
        val cr = r.coerceIn(0, 255)
        val cg = g.coerceIn(0, 255)
        val cb = b.coerceIn(0, 255)
        val matched = PantoneCatalog.findClosestMatch(cr, cg, cb)

        _uiState.update { state ->
            state.copy(
                r = cr,
                g = cg,
                b = cb,
                powerOn = if (turnOnIfOff) true else state.powerOn,
                matchedPantone = matched
            )
        }
        scheduleRgbWrite(immediate)
    }

    fun updateBrightness(value: Int, immediate: Boolean) {
        val profile = _uiState.value.activeProfile
        val clamped = value.coerceIn(profile.brightnessMin, profile.brightnessMax)
        _uiState.update { it.copy(brightness = clamped) }
        scheduleBrightnessWrite(immediate)
    }

    fun applyHexBrightnessInput(rawHex: String): Boolean {
        val parsed = LedFormatters.parseHexByte(rawHex) ?: return false
        val profile = _uiState.value.activeProfile
        val clamped = parsed.coerceIn(profile.brightnessMin, profile.brightnessMax)
        updateBrightness(clamped, immediate = true)
        return true
    }

    fun togglePower() {
        val newPower = !_uiState.value.powerOn
        _uiState.update { it.copy(powerOn = newPower) }
        viewModelScope.launch {
            if (newPower) {
                executeRgbWrite()
                executeBrightnessWrite()
            } else {
                executeRgbWrite()
            }
        }
    }

    fun resendCurrentValues() {
        viewModelScope.launch {
            executeRgbWrite()
            executeBrightnessWrite()
        }
    }

    private fun scheduleRgbWrite(immediate: Boolean) {
        rgbThrottleJob?.cancel()
        val now = System.currentTimeMillis()
        if (immediate || now - lastRgbDispatchMs >= THROTTLE_MS) {
            lastRgbDispatchMs = now
            rgbThrottleJob = viewModelScope.launch { executeRgbWrite() }
        } else {
            val wait = THROTTLE_MS - (now - lastRgbDispatchMs)
            rgbThrottleJob = viewModelScope.launch {
                delay(wait)
                lastRgbDispatchMs = System.currentTimeMillis()
                executeRgbWrite()
            }
        }
    }

    private fun scheduleBrightnessWrite(immediate: Boolean) {
        brightnessThrottleJob?.cancel()
        val now = System.currentTimeMillis()
        if (immediate || now - lastBrightnessDispatchMs >= THROTTLE_MS) {
            lastBrightnessDispatchMs = now
            brightnessThrottleJob = viewModelScope.launch { executeBrightnessWrite() }
        } else {
            val wait = THROTTLE_MS - (now - lastBrightnessDispatchMs)
            brightnessThrottleJob = viewModelScope.launch {
                delay(wait)
                lastBrightnessDispatchMs = System.currentTimeMillis()
                executeBrightnessWrite()
            }
        }
    }

    private suspend fun executeRgbWrite() {
        val state = _uiState.value
        val profile = state.activeProfile
        val payload = if (state.powerOn) {
            LedFormatters.formatRgbPayload(profile.rgbPrefix, state.r, state.g, state.b)
        } else {
            LedFormatters.formatRgbPayload(profile.rgbPrefix, 0, 0, 0)
        }
        val result = sysfsWriter.writeNode(
            nodePath = profile.normalizedRgbNodePath,
            payload = payload,
            writeMode = profile.writeMode,
            rootAuthorized = state.rootAuthorized
        )
        handleWriteResult(WriteNodeType.RGB, result)
    }

    private suspend fun executeBrightnessWrite() {
        val state = _uiState.value
        val profile = state.activeProfile
        val payload = LedFormatters.formatBrightnessPayload(state.brightness)
        val result = sysfsWriter.writeNode(
            nodePath = profile.normalizedBrightnessNodePath,
            payload = payload,
            writeMode = profile.writeMode,
            rootAuthorized = state.rootAuthorized
        )
        handleWriteResult(WriteNodeType.BRIGHTNESS, result)
    }

    private fun handleWriteResult(nodeType: WriteNodeType, result: WriteResult) {
        val timestamp = timeFormat.format(Date())
        when (result) {
            is WriteResult.Success -> {
                val entry = WriteLogEntry(
                    id = logIdGen.getAndIncrement(),
                    timestamp = timestamp,
                    nodeType = nodeType,
                    command = result.command,
                    channel = result.channel,
                    success = true,
                    message = "已实时写入 (${result.channel.label})"
                )
                _uiState.update { state ->
                    state.copy(
                        lastCommand = result.command,
                        lastWriteSuccess = true,
                        lastWriteSummary = "实时生效 · ${result.channel.label}",
                        logs = (listOf(entry) + state.logs).take(MAX_LOGS)
                    )
                }
            }

            is WriteResult.PermissionRequired -> {
                val entry = WriteLogEntry(
                    id = logIdGen.getAndIncrement(),
                    timestamp = timestamp,
                    nodeType = nodeType,
                    command = result.command,
                    channel = WriteChannel.PREVIEW_ONLY,
                    success = false,
                    message = result.reason
                )
                _uiState.update { state ->
                    state.copy(
                        lastCommand = result.command,
                        lastWriteSuccess = false,
                        lastWriteSummary = "需要系统节点写入授权",
                        showAuthDialog = if (!state.previewOnlyMode) true else state.showAuthDialog,
                        authDialogReason = result.reason,
                        logs = (listOf(entry) + state.logs).take(MAX_LOGS)
                    )
                }
            }

            is WriteResult.NodeMissing -> {
                val entry = WriteLogEntry(
                    id = logIdGen.getAndIncrement(),
                    timestamp = timestamp,
                    nodeType = nodeType,
                    command = result.command,
                    channel = WriteChannel.PREVIEW_ONLY,
                    success = false,
                    message = "未找到节点 ${result.path}（预览模式）"
                )
                _uiState.update { state ->
                    state.copy(
                        lastCommand = result.command,
                        lastWriteSuccess = false,
                        lastWriteSummary = "节点未连接 · 预览模式",
                        logs = (listOf(entry) + state.logs).take(MAX_LOGS)
                    )
                }
            }

            is WriteResult.Error -> {
                val entry = WriteLogEntry(
                    id = logIdGen.getAndIncrement(),
                    timestamp = timestamp,
                    nodeType = nodeType,
                    command = result.command,
                    channel = WriteChannel.PREVIEW_ONLY,
                    success = false,
                    message = result.message
                )
                _uiState.update { state ->
                    state.copy(
                        lastCommand = result.command,
                        lastWriteSuccess = false,
                        lastWriteSummary = result.message,
                        logs = (listOf(entry) + state.logs).take(MAX_LOGS)
                    )
                }
            }
        }
    }

    // --- Authorization Prompt Flows ---

    fun openAuthorizationDialog() {
        val profile = _uiState.value.activeProfile
        val defaultReason = "写入 ${profile.normalizedRgbNodePath} 与 ${profile.normalizedBrightnessNodePath} 需要系统写权限。"
        _uiState.update {
            it.copy(
                showAuthDialog = true,
                authDialogReason = it.authDialogReason.ifBlank { defaultReason },
                authStatusMessage = null
            )
        }
    }

    fun dismissAuthorizationToPreviewMode() {
        _uiState.update {
            it.copy(
                showAuthDialog = false,
                previewOnlyMode = true,
                authStatusMessage = null
            )
        }
    }

    fun requestRootAuthorization() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRequestingRoot = true, authStatusMessage = null) }
            val (granted, message) = sysfsWriter.requestRootAuthorization()
            if (granted) {
                val report = sysfsWriter.probeProfile(_uiState.value.activeProfile, rootAuthorized = true)
                _uiState.update {
                    it.copy(
                        rootAuthorized = true,
                        previewOnlyMode = false,
                        isRequestingRoot = false,
                        showAuthDialog = false,
                        probeReport = report,
                        authStatusMessage = message
                    )
                }
                resendCurrentValues()
            } else {
                _uiState.update {
                    it.copy(
                        rootAuthorized = false,
                        isRequestingRoot = false,
                        authStatusMessage = message
                    )
                }
            }
        }
    }

    fun recheckPermissions() {
        viewModelScope.launch {
            val state = _uiState.value
            val report = sysfsWriter.probeProfile(state.activeProfile, state.rootAuthorized)
            val needsPrompt = report.overallStatus == NodeAccessStatus.NEEDS_AUTHORIZATION
            val statusText = when (report.overallStatus) {
                NodeAccessStatus.WRITABLE_DIRECT -> "直接写入就绪"
                NodeAccessStatus.WRITABLE_ROOT -> "Root 写入就绪"
                NodeAccessStatus.NEEDS_AUTHORIZATION -> "需要写入授权"
                NodeAccessStatus.NODE_NOT_FOUND -> "节点未连接 · 预览模式"
            }
            _uiState.update {
                it.copy(
                    probeReport = report,
                    lastWriteSummary = statusText,
                    showAuthDialog = if (it.showAuthDialog && !needsPrompt) false else it.showAuthDialog,
                    authStatusMessage = if (!needsPrompt && report.overallStatus != NodeAccessStatus.NODE_NOT_FOUND) {
                        "已检测到节点可写权限"
                    } else {
                        it.authStatusMessage
                    }
                )
            }
            if (report.overallStatus == NodeAccessStatus.WRITABLE_DIRECT ||
                report.overallStatus == NodeAccessStatus.WRITABLE_ROOT
            ) {
                resendCurrentValues()
            }
        }
    }

    fun getAdbChmodCommand(): String = sysfsWriter.buildAdbChmodCommand(_uiState.value.activeProfile)

    // --- INI Config Management ---

    fun selectProfile(profileId: String) {
        viewModelScope.launch {
            val currentDoc = _uiState.value.iniDocument
            if (currentDoc.profiles.none { it.id == profileId }) return@launch
            val updatedDoc = currentDoc.copy(activeProfileId = profileId)
            val serialized = iniRepository.saveDocument(updatedDoc)
            applyUpdatedDocument(updatedDoc, serialized, feedback = "已切换节点方案 [$profileId]")
        }
    }

    fun saveEditedProfile(profile: LedNodeProfile) {
        viewModelScope.launch {
            if (profile.rgbNodePath.isBlank() || profile.brightnessNodePath.isBlank()) {
                _uiState.update { it.copy(iniError = "RGB 节点路径与亮度节点路径不能为空", iniFeedback = null) }
                return@launch
            }
            if (!LedFormatters.isSafeSysfsPath(profile.rgbNodePath) ||
                !LedFormatters.isSafeSysfsPath(profile.brightnessNodePath)
            ) {
                _uiState.update { it.copy(iniError = "节点路径包含非法字符，请检查后重试", iniFeedback = null) }
                return@launch
            }
            if (!LedFormatters.isValidHexPrefix(profile.rgbPrefix)) {
                _uiState.update { it.copy(iniError = "RGB 前缀必须是合法十六进制（如 0xff）", iniFeedback = null) }
                return@launch
            }
            if (profile.brightnessMin >= profile.brightnessMax) {
                _uiState.update { it.copy(iniError = "亮度下限必须小于亮度上限", iniFeedback = null) }
                return@launch
            }

            val currentDoc = _uiState.value.iniDocument
            val exists = currentDoc.profiles.any { it.id == profile.id }
            val updatedProfiles = if (exists) {
                currentDoc.profiles.map { if (it.id == profile.id) profile else it }
            } else {
                currentDoc.profiles + profile
            }
            val updatedDoc = IniConfigDocument(
                activeProfileId = profile.id,
                profiles = updatedProfiles
            )
            val serialized = iniRepository.saveDocument(updatedDoc)
            applyUpdatedDocument(updatedDoc, serialized, feedback = "已保存到 led_nodes.ini 并生效")
        }
    }

    fun deleteActiveProfile() {
        viewModelScope.launch {
            val currentDoc = _uiState.value.iniDocument
            if (currentDoc.profiles.size <= 1) {
                _uiState.update { it.copy(iniError = "至少保留一个节点配置方案", iniFeedback = null) }
                return@launch
            }
            val remaining = currentDoc.profiles.filterNot { it.id == currentDoc.activeProfileId }
            val updatedDoc = IniConfigDocument(
                activeProfileId = remaining.first().id,
                profiles = remaining
            )
            val serialized = iniRepository.saveDocument(updatedDoc)
            applyUpdatedDocument(updatedDoc, serialized, feedback = "已删除方案并切换至 [${updatedDoc.activeProfileId}]")
        }
    }

    fun saveRawIniText(rawText: String) {
        viewModelScope.launch {
            when (val result = iniRepository.saveRawIniText(rawText)) {
                is IniParseResult.Success -> {
                    val serialized = IniConfigParser.serialize(result.document)
                    applyUpdatedDocument(result.document, serialized, feedback = "INI 源码校验通过并已生效")
                }
                is IniParseResult.Failure -> {
                    _uiState.update { it.copy(iniError = result.errorMessage, iniFeedback = null) }
                }
            }
        }
    }

    fun importIniFromUri(uri: Uri) {
        viewModelScope.launch {
            when (val result = iniRepository.importFromUri(uri)) {
                is IniParseResult.Success -> {
                    val serialized = IniConfigParser.serialize(result.document)
                    applyUpdatedDocument(
                        result.document,
                        serialized,
                        feedback = "成功导入 INI（共 ${result.document.profiles.size} 个方案）"
                    )
                }
                is IniParseResult.Failure -> {
                    _uiState.update { it.copy(iniError = "导入失败：${result.errorMessage}", iniFeedback = null) }
                }
            }
        }
    }

    fun exportIniToUri(uri: Uri) {
        viewModelScope.launch {
            val raw = _uiState.value.rawIniText
            val result = iniRepository.exportToUri(uri, raw)
            _uiState.update {
                if (result.isSuccess) {
                    it.copy(iniFeedback = "已成功导出 led_nodes.ini", iniError = null)
                } else {
                    it.copy(iniError = "导出失败：${result.exceptionOrNull()?.message}", iniFeedback = null)
                }
            }
        }
    }

    fun resetIniToDefault() {
        viewModelScope.launch {
            val (doc, raw) = iniRepository.resetToDefault()
            applyUpdatedDocument(doc, raw, feedback = "已恢复默认 AW20198 节点配置")
        }
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
    }

    fun clearIniBanner() {
        _uiState.update { it.copy(iniFeedback = null, iniError = null) }
    }

    private suspend fun applyUpdatedDocument(
        doc: IniConfigDocument,
        serialized: String,
        feedback: String
    ) {
        val active = doc.activeProfile
        val clampedBrightness = _uiState.value.brightness.coerceIn(
            active.brightnessMin,
            active.brightnessMax
        )
        _uiState.update { state ->
            state.copy(
                iniDocument = doc,
                rawIniText = serialized,
                brightness = clampedBrightness,
                iniFeedback = feedback,
                iniError = null,
                previewOnlyMode = false
            )
        }
        recheckPermissions()
    }

    class Factory(
        private val iniRepository: IniConfigRepository,
        private val sysfsWriter: SysfsLedWriter
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LedStudioViewModel(iniRepository, sysfsWriter) as T
        }
    }
}
