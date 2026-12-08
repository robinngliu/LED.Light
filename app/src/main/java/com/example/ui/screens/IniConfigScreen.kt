package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LedFormatters
import com.example.data.model.LedNodeProfile
import com.example.data.model.NodeAccessStatus
import com.example.data.model.WriteMode
import com.example.ui.LedStudioUiState
import com.example.ui.theme.LumaMonoStyles
import com.example.ui.theme.LumaSysTheme

private enum class IniEditorMode { FORM, RAW }

@Composable
fun IniConfigScreen(
    state: LedStudioUiState,
    onSelectProfile: (String) -> Unit,
    onSaveProfileForm: (LedNodeProfile) -> Unit,
    onDeleteActiveProfile: () -> Unit,
    onSaveRawIni: (String) -> Unit,
    onImportIniClick: () -> Unit,
    onExportIniClick: () -> Unit,
    onResetDefault: () -> Unit,
    onCheckPermission: () -> Unit,
    onOpenAuthDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LumaSysTheme.extendedColors
    val active = state.activeProfile

    var editorMode by remember { mutableStateOf(IniEditorMode.FORM) }
    var showNewProfileDialog by remember { mutableStateOf(false) }

    // Form state synced with active profile
    var nameInput by remember(active.id, state.rawIniText) { mutableStateOf(active.name) }
    var rgbNodeInput by remember(active.id, state.rawIniText) { mutableStateOf(active.rgbNodePath) }
    var rgbPrefixInput by remember(active.id, state.rawIniText) { mutableStateOf(active.rgbPrefix) }
    var brightnessNodeInput by remember(active.id, state.rawIniText) { mutableStateOf(active.brightnessNodePath) }
    var minHexInput by remember(active.id, state.rawIniText) { mutableStateOf(active.brightnessMinHex) }
    var maxHexInput by remember(active.id, state.rawIniText) { mutableStateOf(active.brightnessMaxHex) }
    var writeModeInput by remember(active.id, state.rawIniText) { mutableStateOf(active.writeMode) }

    var rawEditorText by remember { mutableStateOf(state.rawIniText) }
    LaunchedEffect(state.rawIniText) {
        rawEditorText = state.rawIniText
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header & Import/Export Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "INI 节点配置",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "通过 led_nodes.ini 管理 sysfs 写入节点",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onImportIniClick,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("import_ini_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_import_ini), style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onExportIniClick,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("export_ini_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_export_ini), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Feedback or Validation Error Banner
            if (!state.iniError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.statusError.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ext.statusError.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = state.iniError,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.statusError,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            } else if (!state.iniFeedback.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.statusReady.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ext.statusReady.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = state.iniFeedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.statusReady,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // Profile Selector Strip
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                items(state.iniDocument.profiles, key = { it.id }) { profile ->
                    val selected = profile.id == active.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectProfile(profile.id) },
                        label = {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("profile_chip_${profile.id}")
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { showNewProfileDialog = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.action_new_profile),
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier.testTag("new_profile_button")
                    )
                }
            }

            // Form / Raw INI Segmented Toggle
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = editorMode == IniEditorMode.FORM,
                    onClick = { editorMode = IniEditorMode.FORM },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("mode_form_button")
                ) {
                    Text(stringResource(R.string.view_mode_form))
                }
                SegmentedButton(
                    selected = editorMode == IniEditorMode.RAW,
                    onClick = { editorMode = IniEditorMode.RAW },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("mode_raw_button")
                ) {
                    Text(stringResource(R.string.view_mode_raw))
                }
            }

            if (editorMode == IniEditorMode.FORM) {
                // Node Permission Probe Summary Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorderSubtle)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "节点权限状态",
                                style = MaterialTheme.typography.titleMedium
                            )
                            TextButton(
                                onClick = onOpenAuthDialog,
                                modifier = Modifier.testTag("ini_open_auth_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("授权向导")
                            }
                        }

                        NodeStatusBadgeRow(
                            label = "RGB 节点",
                            path = active.normalizedRgbNodePath,
                            status = state.probeReport.rgbNodeStatus
                        )
                        NodeStatusBadgeRow(
                            label = "亮度节点",
                            path = active.normalizedBrightnessNodePath,
                            status = state.probeReport.brightnessNodeStatus
                        )
                    }
                }

                // Editable Form Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorderSubtle)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "方案参数 [${active.id}]",
                                style = LumaMonoStyles.valueMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (state.iniDocument.profiles.size > 1) {
                                IconButton(
                                    onClick = onDeleteActiveProfile,
                                    modifier = Modifier.testTag("delete_profile_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "删除方案",
                                        tint = ext.statusError
                                    )
                                }
                            }
                        }

                        IniTextField(
                            label = "方案名称 (name)",
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            testTag = "ini_name_input"
                        )
                        IniTextField(
                            label = "RGB 节点路径 (rgb_node)",
                            value = rgbNodeInput,
                            onValueChange = { rgbNodeInput = it },
                            monospace = true,
                            testTag = "ini_rgb_node_input"
                        )
                        IniTextField(
                            label = "RGB 指令首参数 (rgb_prefix)",
                            value = rgbPrefixInput,
                            onValueChange = { rgbPrefixInput = it },
                            monospace = true,
                            testTag = "ini_rgb_prefix_input"
                        )
                        IniTextField(
                            label = "亮度节点路径 (brightness_node)",
                            value = brightnessNodeInput,
                            onValueChange = { brightnessNodeInput = it },
                            monospace = true,
                            testTag = "ini_brightness_node_input"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IniTextField(
                                label = "最小亮度 (min_hex)",
                                value = minHexInput,
                                onValueChange = { minHexInput = it },
                                monospace = true,
                                testTag = "ini_min_hex_input",
                                modifier = Modifier.weight(1f)
                            )
                            IniTextField(
                                label = "最大亮度 (max_hex)",
                                value = maxHexInput,
                                onValueChange = { maxHexInput = it },
                                monospace = true,
                                testTag = "ini_max_hex_input",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "写入方式 (write_mode)",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.mutedText
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WriteMode.entries.forEach { mode ->
                                    val selected = mode == writeModeInput
                                    FilterChip(
                                        selected = selected,
                                        onClick = { writeModeInput = mode },
                                        label = { Text(mode.iniValue.uppercase()) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val parsedMin = LedFormatters.parseHexByte(minHexInput) ?: active.brightnessMin
                                    val parsedMax = LedFormatters.parseHexByte(maxHexInput) ?: active.brightnessMax
                                    onSaveProfileForm(
                                        active.copy(
                                            name = nameInput.trim().ifBlank { active.id },
                                            rgbNodePath = rgbNodeInput.trim(),
                                            rgbPrefix = rgbPrefixInput.trim().ifBlank { "0xff" },
                                            brightnessNodePath = brightnessNodeInput.trim(),
                                            brightnessMin = parsedMin,
                                            brightnessMax = parsedMax,
                                            writeMode = writeModeInput
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("save_ini_form_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("保存并生效")
                            }
                            OutlinedButton(
                                onClick = onCheckPermission,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ext.cardBorder),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("check_permission_button")
                            ) {
                                Text("检测权限")
                            }
                        }
                    }
                }
            } else {
                // Raw INI Text Editor Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorderSubtle)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "led_nodes.ini 原文编辑",
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedTextField(
                            value = rawEditorText,
                            onValueChange = { rawEditorText = it },
                            textStyle = LumaMonoStyles.codeSmall.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            minLines = 12,
                            maxLines = 20,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ext.inputBackground,
                                unfocusedContainerColor = ext.inputBackground,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = ext.cardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("raw_ini_editor")
                        )

                        Button(
                            onClick = { onSaveRawIni(rawEditorText) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_raw_ini_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("校验并保存 INI")
                        }
                    }
                }
            }

            // Local INI File Path & Reset Footer
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "本地 INI 文件位置",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.mutedText
                        )
                        Text(
                            text = state.configFilePath.ifBlank { "led_nodes.ini" },
                            style = LumaMonoStyles.codeSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = onResetDefault,
                        modifier = Modifier.testTag("reset_default_ini_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_reset_default))
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showNewProfileDialog) {
        NewProfileDialog(
            onDismiss = { showNewProfileDialog = false },
            onCreate = { id, name, rgbNode, brightnessNode ->
                showNewProfileDialog = false
                onSaveProfileForm(
                    LedNodeProfile(
                        id = id,
                        name = name,
                        rgbNodePath = rgbNode,
                        rgbPrefix = "0xff",
                        brightnessNodePath = brightnessNode,
                        brightnessMin = 0x0a,
                        brightnessMax = 0xff,
                        writeMode = WriteMode.AUTO
                    )
                )
            }
        )
    }
}

