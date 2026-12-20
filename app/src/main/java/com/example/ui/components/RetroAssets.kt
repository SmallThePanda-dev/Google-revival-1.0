package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.MediaUtils
import com.example.ui.theme.BevelBorder
import com.example.ui.theme.ButtonSurface
import com.example.ui.theme.GPlusBlue
import com.example.ui.theme.GPlusBlueDark
import com.example.ui.theme.GPlusGoogleBlue
import com.example.ui.theme.GPlusGreen
import com.example.ui.theme.GPlusGreenDark
import com.example.ui.theme.GPlusRed
import com.example.ui.theme.GPlusRedDark
import com.example.ui.theme.GPlusYellow
import com.example.ui.theme.HeaderCharcoalBottom
import com.example.ui.theme.HeaderCharcoalTop
import com.example.ui.theme.InkOnDark
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LibreBaskervilleFontFamily
import com.example.ui.theme.PureWhite
import kotlin.math.abs

/**
 * Classic 2011 Google+ serif multi-color wordmark.
 */
@Composable
fun GooglePlusWordmark(
    fontSize: TextUnit = 38.sp,
    modifier: Modifier = Modifier
) {
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = GPlusGoogleBlue)) { append("G") }
        withStyle(SpanStyle(color = GPlusRed)) { append("o") }
        withStyle(SpanStyle(color = GPlusYellow)) { append("o") }
        withStyle(SpanStyle(color = GPlusGoogleBlue)) { append("g") }
        withStyle(SpanStyle(color = GPlusGreen)) { append("l") }
        withStyle(SpanStyle(color = GPlusRed)) { append("e") }
        withStyle(SpanStyle(color = InkSecondary, fontWeight = FontWeight.Normal)) { append("+") }
    }
    Text(
        text = text,
        fontFamily = LibreBaskervilleFontFamily,
        fontSize = fontSize,
        letterSpacing = (-1.0).sp,
        modifier = modifier
    )
}

/**
 * White serif Google+ logo for the 2011 dark charcoal top header bar.
 */
@Composable
fun GooglePlusWhiteWordmark(
    fontSize: TextUnit = 24.sp,
    modifier: Modifier = Modifier
) {
    Text(
        text = "Google+",
        fontFamily = LibreBaskervilleFontFamily,
        fontSize = fontSize,
        color = PureWhite,
        letterSpacing = (-0.5).sp,
        modifier = modifier
    )
}

/**
 * Dark charcoal beveled header bar matching the 2011 Android Google+ app.
 */
@Composable
fun BeveledTopBar(
    modifier: Modifier = Modifier,
    showBack: Boolean = true,
    onBack: (() -> Unit)? = null,
    titleContent: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        color = Color.Transparent,
        shadowElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(HeaderCharcoalTop, HeaderCharcoalBottom))
                )
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBack && onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("top_bar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = InkOnDark
                        )
                    }
                } else {
                    Spacer(Modifier.width(8.dp))
                }
                Box(modifier = Modifier.weight(1f)) {
                    titleContent()
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions
                )
            }
        }
    }
}

/**
 * Classic glossy blue action button ("Check in", "Share", "Send").
 */
@Composable
fun GlossyBlueButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (enabled) {
        Brush.verticalGradient(listOf(GPlusBlue, GPlusBlueDark))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFE0E2E5), Color(0xFFCDCFD3)))
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(4.dp))
            .background(bgBrush)
            .border(
                1.dp,
                if (enabled) Color(0xFF1A53AD) else BevelBorder,
                RoundedCornerShape(4.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) PureWhite else InkSecondary,
            maxLines = 1
        )
    }
}

/**
 * Iconic beveled 2011 "+1" button.
 */
@Composable
fun PlusOneButton(
    count: Long,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = if (active) GPlusRed else ButtonSurface,
        border = BorderStroke(1.dp, if (active) GPlusRedDark else BevelBorder),
        shadowElevation = if (active) 1.dp else 0.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = "+1",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (active) PureWhite else InkPrimary
            )
            if (count > 0L) {
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) PureWhite else InkSecondary
                )
            }
        }
    }
}

