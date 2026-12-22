package com.bvmdebu.nodexa.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bvmdebu.nodexa.app.platform.decodeImageBitmap
import com.bvmdebu.nodexa.app.platform.readLocalMedia
import com.bvmdebu.nodexa.app.theme.NodexaPalette
import com.bvmdebu.nodexa.core.model.ConnectionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private val Online = Color(0xFF34D399)
private val Connecting = Color(0xFFFBBF24)
private val Offline = Color(0xFF64748B)

private val AvatarPalettes = listOf(
    listOf(Color(0xFF0F766E), Color(0xFF115E59)),
    listOf(Color(0xFF334155), Color(0xFF1E293B)),
    listOf(Color(0xFF3730A3), Color(0xFF312E81)),
    listOf(Color(0xFF155E75), Color(0xFF164E63)),
    listOf(Color(0xFF1E40AF), Color(0xFF1E3A8A)),
    listOf(Color(0xFF6B21A8), Color(0xFF581C87)),
    listOf(Color(0xFF9F1239), Color(0xFF881337)),
)

private fun paletteFor(name: String): List<Color> {
    val index = ((name.hashCode() % AvatarPalettes.size) + AvatarPalettes.size) % AvatarPalettes.size
    return AvatarPalettes[index]
}

fun statusColor(status: ConnectionStatus): Color = when (status) {
    ConnectionStatus.CONNECTED -> Online
    ConnectionStatus.CONNECTING -> Connecting
    ConnectionStatus.OFFLINE -> Offline
}

fun statusLabel(status: ConnectionStatus): String = when (status) {
    ConnectionStatus.CONNECTED -> "Online"
    ConnectionStatus.CONNECTING -> "Connecting..."
    ConnectionStatus.OFFLINE -> "Offline"
}

/** One soft radial colour field of the app backdrop. */
data class BackdropGlow(
    val cx: Float,
    val cy: Float,
    val radius: Float,
    val color: Color,
    val alpha: Float,
)

/** Colours of one app-wide backdrop preset for the active light/dark appearance. */
data class BackdropPalette(
    val base: List<Color>,
    val glows: List<BackdropGlow>,
    val chatTint: List<Color>,
)

/**
 * App-wide theme backdrops (formerly labelled "chat background"): the aurora
 * mesh behind every screen AND the tint behind chat messages are generated
 * from the same preset so the whole app shares one coherent theme.
 */