@Composable
private fun NodeStatusBadgeRow(
    label: String,
    path: String,
    status: NodeAccessStatus
) {
    val ext = LumaSysTheme.extendedColors
    val (color, statusLabel) = when (status) {
        NodeAccessStatus.WRITABLE_DIRECT -> ext.statusReady to "直接可写"
        NodeAccessStatus.WRITABLE_ROOT -> ext.statusReady to "Root 可写"
        NodeAccessStatus.NEEDS_AUTHORIZATION -> ext.statusWarning to "需授权"
        NodeAccessStatus.NODE_NOT_FOUND -> ext.statusNeutral to "未找到"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = ext.mutedText
            )
            Text(
                text = path,
                style = LumaMonoStyles.codeSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = color.copy(alpha = 0.16f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = color
                )
            }
        }
    }
}

@Composable
private fun IniTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    monospace: Boolean = false
) {
    val ext = LumaSysTheme.extendedColors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        singleLine = true,
        textStyle = if (monospace) {
            LumaMonoStyles.codeSmall.copy(color = MaterialTheme.colorScheme.onSurface)
        } else {
            MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface)
        },
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ext.inputBackground,
            unfocusedContainerColor = ext.inputBackground,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = ext.cardBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun NewProfileDialog(
    onDismiss: () -> Unit,
    onCreate: (id: String, name: String, rgbNode: String, brightnessNode: String) -> Unit
) {
    var id by remember { mutableStateOf("custom_led") }
    var name by remember { mutableStateOf("自定义 LED 节点") }
    var rgbNode by remember { mutableStateOf("/sys/class/leds/aw20198_led/on") }
    var brightnessNode by remember { mutableStateOf("/sys/class/leds/aw20198_led/gcc") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("新建 INI 节点方案") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IniTextField(
                    label = "方案标识 (英文/下划线)",
                    value = id,
                    onValueChange = { id = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' } },
                    monospace = true,
                    testTag = "new_profile_id_input"
                )
                IniTextField(
                    label = "显示名称",
                    value = name,
                    onValueChange = { name = it },
                    testTag = "new_profile_name_input"
                )
                IniTextField(
                    label = "RGB 节点路径",
                    value = rgbNode,
                    onValueChange = { rgbNode = it },
                    monospace = true,
                    testTag = "new_profile_rgb_input"
                )
                IniTextField(
                    label = "亮度节点路径",
                    value = brightnessNode,
                    onValueChange = { brightnessNode = it },
                    monospace = true,
                    testTag = "new_profile_brightness_input"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanId = id.trim().ifBlank { "led_profile_${System.currentTimeMillis() % 1000}" }
                    onCreate(cleanId, name.trim().ifBlank { cleanId }, rgbNode.trim(), brightnessNode.trim())
                },
                modifier = Modifier.testTag("confirm_new_profile_button")
            ) {
                Text("创建")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
