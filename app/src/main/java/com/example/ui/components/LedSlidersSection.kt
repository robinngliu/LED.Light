package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LedFormatters
import com.example.ui.theme.LumaMonoStyles
import com.example.ui.theme.LumaSysTheme
import kotlin.math.roundToInt

@Composable
fun RgbControlCard(
    r: Int,
    g: Int,
    b: Int,
    onRedChange: (Int, Boolean) -> Unit,
    onGreenChange: (Int, Boolean) -> Unit,
    onBlueChange: (Int, Boolean) -> Unit,
    onHexApply: (String) -> Boolean,
    modifier: Modifier = Modifier
) {
    val ext = LumaSysTheme.extendedColors
    val focusManager = LocalFocusManager.current
    var hexText by remember { mutableStateOf(LedFormatters.formatRgbHex6(r, g, b).uppercase()) }
    var hexFocused by remember { mutableStateOf(false) }

    LaunchedEffect(r, g, b, hexFocused) {
        if (!hexFocused) {
            hexText = LedFormatters.formatRgbHex6(r, g, b).uppercase()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rgb_control_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header + Direct #RRGGBB Input
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.section_rgb_control),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "0 – 255 实时写入",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }

                // Compact HEX Pill Input
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.inputBackground,
                    border = BorderStroke(
                        1.dp,
                        if (hexFocused) MaterialTheme.colorScheme.primary else ext.cardBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "0x",
                            style = LumaMonoStyles.valueMedium,
                            color = ext.mutedText
                        )
                        BasicTextField(
                            value = hexText,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }
                                    .take(6)
                                    .uppercase()
                                hexText = filtered
                                if (filtered.length == 6) {
                                    onHexApply(filtered)
                                }
                            },
                            singleLine = true,
                            textStyle = LumaMonoStyles.valueMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Start
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    onHexApply(hexText)
                                    focusManager.clearFocus()
                                }
                            ),
                            modifier = Modifier
                                .width(64.dp)
                                .onFocusChanged { state ->
                                    if (hexFocused && !state.isFocused) {
                                        if (!onHexApply(hexText)) {
                                            hexText = LedFormatters.formatRgbHex6(r, g, b).uppercase()
                                        }
                                    }
                                    hexFocused = state.isFocused
                                }
                                .testTag("hex_rgb_input")
                        )
                    }
                }
            }

            RgbChannelSliderRow(
                label = "R",
                value = r,
                accentColor = ext.channelRed,
                testTagPrefix = "red",
                onValueChange = onRedChange
            )

            RgbChannelSliderRow(
                label = "G",
                value = g,
                accentColor = ext.channelGreen,
                testTagPrefix = "green",
                onValueChange = onGreenChange
            )

            RgbChannelSliderRow(
                label = "B",
                value = b,
                accentColor = ext.channelBlue,
                testTagPrefix = "blue",
                onValueChange = onBlueChange
            )
        }
    }
}

@Composable
private fun RgbChannelSliderRow(
    label: String,
    value: Int,
    accentColor: Color,
    testTagPrefix: String,
    onValueChange: (Int, Boolean) -> Unit
) {
    val ext = LumaSysTheme.extendedColors
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    var textValue by remember { mutableStateOf(value.toString()) }
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(value, isFocused) {
        if (!isFocused) {
            textValue = value.toString()
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Channel Badge
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = LumaMonoStyles.valueMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor
                )
            }

            // Smooth Slider
            Slider(
                value = value.toFloat(),
                onValueChange = { v -> onValueChange(v.roundToInt(), false) },
                onValueChangeFinished = { onValueChange(value, true) },
                valueRange = 0f..255f,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = ext.cardBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_slider")
            )

            // Fine Step -1
            StepCircleButton(
                isIncrease = false,
                enabled = value > 0,
                testTag = "${testTagPrefix}_dec_button",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange((value - 1).coerceAtLeast(0), true)
                }
            )

            // Numeric Direct Input (0..255)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ext.inputBackground,
                border = BorderStroke(
                    1.dp,
                    if (isFocused) accentColor else ext.cardBorder
                )
            ) {
                BasicTextField(
                    value = textValue,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(3)
                        textValue = digits
                        val parsed = digits.toIntOrNull()
                        if (parsed != null) {
                            onValueChange(parsed.coerceIn(0, 255), true)
                        }
                    },
                    singleLine = true,
                    textStyle = LumaMonoStyles.valueMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(accentColor),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val parsed = textValue.toIntOrNull()?.coerceIn(0, 255) ?: value
                            textValue = parsed.toString()
                            onValueChange(parsed, true)
                            focusManager.clearFocus()
                        }
                    ),
                    modifier = Modifier
                        .width(48.dp)
                        .padding(vertical = 7.dp, horizontal = 4.dp)
                        .onFocusChanged { state ->
                            if (isFocused && !state.isFocused) {
                                val parsed = textValue.toIntOrNull()?.coerceIn(0, 255) ?: value
                                textValue = parsed.toString()
                                onValueChange(parsed, true)
                            }
                            isFocused = state.isFocused
                        }
                        .testTag("${testTagPrefix}_input")
                )
            }

            // Fine Step +1
            StepCircleButton(
                isIncrease = true,
                enabled = value < 255,
                testTag = "${testTagPrefix}_inc_button",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange((value + 1).coerceAtMost(255), true)
                }
            )
        }
    }
}