fun backdropPalette(preset: String, dark: Boolean): BackdropPalette = when (preset) {
    "Midnight" -> if (dark) {
        BackdropPalette(
            base = listOf(Color(0xFF04060E), Color(0xFF080C1C), Color(0xFF04060E)),
            glows = listOf(
                BackdropGlow(0.04f, 0.00f, 0.62f, Color(0xFF3B5BDB), 0.24f),
                BackdropGlow(1.00f, 0.14f, 0.55f, Color(0xFF7048E8), 0.20f),
                BackdropGlow(0.05f, 1.00f, 0.64f, Color(0xFF4263EB), 0.18f),
                BackdropGlow(0.95f, 0.90f, 0.40f, Color(0xFF364FC7), 0.12f),
            ),
            chatTint = listOf(Color(0x33060A16), Color(0x55101A33)),
        )
    } else {
        BackdropPalette(
            base = listOf(Color(0xFFF7F8FD), Color(0xFFEEF1FA), Color(0xFFF6F7FC)),
            glows = listOf(
                BackdropGlow(0.00f, 0.00f, 0.66f, Color(0xFF818CF8), 0.26f),
                BackdropGlow(1.00f, 0.10f, 0.56f, Color(0xFFC4B5FD), 0.26f),
                BackdropGlow(0.04f, 1.00f, 0.66f, Color(0xFF93C5FD), 0.24f),
                BackdropGlow(0.94f, 0.92f, 0.42f, Color(0xFFA5B4FC), 0.16f),
            ),
            chatTint = listOf(Color(0x121E293B), Color(0x1F1E3A8A)),
        )
    }
    "Ocean" -> if (dark) {
        BackdropPalette(
            base = listOf(Color(0xFF03101A), Color(0xFF061A26), Color(0xFF03101A)),
            glows = listOf(
                BackdropGlow(0.02f, 0.00f, 0.62f, Color(0xFF0E7490), 0.24f),
                BackdropGlow(1.00f, 0.12f, 0.54f, Color(0xFF1D4ED8), 0.18f),
                BackdropGlow(0.05f, 1.00f, 0.64f, Color(0xFF0891B2), 0.20f),
                BackdropGlow(0.95f, 0.88f, 0.40f, Color(0xFF0E7490), 0.12f),
            ),
            chatTint = listOf(Color(0x3310364A), Color(0x441E1B4B)),
        )
    } else {
        BackdropPalette(
            base = listOf(Color(0xFFF3FAFC), Color(0xFFEAF5FA), Color(0xFFF5FBFD)),
            glows = listOf(
                BackdropGlow(0.00f, 0.00f, 0.66f, Color(0xFF22D3EE), 0.24f),
                BackdropGlow(1.00f, 0.10f, 0.56f, Color(0xFF60A5FA), 0.24f),
                BackdropGlow(0.04f, 1.00f, 0.66f, Color(0xFF2DD4BF), 0.22f),
                BackdropGlow(0.94f, 0.92f, 0.42f, Color(0xFF38BDF8), 0.16f),
            ),
            chatTint = listOf(Color(0x12155E75), Color(0x1A1E40AF)),
        )
    }
    "Forest" -> if (dark) {
        BackdropPalette(
            base = listOf(Color(0xFF04120D), Color(0xFF081C14), Color(0xFF04120D)),
            glows = listOf(
                BackdropGlow(0.02f, 0.00f, 0.62f, Color(0xFF059669), 0.22f),
                BackdropGlow(1.00f, 0.12f, 0.54f, Color(0xFF0F766E), 0.16f),
                BackdropGlow(0.05f, 1.00f, 0.64f, Color(0xFF15803D), 0.18f),
                BackdropGlow(0.95f, 0.88f, 0.40f, Color(0xFF047857), 0.12f),
            ),
            chatTint = listOf(Color(0x33103A2E), Color(0x330B2E2A)),
        )
    } else {
        BackdropPalette(
            base = listOf(Color(0xFFF1F8F3), Color(0xFFE8F3EC), Color(0xFFF2F9F4)),
            glows = listOf(
                BackdropGlow(0.00f, 0.00f, 0.66f, Color(0xFF34D399), 0.26f),
                BackdropGlow(1.00f, 0.10f, 0.56f, Color(0xFF6EE7B7), 0.26f),
                BackdropGlow(0.04f, 1.00f, 0.66f, Color(0xFF2DD4BF), 0.22f),
                BackdropGlow(0.94f, 0.92f, 0.42f, Color(0xFFA7F3D0), 0.18f),
            ),
            chatTint = listOf(Color(0x12166534), Color(0x1A115E59)),
        )
    }
    else -> if (dark) {
        BackdropPalette(
            base = listOf(Color(0xFF060910), Color(0xFF090D16), Color(0xFF060910)),
            glows = listOf(
                BackdropGlow(0.02f, 0.00f, 0.62f, Color(0xFF0D9488), 0.20f),
                BackdropGlow(1.00f, 0.12f, 0.54f, Color(0xFF6D28D9), 0.15f),
                BackdropGlow(0.06f, 1.00f, 0.64f, Color(0xFF1D4ED8), 0.16f),
                BackdropGlow(0.95f, 0.88f, 0.40f, Color(0xFF0E7490), 0.10f),
            ),
            chatTint = listOf(Color.Transparent, Color.Transparent),
        )
    } else {
        BackdropPalette(
            base = listOf(Color(0xFFF8FAFD), Color(0xFFF0F4FA), Color(0xFFF7F9FC)),
            glows = listOf(
                BackdropGlow(0.00f, 0.00f, 0.66f, Color(0xFF2DD4BF), 0.30f),
                BackdropGlow(1.00f, 0.10f, 0.56f, Color(0xFFA78BFA), 0.26f),
                BackdropGlow(0.04f, 1.00f, 0.66f, Color(0xFF60A5FA), 0.26f),
                BackdropGlow(0.94f, 0.92f, 0.42f, Color(0xFFF472B6), 0.16f),
            ),
            chatTint = listOf(Color.Transparent, Color.Transparent),
        )
    }
}

