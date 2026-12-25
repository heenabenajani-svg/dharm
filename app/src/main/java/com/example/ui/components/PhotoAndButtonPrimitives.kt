package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import com.example.model.ButtonUiState
import com.example.model.UnifiedCustomer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.utils.FileInspector
import com.example.utils.LocalAppStrings
import com.example.utils.PhoneAndValidationUtils

/**
 * Mandatory Photo Law:
 * Displays photoUrl when present & valid; on null or error, IMMEDIATELY renders
 * a high-contrast colored circle with 1-2 uppercase initials. Never broken image or empty grey box.
 * Supports Instagram-style rotating gradient story ring and tap-to-lightbox zoom.
 */
@Composable
fun PhotoAvatar(
    photoUrl: String?,
    name: String,
    accentColor: Color,
    size: Dp = 44.dp,
    isOnline: Boolean = false,
    hasActiveStory: Boolean = false,
    isChannel: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val initials = remember(name) { PhoneAndValidationUtils.initialsFromName(name) }
    val shape = if (isChannel) RoundedCornerShape(14.dp) else CircleShape
    val infiniteTransition = rememberInfiniteTransition(label = "ig_story_ring")
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_angle"
    )

    val clickableModifier = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(onClick = onClick)
    } else Modifier

    Box(
        modifier = modifier
            .size(size)
            .then(clickableModifier),
        contentAlignment = Alignment.Center
    ) {
        if (hasActiveStory) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .rotate(ringRotation)
                    .border(
                        width = 2.2.dp,
                        brush = Brush.sweepGradient(
                            listOf(
                                Color(0xFFFEDA75),
                                Color(0xFFFA7E1E),
                                Color(0xFFD62976),
                                Color(0xFF962FBF),
                                Color(0xFF4F5BD5),
                                Color(0xFFFEDA75)
                            )
                        ),
                        shape = shape
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, accentColor.copy(alpha = 0.45f), shape)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (hasActiveStory) 3.dp else 1.dp)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            accentColor.copy(alpha = 0.30f),
                            palette.surfaceElevated
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!photoUrl.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = photoUrl,
                    contentDescription = "$name photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        InitialsAvatarContent(initials = initials, accentColor = accentColor, size = size)
                    },
                    error = {
                        InitialsAvatarContent(initials = initials, accentColor = accentColor, size = size)
                    }
                )
            } else {
                InitialsAvatarContent(initials = initials, accentColor = accentColor, size = size)
            }
        }

        if (isOnline && !isChannel) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(palette.surface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(palette.success)
            )
        }
    }
}

@Composable
private fun InitialsAvatarContent(initials: String, accentColor: Color, size: Dp) {
    val palette = LocalPulsePalette.current
    Text(
        text = initials,
        style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.34f).coerceAtLeast(10f).sp
        ),
        color = if (palette.isDark) accentColor else palette.textPrimary,
        maxLines = 1
    )
}

/**
 * Instagram-style smooth spring-animated icon button with tactile press scale & animated icon swap.
 */