/**
 * Base64 JPEG renderer with safe memoized decode.
 */
@Composable
fun Base64Image(
    base64: String,
    contentDescription: String?,
    contentScale: ContentScale = ContentScale.Crop,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(base64) { MediaUtils.decodeBase64Bitmap(base64) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(Color(0xFFE7E9EC)))
    }
}

/**
 * Crisp 2011 square rounded-corner avatar matching Huddle & Stream cards.
 */
@Composable
fun SquareAvatar(
    name: String,
    photoUrl: String? = null,
    avatarBase64: String? = null,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val palette = listOf(
        Color(0xFF3B88F6),
        Color(0xFFDD4B39),
        Color(0xFF5EA83A),
        Color(0xFFF4B400),
        Color(0xFF5F6B7A),
        Color(0xFF0097A7)
    )
    val bgColor = palette[abs(name.hashCode()) % palette.size]
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "G" }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(3.dp))
            .background(bgColor)
            .border(1.dp, Color(0x22000000), RoundedCornerShape(3.dp))
    ) {
        when {
            !avatarBase64.isNullOrBlank() -> {
                Base64Image(
                    base64 = avatarBase64,
                    contentDescription = name,
                    modifier = Modifier.fillMaxSize()
                )
            }
            !photoUrl.isNullOrBlank() -> {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Text(
                    text = initials,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.36f).sp
                )
            }
        }
    }
}

// --- Iconic 2011 Home Dashboard Vector/Canvas Tiles ---

@Composable
fun StreamTileIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(84.dp)) {
        val w = size.width
        val h = size.height

        // Roof triangle (classic dark charcoal)
        val roof = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.94f, h * 0.44f)
            lineTo(w * 0.80f, h * 0.44f)
            lineTo(w * 0.50f, h * 0.20f)
            lineTo(w * 0.20f, h * 0.44f)
            lineTo(w * 0.06f, h * 0.44f)
            close()
        }
        drawPath(roof, Color(0xFF333333))

        // White house frame outline
        drawRect(
            color = Color(0xFFE6E6E6),
            topLeft = Offset(w * 0.17f, h * 0.42f),
            size = Size(w * 0.66f, h * 0.46f)
        )
        drawRect(
            color = Color(0xFFFFFFFF),
            topLeft = Offset(w * 0.20f, h * 0.44f),
            size = Size(w * 0.60f, h * 0.42f)
        )
        drawRect(
            color = Color(0xFFCCCCCC),
            topLeft = Offset(w * 0.17f, h * 0.42f),
            size = Size(w * 0.66f, h * 0.46f),
            style = Stroke(width = w * 0.015f)
        )

        // Three iconic colored stream bars (red, blue, green)
        val rowY = listOf(h * 0.50f, h * 0.62f, h * 0.74f)
        val dotColors = listOf(GPlusRed, GPlusBlue, GPlusGreen)
        rowY.forEachIndexed { idx, y ->
            drawRect(
                color = dotColors[idx],
                topLeft = Offset(w * 0.26f, y),
                size = Size(w * 0.09f, h * 0.075f)
            )
            drawRect(
                color = dotColors[idx].copy(alpha = 0.82f),
                topLeft = Offset(w * 0.40f, y),
                size = Size(w * 0.34f, h * 0.075f)
            )
        }
    }
}