/** Refined ambient mesh behind every glass surface; follows appearance + theme backdrop. */
@Composable
fun GlassBackground(
    backdrop: String = "Aurora",
    content: @Composable BoxScope.() -> Unit,
) {
    val dark = NodexaPalette.isDark
    val palette = backdropPalette(backdrop, dark)
    Box(
        Modifier
            .fillMaxSize()
            .background(NodexaPalette.Bg),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val span = maxOf(w, h)
            drawRect(Brush.verticalGradient(palette.base))

            // Soft aurora fields, kept low-contrast so content stays primary.
            fun glow(cx: Float, cy: Float, radius: Float, color: Color, alpha: Float) {
                val c = Offset(cx * w, cy * h)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            color.copy(alpha = alpha),
                            color.copy(alpha = alpha * 0.38f),
                            Color.Transparent,
                        ),
                        center = c,
                        radius = radius * span,
                    ),
                    radius = radius * span,
                    center = c,
                )
            }

            palette.glows.forEach { glow(it.cx, it.cy, it.radius, it.color, it.alpha) }

            // Very subtle technical dot grid for depth.
            val spacing = 28.dp.toPx()
            val dotRadius = 0.75.dp.toPx()
            val dotColor = if (dark) Color.White.copy(alpha = 0.045f) else Color(0xFF0F172A).copy(alpha = 0.05f)
            var y = spacing / 2f
            while (y < h) {
                var x = spacing / 2f
                while (x < w) {
                    drawCircle(color = dotColor, radius = dotRadius, center = Offset(x, y))
                    x += spacing
                }
                y += spacing
            }
        }
        content()
    }
}

/** Frosted glass panel. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = NodexaPalette.CardFill,
        contentColor = NodexaPalette.Text,
        border = BorderStroke(1.dp, NodexaPalette.CardBorder),
        // Keep cards flat: an elevation shadow shows through the translucent
        // light-mode fill and tints the card instead of just its edge.
        shadowElevation = 0.dp,
    ) {
        Box {
            // Faint top-light sheen gives dark cards an etched-glass depth
            // without lifting elevation; light cards stay clean white.
            if (NodexaPalette.isDark) {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.045f), Color.Transparent),
                            ),
                        ),
                )
            }
            content()
        }
    }
}

/** Curated avatar presets: key -> label. Key "sunset" etc. maps to a gradient in [avatarBrush]. */
val AvatarPresets: List<Pair<String, String>> = listOf(
    "sunset" to "Sunset",
    "ocean" to "Ocean",
    "forest" to "Forest",
    "violet" to "Violet",
    "rose" to "Rose",
    "ember" to "Ember",
    "mint" to "Mint",
    "midnight" to "Midnight",
)

/** Gradient for a preset key, or null to fall back to the name-derived identicon colour. */
fun avatarBrush(key: String?): Brush? = when (key) {
    "sunset" -> Brush.linearGradient(listOf(Color(0xFFF97316), Color(0xFFDB2777), Color(0xFF7C3AED)))
    "ocean" -> Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF1D4ED8), Color(0xFF0F766E)))
    "forest" -> Brush.linearGradient(listOf(Color(0xFF16A34A), Color(0xFF0F766E), Color(0xFF065F46)))
    "violet" -> Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6D28D9), Color(0xFF312E81)))
    "rose" -> Brush.linearGradient(listOf(Color(0xFFF43F5E), Color(0xFFBE185D), Color(0xFF7F1D1D)))
    "ember" -> Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFDC2626), Color(0xFF7C2D12)))
    "mint" -> Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF06B6D4), Color(0xFF0E7490)))
    "midnight" -> Brush.linearGradient(listOf(Color(0xFF475569), Color(0xFF1E293B), Color(0xFF0F172A)))
    else -> null
}

/** Loads and decodes locally stored media bytes for [key]. */
@Composable
fun rememberLocalImage(key: String?): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key) {
        value = if (key.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.Default) {
                readLocalMedia(key)?.let { decodeImageBitmap(it) }
            }
        }
    }
    return bitmap
}

/** Renders a locally stored image when present, otherwise the fallback slot. */
@Composable
fun LocalMediaImage(
    key: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    contentDescription: String? = null,
    fallback: @Composable () -> Unit = {},
) {
    val bitmap = rememberLocalImage(key)
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Box(modifier, contentAlignment = Alignment.Center) { fallback() }
    }
}