@Composable
fun BrightnessControlCard(
    brightness: Int,
    minBrightness: Int,
    maxBrightness: Int,
    brightnessPercent: Int,
    onBrightnessChange: (Int, Boolean) -> Unit,
    onHexApply: (String) -> Boolean,
    modifier: Modifier = Modifier
) {
    val ext = LumaSysTheme.extendedColors
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current

    var hexInput by remember { mutableStateOf("%02x".format(brightness)) }
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(brightness, isFocused) {
        if (!isFocused) {
            hexInput = "%02x".format(brightness)
        }
    }

    val minHex = LedFormatters.formatHexByte(minBrightness)
    val maxHex = LedFormatters.formatHexByte(maxBrightness)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("brightness_control_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(ext.channelBrightness.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = ext.channelBrightness,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.section_brightness_control),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$minHex – $maxHex (10% – 100%)",
                            style = LumaMonoStyles.codeSmall,
                            color = ext.mutedText
                        )
                    }
                }

                // Percentage Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ext.channelBrightness.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "$brightnessPercent%",
                        style = LumaMonoStyles.valueMedium.copy(fontWeight = FontWeight.Bold),
                        color = ext.channelBrightness,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Slider(
                    value = brightness.toFloat(),
                    onValueChange = { v -> onBrightnessChange(v.roundToInt(), false) },
                    onValueChangeFinished = { onBrightnessChange(brightness, true) },
                    valueRange = minBrightness.toFloat()..maxBrightness.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = ext.channelBrightness,
                        activeTrackColor = ext.channelBrightness,
                        inactiveTrackColor = ext.cardBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("brightness_slider")
                )

                StepCircleButton(
                    isIncrease = false,
                    enabled = brightness > minBrightness,
                    testTag = "brightness_dec_button",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBrightnessChange((brightness - 1).coerceAtLeast(minBrightness), true)
                    }
                )

                // Direct Hex Brightness Input (0x0a..0xff)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ext.inputBackground,
                    border = BorderStroke(
                        1.dp,
                        if (isFocused) ext.channelBrightness else ext.cardBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "0x",
                            style = LumaMonoStyles.valueMedium,
                            color = ext.mutedText
                        )
                        BasicTextField(
                            value = hexInput,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }
                                    .take(2)
                                    .lowercase()
                                hexInput = filtered
                                val parsed = LedFormatters.parseHexByte(filtered)
                                if (parsed != null && parsed in minBrightness..maxBrightness) {
                                    onBrightnessChange(parsed, true)
                                }
                            },
                            singleLine = true,
                            textStyle = LumaMonoStyles.valueMedium.copy(
                                color = ext.channelBrightness,
                                textAlign = TextAlign.Center
                            ),
                            cursorBrush = SolidColor(ext.channelBrightness),
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (!onHexApply(hexInput)) {
                                        hexInput = "%02x".format(brightness)
                                    }
                                    focusManager.clearFocus()
                                }
                            ),
                            modifier = Modifier
                                .width(28.dp)
                                .onFocusChanged { state ->
                                    if (isFocused && !state.isFocused) {
                                        if (!onHexApply(hexInput)) {
                                            hexInput = "%02x".format(brightness)
                                        }
                                    }
                                    isFocused = state.isFocused
                                }
                                .testTag("brightness_hex_input")
                        )
                    }
                }

                StepCircleButton(
                    isIncrease = true,
                    enabled = brightness < maxBrightness,
                    testTag = "brightness_inc_button",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBrightnessChange((brightness + 1).coerceAtMost(maxBrightness), true)
                    }
                )
            }

            // Quick Brightness Presets (10% / 35% / 65% / 100%)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickStops = listOf(
                    "10%" to minBrightness,
                    "35%" to (minBrightness + ((maxBrightness - minBrightness) * 0.28f).roundToInt()),
                    "65%" to (minBrightness + ((maxBrightness - minBrightness) * 0.61f).roundToInt()),
                    "100%" to maxBrightness
                )
                quickStops.forEach { (pctLabel, targetVal) ->
                    val active = brightness == targetVal
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onBrightnessChange(targetVal, true)
                            }
                            .testTag("brightness_quick_$pctLabel"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) {
                            ext.channelBrightness.copy(alpha = 0.2f)
                        } else {
                            ext.inputBackground
                        },
                        border = BorderStroke(
                            1.dp,
                            if (active) ext.channelBrightness else ext.cardBorderSubtle
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = pctLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) ext.channelBrightness else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = LedFormatters.formatHexByte(targetVal),
                                style = LumaMonoStyles.badge,
                                color = ext.mutedText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepCircleButton(
    isIncrease: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val ext = LumaSysTheme.extendedColors
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(34.dp)
            .clip(CircleShape)
            .background(
                if (enabled) MaterialTheme.colorScheme.surfaceVariant
                else ext.inputBackground.copy(alpha = 0.5f)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isIncrease) Icons.Rounded.Add else Icons.Rounded.Remove,
            contentDescription = stringResource(
                if (isIncrease) R.string.cd_increase_value else R.string.cd_decrease_value
            ),
            tint = if (enabled) MaterialTheme.colorScheme.onSurface else ext.mutedText.copy(alpha = 0.4f),
            modifier = Modifier.size(16.dp)
        )
    }
}
