package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import kotlinx.coroutines.delay

@Composable
fun LoadingScreen(
    onFinished: () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val entrance = remember { Animatable(0f) }
    val coverOpen = remember { Animatable(0f) }
    val pageFlip1 = remember { Animatable(0f) }
    val density = LocalDensity.current.density

    LaunchedEffect(Unit) {
        entrance.animateTo(1f, animationSpec = tween(600, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2850, easing = FastOutSlowInEasing),
        )
        delay(300L)
        onFinished()
    }

    // Smoothly tilt and slightly flip the hardcover book cover in real 3D perspective
    LaunchedEffect(Unit) {
        delay(650L)
        coverOpen.animateTo(1f, animationSpec = tween(950, easing = FastOutSlowInEasing))
        pageFlip1.animateTo(1f, animationSpec = tween(700, easing = FastOutSlowInEasing))
        coverOpen.animateTo(0f, animationSpec = tween(700, easing = FastOutSlowInEasing))
    }

    val infiniteTransition = rememberInfiniteTransition(label = "book_idle")
    val gentleFloat by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "book_float",
    )

    val percent = (progress.value * 100).toInt().coerceIn(0, 100)
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.ic_book_logo_fg) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF3ECDC),
                        Color(0xFFFAF7F0),
                        Color(0xFFEDE4D0),
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("loading_screen"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
        ) {
            // Crisp 3D Top-Down Hardcover Book Hero
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(236.dp)
                    .graphicsLayer {
                        cameraDistance = 14f * density
                        translationY = gentleFloat + (1f - entrance.value) * 24f
                        rotationX = 4f + coverOpen.value * 4f
                        rotationY = -5f + coverOpen.value * 10f
                        val scale = 0.88f + 0.12f * entrance.value
                        scaleX = scale
                        scaleY = scale
                        alpha = entrance.value
                    },
            ) {
                // Realistic stacked cream pages right behind the cover (revealed during subtle 3D tilt)
                Box(
                    modifier = Modifier
                        .size(width = 160.dp, height = 198.dp)
                        .offset(x = 4.dp, y = 4.dp)
                        .shadow(elevation = 16.dp, shape = RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFFFDF7))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val lineColor = Color(0xFFD5CCB8)
                        for (i in 0 until 7) {
                            val y = size.height * (0.20f + i * 0.10f)
                            drawRoundRect(
                                color = lineColor,
                                topLeft = Offset(size.width * 0.16f, y),
                                size = Size(size.width * 0.68f, 3.dp.toPx()),
                                cornerRadius = CornerRadius(2.dp.toPx()),
                            )
                        }
                    }
                }

                // Flipping translucent cream page inside
                if (coverOpen.value > 0.05f) {
                    Box(
                        modifier = Modifier
                            .size(width = 156.dp, height = 194.dp)
                            .graphicsLayer {
                                cameraDistance = 12f * density
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                rotationY = -125f * pageFlip1.value * coverOpen.value
                                alpha = (coverOpen.value * 0.92f).coerceIn(0f, 1f)
                            }
                            .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                            .background(Color(0xFFFAF5E8))
                    )
                }

                // Main Book Cover Logo (exact matching English Learner hardcover book!)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    shadowElevation = 14.dp,
                    color = Color(0xFFF3ECDC),
                    modifier = Modifier
                        .size(214.dp)
                        .graphicsLayer {
                            cameraDistance = 16f * density
                            transformOrigin = TransformOrigin(0.18f, 0.5f)
                            rotationY = -28f * coverOpen.value
                        },
                ) {
                    AsyncImage(
                        model = R.drawable.ic_book_logo_fg,
                        contentDescription = stringResource(R.string.app_name),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                ),
                color = Color(0xFF1A3472),
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(30.dp))

            Text(
                text = "${stringResource(R.string.loading_label)} $percent%",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF5A5346),
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Clean royal-blue to gold progress bar matching the book cover & ribbon
            Box(
                modifier = Modifier
                    .width(228.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFDDD3BE))
                    .testTag("loading_progress_bar"),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF1B3C87),
                                    Color(0xFF2D55AD),
                                    Color(0xFFC99B3B),
                                )
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.developer_credit),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp,
                ),
                color = Color(0xFF1A3472),
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("loading_developer_credit"),
            )
        }
    }
}
