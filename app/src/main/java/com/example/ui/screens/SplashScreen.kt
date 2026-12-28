package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.KebunLogoBadge
import com.example.ui.theme.BrandBrightEmerald
import com.example.ui.theme.BrandHeroEnd
import com.example.ui.theme.BrandHeroMid
import com.example.ui.theme.BrandHeroStart
import com.example.ui.theme.GoldDarkSecondary
import com.example.ui.theme.JetBrainsMono

@Composable
fun SplashScreen(
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    val logoScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.72f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 260f),
        label = "logoScale",
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "contentAlpha",
    )
    val loadingProgress by animateFloatAsState(
        targetValue = if (started) 1f else 0.08f,
        animationSpec = tween(durationMillis = 1550, easing = FastOutSlowInEasing),
        label = "loadingProgress",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseRadius by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseRadius",
    )
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ringRotation",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(BrandHeroStart, BrandHeroMid, BrandHeroEnd),
                    start = Offset(0f, 0f),
                    end = Offset(1100f, 2200f),
                )
            )
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onContinue,
            ),
    ) {
        // Decorative botanical geometric background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.43f)
            val baseR = size.minDimension * 0.28f

            // Subtle math coordinate grid lines
            val step = 56.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(
                    color = Color.White.copy(alpha = 0.04f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f,
                )
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(
                    color = Color.White.copy(alpha = 0.04f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f,
                )
                y += step
            }

            // Concentric radar / halo rings
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = baseR * pulseRadius,
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = GoldDarkSecondary.copy(alpha = 0.14f),
                radius = baseR * 1.48f,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = BrandBrightEmerald.copy(alpha = 0.12f),
                radius = baseR * 1.92f,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )

            // Orbiting golden dot
            val angleRad = Math.toRadians(ringRotation.toDouble())
            val orbitX = center.x + (baseR * 1.48f) * kotlin.math.cos(angleRad).toFloat()
            val orbitY = center.y + (baseR * 1.48f) * kotlin.math.sin(angleRad).toFloat()
            drawCircle(
                color = GoldDarkSecondary.copy(alpha = 0.85f),
                radius = 5.dp.toPx(),
                center = Offset(orbitX, orbitY),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 32.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top badge pill
            Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = CircleShape,
                modifier = Modifier.alpha(contentAlpha),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = GoldDarkSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "EXAMBROWSER MODE AMAN",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        letterSpacing = 1.1.sp,
                    )
                }
            }

            // Center emblem & brand
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .scale(logoScale)
                    .alpha(contentAlpha),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(144.dp)
                            .scale(pulseRadius * 0.96f)
                            .clip(RoundedCornerShape(42.dp))
                            .background(Color.White.copy(alpha = 0.12f)),
                    )
                    KebunLogoBadge(
                        size = 118.dp,
                        shape = RoundedCornerShape(32.dp),
                        backgroundColor = Color.White,
                        borderColor = GoldDarkSecondary.copy(alpha = 0.65f),
                        borderWidth = 2.5.dp,
                        innerPadding = 10.dp,
                        elevation = 16.dp,
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = "Kebun Ilmu",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "ExamBrowser • Portal LMS Ujian Aman",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )
            }

            // Bottom progress indicator
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(contentAlpha),
            ) {
                Box(
                    modifier = Modifier
                        .width(180.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(loadingProgress)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(GoldDarkSecondary, Color.White)
                                )
                            ),
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Menyiapkan ruang ujian...",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                    color = Color.White.copy(alpha = 0.78f),
                )
            }
        }
    }
}