@Composable
fun HuddleTileIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(84.dp)) {
        val w = size.width
        val h = size.height

        // Dark charcoal backing shadow speech bubble
        val backPath = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = w * 0.08f,
                    top = h * 0.12f,
                    right = w * 0.86f,
                    bottom = h * 0.68f,
                    radiusX = w * 0.06f,
                    radiusY = w * 0.06f
                )
            )
        }
        drawPath(backPath, Color(0xFF3A3A3A))

        // Main green speech bubble
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF6FC048), GPlusGreen, GPlusGreenDark)),
            topLeft = Offset(w * 0.14f, h * 0.18f),
            size = Size(w * 0.76f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )

        // Tail
        val tail = Path().apply {
            moveTo(w * 0.34f, h * 0.70f)
            lineTo(w * 0.34f, h * 0.90f)
            lineTo(w * 0.54f, h * 0.70f)
            close()
        }
        drawPath(tail, GPlusGreenDark)
    }
}

@Composable
fun PhotosTileIcon(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(84.dp)
    ) {
        // Back tilted frame
        Box(
            modifier = Modifier
                .size(width = 68.dp, height = 56.dp)
                .rotate(-8f)
                .shadow(2.dp, RoundedCornerShape(2.dp))
                .background(PureWhite, RoundedCornerShape(2.dp))
                .border(1.dp, Color(0xFFCCCCCC), RoundedCornerShape(2.dp))
                .padding(5.dp)
                .background(Color(0xFF424242))
        )
        // Front Polaroid frame with classic green hills & sky
        Box(
            modifier = Modifier
                .size(width = 68.dp, height = 58.dp)
                .shadow(4.dp, RoundedCornerShape(2.dp))
                .background(PureWhite, RoundedCornerShape(2.dp))
                .border(1.dp, Color(0xFFBBBBBB), RoundedCornerShape(2.dp))
                .padding(start = 5.dp, end = 5.dp, top = 5.dp, bottom = 12.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF91C9F7), Color(0xFFDCEFFF))
                    )
                )
                drawCircle(
                    color = Color(0xFFFDFDFD),
                    radius = w * 0.12f,
                    center = Offset(w * 0.72f, h * 0.28f)
                )
                val hill1 = Path().apply {
                    moveTo(0f, h)
                    lineTo(w * 0.28f, h * 0.42f)
                    lineTo(w * 0.62f, h)
                    close()
                }
                val hill2 = Path().apply {
                    moveTo(w * 0.36f, h)
                    lineTo(w * 0.68f, h * 0.50f)
                    lineTo(w, h)
                    close()
                }
                drawPath(hill1, Color(0xFF59A836))
                drawPath(hill2, Color(0xFF7BC144))
            }
        }
    }
}

@Composable
fun CirclesTileIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(84.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round)

        // Interlocking 2011 Google+ rings (blue, red, green, charcoal)
        drawCircle(
            color = GPlusBlue,
            radius = w * 0.22f,
            center = Offset(w * 0.38f, h * 0.36f),
            style = stroke
        )
        drawCircle(
            color = GPlusRed,
            radius = w * 0.22f,
            center = Offset(w * 0.46f, h * 0.64f),
            style = stroke
        )
        drawCircle(
            color = Color(0xFF2D2D2D),
            radius = w * 0.16f,
            center = Offset(w * 0.64f, h * 0.54f),
            style = stroke
        )
        drawCircle(
            color = GPlusGreen,
            radius = w * 0.11f,
            center = Offset(w * 0.27f, h * 0.59f),
            style = stroke
        )
    }
}

@Composable
fun ProfileTileIcon(
    displayName: String,
    photoUrl: String?,
    avatarBase64: String?,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(84.dp)
            .padding(6.dp)
            .shadow(3.dp, RoundedCornerShape(3.dp))
            .background(PureWhite, RoundedCornerShape(3.dp))
            .border(1.dp, BevelBorder, RoundedCornerShape(3.dp))
            .padding(3.dp)
    ) {
        SquareAvatar(
            name = displayName,
            photoUrl = photoUrl,
            avatarBase64 = avatarBase64,
            size = 66.dp,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun PolaroidCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(2.dp),
        color = PureWhite,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, Color(0xFFD5D7DA)),
        modifier = modifier
    ) {
        Box(modifier = Modifier.padding(4.dp)) {
            content()
        }
    }
}