@Composable
fun Avatar(
    name: String,
    status: ConnectionStatus?,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 44.dp,
    isGroup: Boolean = false,
    avatarKey: String? = null,
) {
    val brush = avatarBrush(avatarKey) ?: Brush.linearGradient(paletteFor(name))
    val photoKey = avatarKey?.takeIf { it.startsWith("photo:") }?.removePrefix("photo:")
    val photo = rememberLocalImage(photoKey)
    Box(modifier.size(sizeDp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(sizeDp)
                .clip(CircleShape)
                .background(brush, CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (photo != null) {
                Image(
                    bitmap = photo,
                    contentDescription = "Profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (isGroup) {
                Icon(
                    Icons.Rounded.Groups,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(sizeDp * 0.5f),
                )
            } else {
                Text(
                    initials(name),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = (sizeDp.value * 0.33f).sp,
                    letterSpacing = 0.2.sp,
                )
            }
        }
        if (status != null) {
            Box(
                Modifier
                    .size(13.dp)
                    .align(Alignment.BottomEnd)
                    .background(statusColor(status), CircleShape)
                    .border(2.dp, NodexaPalette.Bg, CircleShape),
            )
        }
    }
}

private fun initials(name: String): String {
    val parts = name.trim().split(' ').filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    iconSize: Dp = 19.dp,
    tint: Color = NodexaPalette.Text,
    container: Color = NodexaPalette.Tint,
    border: Color = NodexaPalette.TintStroke,
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(container)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Rounded tinted square with an icon, used as a leading visual in lists and cards. */
@Composable
fun IconTile(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    corner: Dp = 11.dp,
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier
            .size(size)
            .background(NodexaPalette.Tint, shape)
            .border(1.dp, NodexaPalette.TintStroke, shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.48f))
    }
}

/** Filled gradient call-to-action button. */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    gradient: List<Color> = listOf(NodexaPalette.Teal, NodexaPalette.Sky),
) {
    val shape = RoundedCornerShape(14.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 900f),
        label = "buttonPress",
    )
    Box(
        modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.45f)
            .scale(pressScale)
            .clip(shape)
            .background(Brush.horizontalGradient(gradient), shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = NodexaPalette.TealDeep, modifier = Modifier.size(18.dp))
            }
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                color = NodexaPalette.TealDeep,
            )
        }
    }
}

/** Ghost glass button for secondary actions. */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 44.dp,
    contentColor: Color = NodexaPalette.Text,
    container: Color = NodexaPalette.Tint,
    borderColor: Color = NodexaPalette.TintStroke,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .height(height)
            .clip(shape)
            .background(container, shape)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(17.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge, color = contentColor)
        }
    }
}

/** Circular gradient button used for send / record controls. */
@Composable
fun GradientCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    gradient: List<Color> = listOf(NodexaPalette.Teal, NodexaPalette.Sky),
    tint: Color = NodexaPalette.TealDeep,
    enabled: Boolean = true,
    glow: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "pressScale",
    )
    Box(contentAlignment = Alignment.Center) {
        // Soft halo in the button's lead colour for the tactile, glowing feel;
        // skipped while disabled or by compact usages that opt out.
        if (enabled && glow) {
            Box(
                Modifier
                    .size(size * 1.7f)
                    .background(
                        Brush.radialGradient(
                            listOf(gradient.first().copy(alpha = if (NodexaPalette.isDark) 0.22f else 0.16f), Color.Transparent),
                        ),
                        CircleShape,
                    ),
            )
        }
        Box(
            modifier
                .size(size)
                .scale(pressScale)
                .clip(CircleShape)
                .background(
                    if (enabled) Brush.linearGradient(gradient)
                    else Brush.linearGradient(listOf(NodexaPalette.TintStrong, NodexaPalette.TintStrong)),
                    CircleShape,
                )
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription,
                tint = if (enabled) tint else NodexaPalette.TextDim,
                modifier = Modifier.size(size * 0.46f),
            )
        }
    }
}

@Composable
fun UnreadBadge(count: Int, modifier: Modifier = Modifier) {
    Box(
        modifier
            .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
            .background(NodexaPalette.Teal, RoundedCornerShape(50))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (count > 99) "99+" else count.toString(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = NodexaPalette.TealDeep,
        )
    }
}

