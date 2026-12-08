package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.NodeAccessStatus
import com.example.data.pantone.PantoneMatch
import com.example.ui.theme.LumaMonoStyles
import com.example.ui.theme.LumaSysTheme

@Composable
fun PantonePreviewCard(
    r: Int,
    g: Int,
    b: Int,
    brightnessHex: String,
    brightnessPercent: Int,
    powerOn: Boolean,
    matchedPantone: PantoneMatch,
    profileName: String,
    nodeStatus: NodeAccessStatus,
    onTogglePower: () -> Unit,
    onStatusClick: () -> Unit,
    onCopyHex: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LumaSysTheme.extendedColors
    val haptic = LocalHapticFeedback.current

    val targetColor = Color(r, g, b)
    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 220),
        label = "pantone_color"
    )
    // Scale luminous intensity smoothly between 10% and 100% brightness
    val targetIntensity = if (powerOn) {
        0.22f + (brightnessPercent / 100f) * 0.78f
    } else {
        0.0f
    }
    val animatedIntensity by animateFloatAsState(
        targetValue = targetIntensity,
        animationSpec = spring(stiffness = 380f),
        label = "led_intensity"
    )

    val statusDotColor = when (nodeStatus) {
        NodeAccessStatus.WRITABLE_DIRECT, NodeAccessStatus.WRITABLE_ROOT -> ext.statusReady
        NodeAccessStatus.NEEDS_AUTHORIZATION -> ext.statusWarning
        NodeAccessStatus.NODE_NOT_FOUND -> ext.statusNeutral
    }

    val isBrightSurface = powerOn && animatedColor.luminance() > 0.52f && brightnessPercent > 55
    val overlayBg = if (isBrightSurface) {
        Color.Black.copy(alpha = 0.24f)
    } else {
        Color.Black.copy(alpha = 0.34f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pantone_preview_card"),
        shape = RoundedCornerShape(24.dp),
        color = ext.pantonePaper,
        border = BorderStroke(1.dp, ext.cardBorder),
        shadowElevation = 12.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Upper Physical Pantone Color Field with Live LED Brightness Glow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseDark = Color(0xFF14171F)
                    drawRect(color = baseDark)

                    if (animatedIntensity > 0.01f) {
                        val effectiveBase = Color(
                            red = animatedColor.red * animatedIntensity,
                            green = animatedColor.green * animatedIntensity,
                            blue = animatedColor.blue * animatedIntensity,
                            alpha = 1f
                        )
                        drawRect(color = effectiveBase)

                        // Soft optical LED emitter radial bloom centered slightly above middle
                        val center = Offset(size.width * 0.5f, size.height * 0.45f)
                        val bloomColor = Color(
                            red = (animatedColor.red + 0.14f).coerceAtMost(1f),
                            green = (animatedColor.green + 0.14f).coerceAtMost(1f),
                            blue = (animatedColor.blue + 0.14f).coerceAtMost(1f),
                            alpha = (0.42f * animatedIntensity).coerceIn(0f, 0.48f)
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(bloomColor, Color.Transparent),
                                center = center,
                                radius = size.maxDimension * 0.72f
                            )
                        )

                        // Subtle gallery vignette at bottom edge before paper strip
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.12f)
                                ),
                                startY = size.height * 0.75f,
                                endY = size.height
                            )
                        )
                    }
                }

                // Top Row: Active Profile Pill + Power Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onStatusClick)
                            .testTag("profile_status_pill"),
                        shape = RoundedCornerShape(50),
                        color = overlayBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusDotColor)
                            )
                            Text(
                                text = profileName,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTogglePower()
                            }
                            .testTag("power_toggle_button"),
                        shape = CircleShape,
                        color = if (powerOn) overlayBg else Color.White.copy(alpha = 0.14f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = stringResource(R.string.action_toggle_power),
                                tint = if (powerOn) Color.White else Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Subtle centered OFF badge when powered off
                if (!powerOn) {
                    Surface(
                        modifier = Modifier.align(Alignment.Center),
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.1f)
                    ) {
                        Text(
                            text = "LED OFF · 0x000000",
                            style = LumaMonoStyles.badge,
                            color = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                // Bottom-left brightness intensity meter inside color field
                if (powerOn) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 14.dp, bottom = 12.dp),
                        shape = RoundedCornerShape(50),
                        color = overlayBg
                    ) {
                        Text(
                            text = "GCC $brightnessHex · $brightnessPercent%",
                            style = LumaMonoStyles.badge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Bottom Iconic White Pantone Swatch Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ext.pantonePaper)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.pantone_brand_label),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = ext.pantoneInkPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = ext.pantoneDivider
                        ) {
                            Text(
                                text = if (matchedPantone.isExact) {
                                    stringResource(R.string.pantone_exact_match)
                                } else {
                                    stringResource(R.string.pantone_near_match)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = ext.pantoneInkSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    val prefix = if (matchedPantone.isExact) "" else "≈ "
                    Text(
                        text = "$prefix${matchedPantone.swatch.code}  ${matchedPantone.swatch.nameZh}",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp),
                        color = ext.pantoneInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = matchedPantone.swatch.nameEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.pantoneInkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Right-aligned live HEX & RGB readout chip (clickable to copy)
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onCopyHex)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("copy_hex_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "#%02X%02X%02X".format(r, g, b),
                            style = LumaMonoStyles.valueLarge,
                            color = ext.pantoneInkPrimary
                        )
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy),
                            tint = ext.pantoneInkSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "RGB $r,$g,$b",
                        style = LumaMonoStyles.codeSmall,
                        color = ext.pantoneInkSecondary
                    )
                }
            }
        }
    }
}
