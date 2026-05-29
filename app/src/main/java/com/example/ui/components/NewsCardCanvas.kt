package com.example.ui.components

import android.graphics.ColorMatrixColorFilter
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.NewsCard
import kotlin.math.roundToInt
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewsCardCanvas(
    newsCard: NewsCard,
    modifier: Modifier = Modifier,
    isAnimated: Boolean = true,
    showSafeZones: Boolean = false,
    onElementDragged: (String, Float, Float) -> Unit = { _, _, _ -> }
) {
    // 1. Calculate dynamic aspect ratio based on social preset
    val aspectRatio = when (newsCard.layoutPreset) {
        "FACEBOOK_POST", "TWITTER_X" -> 16f / 9f
        "INSTAGRAM_SQUARE" -> 1f
        "INSTAGRAM_PORTRAIT" -> 4f / 5f
        "INSTAGRAM_STORY" -> 9f / 16f
        "YOUTUBE_THUMBNAIL" -> 16f / 9f
        else -> 16f / 9f
    }

    // 2. Base Animations
    val infiniteTransition = rememberInfiniteTransition(label = "canvas_effects")
    
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "pulse"
    )

    val zoomScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ), label = "visual_zoom"
    )

    // Parse Colors
    val cardBg = remember(newsCard.cardBgColor) { safeParseColor(newsCard.cardBgColor, Color(0xFF0F0F12)) }
    val cardAccent = remember(newsCard.cardAccentColor) { safeParseColor(newsCard.cardAccentColor, Color(0xFFFF5722)) }
    val badgeBg = remember(newsCard.badgeBgColor) { safeParseColor(newsCard.badgeBgColor, Color(0xFFE50914)) }
    val badgeText = remember(newsCard.badgeTextColor) { safeParseColor(newsCard.badgeTextColor, Color.White) }
    val categoryBg = remember(newsCard.categoryBgColor) { safeParseColor(newsCard.categoryBgColor, Color(0xFF1F1F23)) }
    val categoryTextColor = remember(newsCard.categoryTextColor) { safeParseColor(newsCard.categoryTextColor, Color(0xFF00FFCC)) }
    val headlineStartColor = remember(newsCard.headlineGradientStart) { safeParseColor(newsCard.headlineGradientStart, Color.White) }
    val headlineEndColor = remember(newsCard.headlineGradientEnd) { safeParseColor(newsCard.headlineGradientEnd, Color.White) }

    // Color Filters
    val colorFilter = remember(newsCard.imageFilter, newsCard.imageBrightness, newsCard.imageContrast) {
        getComposeColorFilter(newsCard.imageFilter, newsCard.imageBrightness, newsCard.imageContrast)
    }

    val finalImgScale = if (isAnimated && newsCard.templateId == "dark_cinematic") zoomScale else 1.0f

    Box(
        modifier = modifier
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(12.dp))
            .background(cardBg)
            .testTag("news_card_render_canvas")
            .drawBehind {
                // If border glow is enabled
                if (newsCard.enableBorderGlow) {
                    val brush = Brush.linearGradient(
                        colors = if (isAnimated) {
                            listOf(cardAccent.copy(alpha = pulseGlow), Color.Transparent, cardAccent.copy(alpha = 1f - pulseGlow))
                        } else {
                            listOf(cardAccent, Color.Transparent, cardAccent)
                        },
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )
                    drawRect(brush = brush, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f))
                }
            }
    ) {
        // LAYER 1: Background photo with filters or glassmorphic blurs
        AsyncImage(
            model = newsCard.imageUrl,
            contentDescription = "Background News Context Image",
            contentScale = ContentScale.Crop,
            colorFilter = colorFilter,
            modifier = Modifier
                .fillMaxSize()
                .blur(if (newsCard.bgBlur > 0f) newsCard.bgBlur.dp else 0.dp)
                .graphicsLayer(
                    scaleX = finalImgScale,
                    scaleY = finalImgScale
                )
        )

        // LAYER 2: Editorial Dark Gradient overlay (Dynamic visibility)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = newsCard.overlayIntensity * 0.4f),
                            Color.Black.copy(alpha = newsCard.overlayIntensity * 0.2f),
                            Color.Black.copy(alpha = newsCard.overlayIntensity * 0.95f)
                        )
                    )
                )
        )

        // LAYER 3: Noise Texture Canvas simulation (Simulates premium analog layout style requested)
        if (newsCard.enableNoise) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val noiseAlpha = 0.05f
                for (i in 0..120) {
                    val x = Random.nextFloat() * size.width
                    val y = Random.nextFloat() * size.height
                    val radius = Random.nextFloat() * 1.5f + 0.5f
                    drawCircle(
                        color = Color.White.copy(alpha = noiseAlpha),
                        radius = radius,
                        center = Offset(x, y)
                    )
                }
            }
        }

        // LAYER 4: Dynamic Grid Layout Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // -- TOP HEADER ROW (Watermarks / Logos) --
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset {
                        IntOffset(
                            newsCard.logoXOffset.roundToInt(),
                            newsCard.logoYOffset.roundToInt()
                        )
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onElementDragged("logo", dragAmount.x, dragAmount.y)
                        }
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Logo Placement
                if (newsCard.showLogo) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(cardAccent, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = newsCard.logoText,
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        )
                    }
                }

                // Breaking Live Pulse Indicator
                if (newsCard.showBreakingBadge) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(badgeBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(
                                    if (isAnimated) badgeText.copy(alpha = pulseGlow) else badgeText,
                                    CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (newsCard.templateId == "bangla_newsprint" || newsCard.categoryTag.contains(Regex("[ক-য়]"))) 
                                "ব্রেকিং নিউজ" else "BREAKING ALERT",
                            style = TextStyle(
                                color = badgeText,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                        )
                    }
                }
            }

            // -- INNER MAIN CONTAINER --
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset {
                        IntOffset(
                            newsCard.headlineXOffset.roundToInt(),
                            newsCard.headlineYOffset.roundToInt()
                        )
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onElementDragged("headline", dragAmount.x, dragAmount.y)
                        }
                    }
            ) {
                // Category Tag
                if (newsCard.showCategory && newsCard.categoryTag.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(categoryBg)
                            .border(1.dp, categoryTextColor.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = newsCard.categoryTag.uppercase(),
                            style = TextStyle(
                                color = categoryTextColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Dynamic News Headline with Optional Gradient Brush
                if (newsCard.showHeadline && newsCard.headline.isNotBlank()) {
                    val brush = if (newsCard.useGradientHeadline) {
                        Brush.linearGradient(
                            colors = listOf(headlineStartColor, headlineEndColor)
                        )
                    } else {
                        SolidColor(safeParseColor(newsCard.headlineColor, Color.White))
                    }

                    Text(
                        text = newsCard.headline,
                        style = TextStyle(
                            fontSize = newsCard.headlineFontSize.sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = (newsCard.headlineFontSize * 1.35f).sp,
                            brush = brush
                        ),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                // Subheadline
                if (newsCard.showSubheadline && newsCard.subheadline.isNotBlank()) {
                    Text(
                        text = newsCard.subheadline,
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = newsCard.subheadlineFontSize.sp,
                            lineHeight = (newsCard.subheadlineFontSize * 1.4f).sp,
                            fontWeight = FontWeight.Normal,
                            fontStyle = FontStyle.Italic
                        ),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Glassmorphic metadata box: Reporter name and source
                if (newsCard.showReporter || newsCard.showLocation || newsCard.showSource) {
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (newsCard.showReporter && newsCard.reporterName.isNotBlank()) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Reporter",
                                    tint = cardAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = newsCard.reporterName,
                                    style = TextStyle(
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                if (newsCard.showLocation && newsCard.locationLabel.isNotBlank()) {
                                    Text(
                                        text = " • ",
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            if (newsCard.showLocation && newsCard.locationLabel.isNotBlank()) {
                                Icon(
                                    imageVector = Icons.Default.Place,
                                    contentDescription = "Location",
                                    tint = Color.LightGray,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = newsCard.locationLabel,
                                    style = TextStyle(
                                        color = Color.LightGray,
                                        fontSize = 10.sp
                                    )
                                )
                            }
                        }

                        if (newsCard.showSource && newsCard.sourceText.isNotBlank()) {
                            Text(
                                text = newsCard.sourceText,
                                style = TextStyle(
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                    }
                }
            }

            // -- BOTTOM BAR (Safe Watermark, date, QR code, handles) --
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Date & Social tag
                Column {
                    if (newsCard.showDate && newsCard.dateText.isNotBlank()) {
                        Text(
                            text = newsCard.dateText,
                            style = TextStyle(
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    if (newsCard.showSocialHandle && newsCard.socialHandle.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Social Logo",
                                tint = cardAccent,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = newsCard.socialHandle,
                                style = TextStyle(
                                    color = cardAccent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                // Brand Watermark and simulated QR block
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (newsCard.showWatermark && newsCard.watermarkText.isNotBlank()) {
                        Text(
                            text = newsCard.watermarkText,
                            style = TextStyle(
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Light,
                                letterSpacing = 2.sp
                            )
                        )
                    }

                    if (newsCard.showQrCode && newsCard.qrCodeText.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        // Draw high-tech QR square simulation
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(Color.White, RoundedCornerShape(3.dp))
                                .border(1.dp, Color.Black.copy(0.1f))
                                .padding(2.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                // Draw pixel grids that look like a QR code
                                val steps = 6
                                val stepW = size.width / steps
                                val stepH = size.height / steps
                                
                                for (row in 0 until steps) {
                                    for (col in 0 until steps) {
                                        // Corners are always dark in QR code blocks
                                        val isCorner = (row < 2 && col < 2) || (row >= steps - 2 && col < 2) || (row < 2 && col >= steps - 2)
                                        val isRandomFill = Random(row * 23 + col * 91).nextBoolean()
                                        if (isCorner || isRandomFill) {
                                            drawRect(
                                                color = Color.Black,
                                                topLeft = Offset(col * stepW, row * stepH),
                                                size = androidx.compose.ui.geometry.Size(stepW, stepH)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Safe Zone Overlays to support Social Guidelines
        if (showSafeZones) {
            SafeZoneGuides(newsCard.layoutPreset)
        }
    }
}

@Composable
fun SafeZoneGuides(preset: String) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeStyle = androidx.compose.ui.graphics.drawscope.Stroke(
            width = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        )

        // Draw dotted lines for 90% action safe boundaries
        val marginX = size.width * 0.05f
        val marginY = size.height * 0.05f

        drawRect(
            color = Color.Cyan.copy(alpha = 0.6f),
            topLeft = Offset(marginX, marginY),
            size = androidx.compose.ui.geometry.Size(size.width - 2 * marginX, size.height - 2 * marginY),
            style = strokeStyle
        )

        // Text banner guides for Stories
        if (preset == "INSTAGRAM_STORY") {
            // Draw indicators representing bottom swipe up or top story details
            val topBarSafe = size.height * 0.15f
            val bottomSwipeSafe = size.height * 0.18f

            drawLine(
                color = Color.Red.copy(alpha = 0.5f),
                start = Offset(0f, topBarSafe),
                end = Offset(size.width, topBarSafe),
                strokeWidth = 3f
            )

            drawLine(
                color = Color.Red.copy(alpha = 0.5f),
                start = Offset(0f, size.height - bottomSwipeSafe),
                end = Offset(size.width, size.height - bottomSwipeSafe),
                strokeWidth = 3f
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .background(Color.Cyan.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = "🛡️ SOCIAL SAFE ZONE ACTIVE",
                color = Color(0xFF11111E),
                fontSize = 8.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

// Color Hex parser with fallback protection
fun safeParseColor(hex: String, fallback: Color): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: Exception) {
        fallback
    }
}

// Generate premium color filters for news photos
private fun getComposeColorFilter(filter: String, brightness: Float, contrast: Float): ColorFilter? {
    // Generate a brightness/contrast matrix
    // Contrast matrix:
    // Scale factor is: contrast
    // Offset is: 128 * (1 - contrast) + (brightness - 1) * 255
    val c = contrast
    val bOffset = (brightness - 1f) * 255f + 128f * (1f - c)

    val baseMatrix = floatArrayOf(
        c, 0f, 0f, 0f, bOffset,
        0f, c, 0f, 0f, bOffset,
        0f, 0f, c, 0f, bOffset,
        0f, 0f, 0f, 1f, 0f
    )

    val finalMatrix = when (filter) {
        "MONOCHROME" -> {
            // Grayscale multiplier matrix
            val gray = floatArrayOf(
                0.299f, 0.587f, 0.114f, 0f, 0f,
                0.299f, 0.587f, 0.114f, 0f, 0f,
                0.299f, 0.587f, 0.114f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
            multiplyMatrices(baseMatrix, gray)
        }
        "BENGAL_GOLD" -> {
            // Sepia warm golden multiplier matrix
            val gold = floatArrayOf(
                0.393f, 0.769f, 0.189f, 0f, 30f,
                0.349f, 0.686f, 0.168f, 0f, 5f,
                0.272f, 0.534f, 0.131f, 0f, -20f,
                0f, 0f, 0f, 1f, 0f
            )
            multiplyMatrices(baseMatrix, gold)
        }
        "CINEMATIC" -> {
            // Moody teal/orange shadow multiplier matrix
            val cinematic = floatArrayOf(
                1.05f, 0f, 0f, 0f, 10f,
                0f, 0.95f, 0f, 0f, 0f,
                0f, 0f, 0.90f, 0f, -10f,
                0f, 0f, 0f, 1f, 0f
            )
            multiplyMatrices(baseMatrix, cinematic)
        }
        "COLD" -> {
            // Cool deep blue shadow multiplier matrix
            val cold = floatArrayOf(
                0.90f, 0f, 0f, 0f, -15f,
                0f, 0.95f, 0f, 0f, -5f,
                0f, 0f, 1.15f, 0f, 15f,
                0f, 0f, 0f, 1f, 0f
            )
            multiplyMatrices(baseMatrix, cold)
        }
        "VINTAGE" -> {
            // Washy vintage low-saturation look
            val vintage = floatArrayOf(
                0.95f, 0.05f, 0f, 0f, 15f,
                0f, 0.85f, 0.15f, 0f, 5f,
                0.05f, 0.10f, 0.75f, 0f, -10f,
                0f, 0f, 0f, 1f, 0f
            )
            multiplyMatrices(baseMatrix, vintage)
        }
        else -> baseMatrix
    }

    return ColorFilter.colorMatrix(ColorMatrix(finalMatrix))
}

private fun multiplyMatrices(a: FloatArray, b: FloatArray): FloatArray {
    val result = FloatArray(20)
    for (i in 0 until 4) {
        for (j in 0 until 5) {
            var sum = 0f
            for (k in 0 until 4) {
                sum += a[i * 5 + k] * b[k * 5 + j]
            }
            if (j == 4) {
                // Add the offset part translation
                sum += a[i * 5 + 4]
            }
            result[i * 5 + j] = sum
        }
    }
    return result
}