@Composable
fun StatusPill(status: ConnectionStatus, modifier: Modifier = Modifier) {
    Row(
        modifier
            .background(NodexaPalette.TintSoft, RoundedCornerShape(50))
            .border(1.dp, NodexaPalette.TintStroke, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(7.dp).background(statusColor(status), CircleShape))
        Text(statusLabel(status), style = MaterialTheme.typography.labelSmall, color = NodexaPalette.TextSoft)
    }
}

@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(3.dp)
                .height(11.dp)
                .background(
                    Brush.verticalGradient(listOf(NodexaPalette.Teal, NodexaPalette.Sky)),
                    RoundedCornerShape(2.dp),
                ),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = NodexaPalette.TextDim,
            letterSpacing = 0.9.sp,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke(this)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NodexaTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    navigation: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        navigationIcon = {
            when {
                onBack != null -> GlassIconButton(
                    Icons.Rounded.ArrowBack,
                    "Back",
                    onBack,
                    modifier = Modifier.padding(start = 8.dp),
                )
                navigation != null -> Box(Modifier.padding(start = 8.dp)) { navigation() }
            }
        },
        title = {
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = NodexaPalette.TextSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        actions = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                content = actions,
            )
            Spacer(Modifier.width(8.dp))
        },
    )
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp))
        },
        trailingIcon = if (value.isNotEmpty()) {
            {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        textStyle = MaterialTheme.typography.bodyMedium,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = NodexaPalette.Tint,
            unfocusedContainerColor = NodexaPalette.TintSoft,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = NodexaPalette.Teal,
            focusedTextColor = NodexaPalette.Text,
            unfocusedTextColor = NodexaPalette.Text,
            focusedPlaceholderColor = NodexaPalette.TextDim,
            unfocusedPlaceholderColor = NodexaPalette.TextDim,
            focusedLeadingIconColor = NodexaPalette.Teal,
            unfocusedLeadingIconColor = NodexaPalette.TextSoft,
            focusedTrailingIconColor = NodexaPalette.TextSoft,
            unfocusedTrailingIconColor = NodexaPalette.TextSoft,
        ),
    )
}

@Composable
fun NodexaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    label: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    shape: Shape = RoundedCornerShape(16.dp),
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = placeholder?.let { { Text(it) } },
        label = label?.let { { Text(it) } },
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(19.dp)) } },
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else minLines,
        shape = shape,
        textStyle = textStyle,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = NodexaPalette.Text,
            unfocusedTextColor = NodexaPalette.Text,
            focusedContainerColor = NodexaPalette.TintSoft,
            unfocusedContainerColor = NodexaPalette.TintSoft,
            focusedBorderColor = NodexaPalette.Teal,
            unfocusedBorderColor = NodexaPalette.TintStroke,
            cursorColor = NodexaPalette.Teal,
            focusedLabelColor = NodexaPalette.Teal,
            unfocusedLabelColor = NodexaPalette.TextSoft,
            focusedPlaceholderColor = NodexaPalette.TextDim,
            unfocusedPlaceholderColor = NodexaPalette.TextDim,
            focusedLeadingIconColor = NodexaPalette.Teal,
            unfocusedLeadingIconColor = NodexaPalette.TextSoft,
            focusedTrailingIconColor = NodexaPalette.TextSoft,
            unfocusedTrailingIconColor = NodexaPalette.TextSoft,
        ),
    )
}

@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
) {
    Column(
        modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(104.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(NodexaPalette.Teal.copy(alpha = 0.14f), Color.Transparent),
                            ),
                            CircleShape,
                        ),
                )
                Box(
                    Modifier
                        .size(72.dp)
                        .background(NodexaPalette.Tint, CircleShape)
                        .border(
                            BorderStroke(
                                1.5.dp,
                                Brush.linearGradient(
                                    listOf(
                                        NodexaPalette.Teal.copy(alpha = 0.55f),
                                        NodexaPalette.Sky.copy(alpha = 0.18f),
                                    ),
                                ),
                            ),
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = NodexaPalette.Teal,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (subtitle != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = NodexaPalette.TextSoft,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(NodexaPalette.Hairline))
}

/** Selectable pill used for filters and option groups. */
@Composable
fun GlassChip(
    text: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color = NodexaPalette.Teal,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) tint.copy(alpha = 0.14f) else NodexaPalette.TintSoft)
            .border(
                1.dp,
                if (selected) tint.copy(alpha = 0.42f) else NodexaPalette.TintStroke,
                RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) tint else NodexaPalette.TextSoft,
                modifier = Modifier.size(15.dp),
            )
        }
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) tint else NodexaPalette.TextSoft,
        )
    }
}

