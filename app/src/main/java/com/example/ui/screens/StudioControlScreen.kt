package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.model.NodeAccessStatus
import com.example.data.pantone.PantoneSwatch
import com.example.ui.LedStudioUiState
import com.example.ui.components.BrightnessControlCard
import com.example.ui.components.PantoneCatalogBottomSheet
import com.example.ui.components.PantonePreviewCard
import com.example.ui.components.PantoneQuickSwatchStrip
import com.example.ui.components.RgbControlCard
import com.example.ui.components.WriteLogBottomSheet
import com.example.ui.theme.LumaMonoStyles
import com.example.ui.theme.LumaSysTheme

@Composable
fun StudioControlScreen(
    state: LedStudioUiState,
    onSelectPantoneSwatch: (PantoneSwatch) -> Unit,
    onRedChange: (Int, Boolean) -> Unit,
    onGreenChange: (Int, Boolean) -> Unit,
    onBlueChange: (Int, Boolean) -> Unit,
    onHexRgbApply: (String) -> Boolean,
    onBrightnessChange: (Int, Boolean) -> Unit,
    onHexBrightnessApply: (String) -> Boolean,
    onTogglePower: () -> Unit,
    onOpenAuthDialog: () -> Unit,
    onResendNow: () -> Unit,
    onClearLogs: () -> Unit,
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPantoneCatalog by remember { mutableStateOf(false) }
    var showLogsSheet by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWide = maxWidth >= 720.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    PantonePreviewCard(
                        r = state.r,
                        g = state.g,
                        b = state.b,
                        brightnessHex = state.brightnessHexFormatted,
                        brightnessPercent = state.brightnessPercent,
                        powerOn = state.powerOn,
                        matchedPantone = state.matchedPantone,
                        profileName = state.activeProfile.name,
                        nodeStatus = state.probeReport.overallStatus,
                        onTogglePower = onTogglePower,
                        onStatusClick = onOpenAuthDialog,
                        onCopyHex = { onCopyText("#${state.rgbHex6Upper}", "色码") }
                    )

                    PantoneQuickSwatchStrip(
                        currentR = state.r,
                        currentG = state.g,
                        currentB = state.b,
                        onSelectSwatch = onSelectPantoneSwatch,
                        onOpenFullCatalog = { showPantoneCatalog = true }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    RgbControlCard(
                        r = state.r,
                        g = state.g,
                        b = state.b,
                        onRedChange = onRedChange,
                        onGreenChange = onGreenChange,
                        onBlueChange = onBlueChange,
                        onHexApply = onHexRgbApply
                    )

                    BrightnessControlCard(
                        brightness = state.brightness,
                        minBrightness = state.activeProfile.brightnessMin,
                        maxBrightness = state.activeProfile.brightnessMax,
                        brightnessPercent = state.brightnessPercent,
                        onBrightnessChange = onBrightnessChange,
                        onHexApply = onHexBrightnessApply
                    )

                    MinimalCommandStatusPill(
                        command = state.lastCommand,
                        summary = state.lastWriteSummary,
                        nodeStatus = state.probeReport.overallStatus,
                        lastSuccess = state.lastWriteSuccess,
                        onClick = { showLogsSheet = true }
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 560.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PantonePreviewCard(
                        r = state.r,
                        g = state.g,
                        b = state.b,
                        brightnessHex = state.brightnessHexFormatted,
                        brightnessPercent = state.brightnessPercent,
                        powerOn = state.powerOn,
                        matchedPantone = state.matchedPantone,
                        profileName = state.activeProfile.name,
                        nodeStatus = state.probeReport.overallStatus,
                        onTogglePower = onTogglePower,
                        onStatusClick = onOpenAuthDialog,
                        onCopyHex = { onCopyText("#${state.rgbHex6Upper}", "色码") }
                    )

                    PantoneQuickSwatchStrip(
                        currentR = state.r,
                        currentG = state.g,
                        currentB = state.b,
                        onSelectSwatch = onSelectPantoneSwatch,
                        onOpenFullCatalog = { showPantoneCatalog = true }
                    )

                    RgbControlCard(
                        r = state.r,
                        g = state.g,
                        b = state.b,
                        onRedChange = onRedChange,
                        onGreenChange = onGreenChange,
                        onBlueChange = onBlueChange,
                        onHexApply = onHexRgbApply
                    )

                    BrightnessControlCard(
                        brightness = state.brightness,
                        minBrightness = state.activeProfile.brightnessMin,
                        maxBrightness = state.activeProfile.brightnessMax,
                        brightnessPercent = state.brightnessPercent,
                        onBrightnessChange = onBrightnessChange,
                        onHexApply = onHexBrightnessApply
                    )

                    MinimalCommandStatusPill(
                        command = state.lastCommand,
                        summary = state.lastWriteSummary,
                        nodeStatus = state.probeReport.overallStatus,
                        lastSuccess = state.lastWriteSuccess,
                        onClick = { showLogsSheet = true }
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }

    if (showPantoneCatalog) {
        PantoneCatalogBottomSheet(
            currentR = state.r,
            currentG = state.g,
            currentB = state.b,
            onSelectSwatch = onSelectPantoneSwatch,
            onDismiss = { showPantoneCatalog = false }
        )
    }

    if (showLogsSheet) {
        WriteLogBottomSheet(
            rgbCommand = state.rgbCommandPreview,
            brightnessCommand = state.brightnessCommandPreview,
            logs = state.logs,
            onCopyCommand = { cmd -> onCopyText(cmd, "写入指令") },
            onResendNow = onResendNow,
            onClearLogs = onClearLogs,
            onOpenAuthDialog = {
                showLogsSheet = false
                onOpenAuthDialog()
            },
            onDismiss = { showLogsSheet = false }
        )
    }
}

@Composable
private fun MinimalCommandStatusPill(
    command: String,
    summary: String,
    nodeStatus: NodeAccessStatus,
    lastSuccess: Boolean?,
    onClick: () -> Unit
) {
    val ext = LumaSysTheme.extendedColors
    val indicatorColor = when {
        lastSuccess == true -> ext.statusReady
        nodeStatus == NodeAccessStatus.NEEDS_AUTHORIZATION -> ext.statusWarning
        nodeStatus == NodeAccessStatus.WRITABLE_DIRECT || nodeStatus == NodeAccessStatus.WRITABLE_ROOT -> ext.statusReady
        else -> ext.statusNeutral
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("command_status_pill"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(indicatorColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = command,
                    style = LumaMonoStyles.codeSmall,
                    color = ext.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.Terminal,
                contentDescription = stringResource(R.string.cd_open_logs),
                tint = ext.mutedText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