@Composable
fun SmoothIconAction(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    isActive: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.84f
            isActive -> 1.12f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "smooth_icon_scale"
    )
    IconButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.scale(scale)
    ) {
        AnimatedContent(
            targetState = icon,
            transitionSpec = {
                (scaleIn(spring(dampingRatio = 0.6f)) + fadeIn()) togetherWith (scaleOut() + fadeOut())
            },
            label = "smooth_icon_morph"
        ) { targetIcon ->
            Icon(
                imageVector = targetIcon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * 7-State Button Machine:
 * 1. IDLE, 2. HOVER/FOCUS, 3. ACTIVE/PRESSED, 4. DISABLED (with explicit reason tooltip),
 * 5. LOADING (locked + spinner), 6. SUCCESS (checkmark), 7. ERROR (red border + code + 1-tap retry).
 */
@Composable
fun SevenStateActionButton(
    label: String,
    icon: ImageVector,
    state: ButtonUiState,
    disabledReason: String? = null,
    errorText: String? = null,
    onClick: () -> Unit,
    onRetry: (() -> Unit)? = null,
    accentColor: Color? = null,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val palette = LocalPulsePalette.current
    val strings = LocalAppStrings.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && state != ButtonUiState.DISABLED && state != ButtonUiState.LOADING) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "seven_state_scale"
    )
    val baseColor = accentColor ?: palette.primary
    val effectiveDisabled = state == ButtonUiState.DISABLED || state == ButtonUiState.LOADING

    Column(
        modifier = modifier.scale(scale),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val bg = when (state) {
            ButtonUiState.DISABLED -> palette.surfaceElevated
            ButtonUiState.ERROR -> palette.danger.copy(alpha = 0.18f)
            ButtonUiState.SUCCESS -> palette.success
            else -> baseColor
        }
        val fg = when (state) {
            ButtonUiState.DISABLED -> palette.textMuted
            ButtonUiState.ERROR -> palette.danger
            ButtonUiState.SUCCESS -> Color.Black
            else -> palette.onPrimary
        }
        val border = when (state) {
            ButtonUiState.ERROR -> BorderStroke(1.5.dp, palette.danger)
            ButtonUiState.HOVER_FOCUS -> BorderStroke(2.dp, palette.textPrimary)
            ButtonUiState.DISABLED -> BorderStroke(1.dp, palette.hairlineBorder)
            else -> null
        }

        Button(
            onClick = {
                if (state == ButtonUiState.ERROR && onRetry != null) onRetry()
                else if (!effectiveDisabled) onClick()
            },
            enabled = state != ButtonUiState.DISABLED && state != ButtonUiState.LOADING,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(14.dp),
            border = border,
            colors = ButtonDefaults.buttonColors(
                containerColor = bg,
                contentColor = fg,
                disabledContainerColor = bg,
                disabledContentColor = fg
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        ) {
            AnimatedContent(
                targetState = state,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "button_state_content"
            ) { s ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (s) {
                        ButtonUiState.LOADING -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = palette.primary
                            )
                            Text(label, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        ButtonUiState.SUCCESS -> {
                            Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                            Text(label, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        ButtonUiState.ERROR -> {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                            Text("${strings.retry}: $label", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        else -> {
                            Icon(icon, null, modifier = Modifier.size(18.dp))
                            Text(label, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = state == ButtonUiState.DISABLED && !disabledReason.isNullOrBlank()) {
            Text(
                text = disabledReason.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = palette.warning,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        AnimatedVisibility(visible = state == ButtonUiState.ERROR && !errorText.isNullOrBlank()) {
            Text(
                text = errorText.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = palette.danger,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
fun ChannelAvailabilityChips(
    customer: UnifiedCustomer,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChannelPill("CL", Color(0xFF25D366), customer.hasWhatsApp)
        ChannelPill("VoIP", Color(0xFF38BDF8), customer.hasVoip)
        ChannelPill("SG", Color(0xFFE1306C), customer.hasInstagram)
        ChannelPill("SK", Color(0xFF229ED9), customer.hasTelegram)
    }
}

@Composable
private fun ChannelPill(label: String, color: Color, active: Boolean) {
    val palette = LocalPulsePalette.current
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (active) color.copy(alpha = 0.16f) else palette.surfaceHighest,
        border = BorderStroke(1.dp, if (active) color.copy(alpha = 0.65f) else palette.hairlineBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            ),
            color = if (active) color else palette.textMuted,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

data class LightboxPhotoItem(
    val title: String,
    val photoUrl: String?,
    val fallbackName: String,
    val mimeType: String = "image/jpeg",
    val sizeBytes: Long = 0L,
    val dimensions: String = "Auto",
    val timestampIst: String = PhoneAndValidationUtils.istTimestampNow(),
    val accentHex: Long = 0xFF00F5A0
)

/**
 * Full-screen zoomable lightbox with pinch-to-zoom, double-tap zoom, Copy Link,
 * Export/Save callback, Metadata readout, and backdrop/close dismiss.
 */
@Composable
fun PhotoLightboxDialog(
    item: LightboxPhotoItem,
    onDismiss: () -> Unit,
    onSaveOrShare: (LightboxPhotoItem) -> Unit = {},
    onCopiedToast: (String) -> Unit = {},
    onEditPhoto: (() -> Unit)? = null
) {
    val palette = LocalPulsePalette.current
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    var scale by remember(item) { mutableFloatStateOf(1f) }
    var offsetX by remember(item) { mutableFloatStateOf(0f) }
    var offsetY by remember(item) { mutableFloatStateOf(0f) }
    var showMetadata by remember(item) { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                .systemBarsPadding()
        ) {
            // Zoomable Photo or High-Contrast Fallback Canvas
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(item) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = nextScale
                            if (nextScale > 1f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    }
                    .pointerInput(item) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f; offsetX = 0f; offsetY = 0f
                                } else {
                                    scale = 2.4f
                                }
                            },
                            onTap = { showMetadata = !showMetadata }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if (!item.photoUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = item.photoUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                            },
                        error = {
                            PhotoAvatar(
                                photoUrl = null,
                                name = item.fallbackName,
                                accentColor = Color(item.accentHex),
                                size = 180.dp
                            )
                        }
                    )
                } else {
                    PhotoAvatar(
                        photoUrl = null,
                        name = item.fallbackName,
                        accentColor = Color(item.accentHex),
                        size = 180.dp,
                        modifier = Modifier.graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                    )
                }
            }

            // Top Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Pinch or double-tap to zoom (${String.format("%.1fx", scale)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9CA3AF)
                    )
                }
                Row {
                    if (onEditPhoto != null) {
                        IconButton(onClick = onEditPhoto) {
                            Icon(Icons.Rounded.Tune, "Edit Photo", tint = palette.secondary)
                        }
                    }
                    if (!item.photoUrl.isNullOrBlank()) {
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(item.photoUrl))
                            onCopiedToast(strings.copied)
                        }) {
                            Icon(Icons.Rounded.Link, strings.copy, tint = Color.White)
                        }
                    }
                    IconButton(onClick = { onSaveOrShare(item) }) {
                        Icon(Icons.Rounded.Download, "Save / Share", tint = palette.primary)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("lightbox_close_button")) {
                        Icon(Icons.Rounded.Close, strings.close, tint = Color.White)
                    }
                }
            }

            // Bottom Metadata Card
            AnimatedVisibility(
                visible = showMetadata,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0D0D0D),
                    border = BorderStroke(1.dp, Color(0xFF262626)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = strings.photoMetadataTitle,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.primary
                        )
                        Text(
                            text = "Dimensions: ${item.dimensions} • MIME: ${item.mimeType} • Size: ${
                                if (item.sizeBytes > 0L) FileInspector.formatBytes(item.sizeBytes) else "Avatar / Vector"
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE5E7EB)
                        )
                        Text(
                            text = "Timestamp: ${item.timestampIst}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9CA3AF)
                        )
                    }
                }
            }
        }
    }
}