@Composable
fun NodexaSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = NodexaPalette.TealDeep,
            checkedTrackColor = NodexaPalette.Teal,
            checkedBorderColor = NodexaPalette.Teal,
            uncheckedThumbColor = NodexaPalette.TextSoft,
            uncheckedTrackColor = NodexaPalette.Tint,
            uncheckedBorderColor = NodexaPalette.TintStrokeStrong,
        ),
    )
}

/**
 * Scannable QR code for the Tox ID (`tox:<id>` payload) rendered with ZXing on
 * Android/Desktop. The wasm preview has no encoder and falls back to a
 * deterministic QR-style pattern.
 */
@Composable
fun QrPattern(
    code: String,
    modifier: Modifier = Modifier,
    tint: Color = NodexaPalette.Text,
) {
    val payload = if (code.length == 76) "tox:$code" else code
    val matrix = remember(payload) { if (payload.isBlank()) null else qrMatrix(payload) }
    val grid = matrix?.size ?: 25
    val bits = remember(payload, matrix) {
        matrix?.let { m -> BooleanArray(grid * grid) { i -> m[i / grid][i % grid] } } ?: buildQrBits(code, grid)
    }
    Canvas(modifier) {
        val cell = size.minDimension / grid
        val radius = CornerRadius(if (matrix != null) 0f else cell * 0.16f)
        for (y in 0 until grid) {
            for (x in 0 until grid) {
                if (bits[y * grid + x]) {
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(x * cell, y * cell),
                        size = Size(cell, cell),
                        cornerRadius = radius,
                    )
                }
            }
        }
    }
}

private fun buildQrBits(code: String, size: Int): BooleanArray {
    val bits = BooleanArray(size * size)
    fun finder(ox: Int, oy: Int) {
        for (y in 0..6) {
            for (x in 0..6) {
                val edge = x == 0 || x == 6 || y == 0 || y == 6
                val core = x in 2..4 && y in 2..4
                bits[(oy + y) * size + ox + x] = edge || core
            }
        }
    }
    finder(0, 0)
    finder(size - 7, 0)
    finder(0, size - 7)
    val seed = code.ifBlank { "Nodexa" }
    var state = 0x5DEECE66DL
    for (c in seed) {
        state = (state * 31 + c.code) and 0x7FFFFFFFL
    }
    for (y in 0 until size) {
        for (x in 0 until size) {
            val reserved = (x < 8 && y < 8) || (x >= size - 8 && y < 8) || (x < 8 && y >= size - 8)
            if (reserved) continue
            state = (state * 1103515245 + 12345) and 0x7FFFFFFFL
            bits[y * size + x] = ((state ushr 16) and 3L) != 0L
        }
    }
    return bits
}

// ---- Formatting helpers (commonMain / wasm-safe) ----

fun formatRelativeTime(timestamp: Long, now: Long = Clock.System.now().toEpochMilliseconds()): String {
    val diff = (now - timestamp).coerceAtLeast(0L)
    return when {
        diff < 60_000L -> "now"
        diff < 3_600_000L -> "${diff / 60_000L}m"
        diff < 86_400_000L -> "${diff / 3_600_000L}h"
        diff < 172_800_000L -> "Yesterday"
        else -> {
            val dt = Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(TimeZone.currentSystemDefault())
            val month = dt.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
            "${dt.dayOfMonth} $month"
        }
    }
}

fun formatClockTime(timestamp: Long): String {
    val dt = Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(TimeZone.currentSystemDefault())
    return "${dt.hour.toString().padStart(2, '0')}:${dt.minute.toString().padStart(2, '0')}"
}

fun formatDurationSeconds(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

fun formatBytes(bytes: Long): String = when {
    bytes >= 1_000_000L -> "${bytes / 1_000_000}.${(bytes % 1_000_000) / 100_000} MB"
    bytes >= 1_000L -> "${bytes / 1_000} KB"
    else -> "$bytes B"
}
