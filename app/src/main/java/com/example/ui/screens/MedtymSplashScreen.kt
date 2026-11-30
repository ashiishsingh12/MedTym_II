package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SilkyEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val SmoothInOut = CubicBezierEasing(0.42f, 0f, 0.22f, 1f)

@Composable
fun MedtymSplashScreen(
    isContentReady: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestContentReady by rememberUpdatedState(isContentReady)

    // Continuous 0f..1f timeline for the medicine capsules/tablet choreography
    val medicineTimeline = remember { Animatable(0f) }
    val pulseRing = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.58f) }
    val logoAlpha = remember { Animatable(0f) }
    val haloSweep = remember { Animatable(0f) }
    val textReveal = remember { Animatable(0f) }

    var revealCompleted by remember { mutableStateOf(false) }

    // Subtle breathing glow while waiting for initial backend snapshot (if still syncing)
    val idleTransition = rememberInfiniteTransition(label = "splash_halo_breath")
    val breathAlpha by idleTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_breath"
    )

    LaunchedEffect(Unit) {
        // Stage 1: Clean medicine animation first (continuous, kink-free motion)
        val logoStartJob = launch {
            delay(980L)
            launch {
                pulseRing.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 760, easing = LinearOutSlowInEasing)
                )
            }
            launch {
                logoAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 480, easing = LinearOutSlowInEasing)
                )
            }
            launch {
                logoScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 620, easing = SilkyEaseOut)
                )
            }
            launch {
                delay(120L)
                haloSweep.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 680, easing = SilkyEaseOut)
                )
            }
            delay(280L)
            textReveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = SilkyEaseOut)
            )
            delay(360L)
            revealCompleted = true
        }

        medicineTimeline.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1220, easing = SmoothInOut)
        )

        logoStartJob.join()

        // Stage 3: Wait smoothly for initial screen data if still loading (capped at 2.2s)
        if (!latestContentReady) {
            withTimeoutOrNull(2200L) {
                snapshotFlow { latestContentReady }.first { it }
            }
        }
        onFinished()
    }

    val colorScheme = MaterialTheme.colorScheme
    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            colorScheme.background,
            colorScheme.primaryContainer.copy(alpha = 0.24f),
            colorScheme.background
        )
    )

    val primaryColor = colorScheme.primary
    val tertiaryColor = colorScheme.tertiary
    val secondaryColor = colorScheme.secondary
    val capsuleCream = colorScheme.surface
    val capsuleShadow = colorScheme.onBackground.copy(alpha = 0.09f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("startup_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(240.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val t = medicineTimeline.value

                    // Map continuous t (0..1) into smooth entry -> orbit -> converge
                    val enter = (t / 0.36f).coerceIn(0f, 1f)
                    val enterEased = SilkyEaseOut.transform(enter)
                    val converge = ((t - 0.54f) / 0.46f).coerceIn(0f, 1f)
                    val convergeEased = FastOutSlowInEasing.transform(converge)

                    val pillAlpha = (enterEased * (1f - convergeEased)).coerceIn(0f, 1f)

                    // Calm radial backdrop glow
                    val glowStrength = (0.35f + 0.65f * enterEased).coerceIn(0f, 1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.13f * glowStrength),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension * 0.48f
                        ),
                        radius = size.minDimension * 0.48f,
                        center = center
                    )

                    // Expanding ripple ring as the pills merge into the logo
                    val ring = pulseRing.value
                    if (ring > 0f && ring < 1f) {
                        val ringRadius = 46.dp.toPx() + ring * 68.dp.toPx()
                        drawCircle(
                            color = primaryColor.copy(alpha = (1f - ring) * 0.36f),
                            radius = ringRadius,
                            center = center,
                            style = Stroke(width = 3.dp.toPx() * (1f - ring * 0.55f))
                        )
                    }

                    // Sweeping circular halo ring around the revealed logo
                    val sweep = haloSweep.value
                    if (sweep > 0f) {
                        val arcDiameter = 136.dp.toPx()
                        val topLeft = Offset(
                            center.x - arcDiameter / 2f,
                            center.y - arcDiameter / 2f
                        )
                        val haloAlphaFactor = if (revealCompleted) breathAlpha else 1f
                        drawArc(
                            color = primaryColor.copy(alpha = 0.14f * logoAlpha.value),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(arcDiameter, arcDiameter),
                            style = Stroke(width = 2.8.dp.toPx())
                        )
                        drawArc(
                            color = primaryColor.copy(alpha = 0.85f * logoAlpha.value * haloAlphaFactor),
                            startAngle = -90f,
                            sweepAngle = 360f * sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(arcDiameter, arcDiameter),
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Stage 1: Medicine capsules, scored tablet & subtle medical cross
                    if (pillAlpha > 0.01f) {
                        val baseOrbitRadius = 74.dp.toPx()
                        val currentRadius =
                            (baseOrbitRadius + (1f - enterEased) * 42.dp.toPx()) * (1f - convergeEased)
                        val orbitRad = t * 1.85f * PI.toFloat()
                        val pillScale = (0.72f + 0.28f * enterEased) * (1f - convergeEased * 0.65f)

                        // Capsule 1 (Clinical Teal + White)
                        val angle1 = -2.35f + orbitRad
                        drawCapsulePill(
                            center = Offset(
                                x = center.x + cos(angle1) * currentRadius,
                                y = center.y + sin(angle1) * currentRadius
                            ),
                            widthPx = 44.dp.toPx(),
                            heightPx = 20.dp.toPx(),
                            rotationDeg = -28f + t * 145f,
                            scale = pillScale,
                            alpha = pillAlpha,
                            primaryHalf = primaryColor,
                            secondaryHalf = capsuleCream,
                            shadowColor = capsuleShadow
                        )

                        // Capsule 2 (Medical Sage + White)
                        val angle2 = 0.78f + orbitRad
                        drawCapsulePill(
                            center = Offset(
                                x = center.x + cos(angle2) * currentRadius,
                                y = center.y + sin(angle2) * currentRadius
                            ),
                            widthPx = 40.dp.toPx(),
                            heightPx = 18.dp.toPx(),
                            rotationDeg = 26f + t * 120f,
                            scale = pillScale,
                            alpha = pillAlpha,
                            primaryHalf = tertiaryColor,
                            secondaryHalf = capsuleCream,
                            shadowColor = capsuleShadow
                        )

                        // Scored Round Tablet (Slate Blue + Cream)
                        val angle3 = -0.78f + orbitRad
                        drawScoredTablet(
                            center = Offset(
                                x = center.x + cos(angle3) * (currentRadius * 0.94f),
                                y = center.y + sin(angle3) * (currentRadius * 0.94f)
                            ),
                            radiusPx = 14.dp.toPx(),
                            rotationDeg = 18f + t * 130f,
                            scale = pillScale,
                            alpha = pillAlpha,
                            tabletColor = secondaryColor,
                            rimColor = capsuleCream,
                            shadowColor = capsuleShadow
                        )

                        // Subtle Mini Medical Cross Badge
                        val angle4 = 2.35f + orbitRad
                        drawMiniMedicalCross(
                            center = Offset(
                                x = center.x + cos(angle4) * (currentRadius * 0.92f),
                                y = center.y + sin(angle4) * (currentRadius * 0.92f)
                            ),
                            sizePx = 16.dp.toPx(),
                            rotationDeg = -15f + t * 90f,
                            scale = pillScale,
                            alpha = pillAlpha,
                            crossColor = primaryColor,
                            badgeColor = capsuleCream,
                            shadowColor = capsuleShadow
                        )
                    }
                }

                // Stage 2: Smooth App Logo Reveal
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colorScheme.primaryContainer,
                    border = BorderStroke(
                        width = 1.5.dp,
                        color = colorScheme.primary.copy(alpha = 0.25f)
                    ),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .size(108.dp)
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value)
                        .testTag("splash_logo_badge")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_medtime_foreground),
                        contentDescription = "Medtym app logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val reveal = textReveal.value
            val slideUpOffset = ((1f - reveal) * 14f).dp

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .alpha(reveal)
                    .offset(y = slideUpOffset)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 34.sp,
                        letterSpacing = 0.6.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onBackground,
                    modifier = Modifier.testTag("splash_app_title")
                )

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .width((38f * reveal.coerceAtLeast(0.1f)).dp)
                        .height(3.5.dp)
                        .background(
                            color = colorScheme.primary,
                            shape = CircleShape
                        )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Your Daily Dose, On Time",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun DrawScope.drawCapsulePill(
    center: Offset,
    widthPx: Float,
    heightPx: Float,
    rotationDeg: Float,
    scale: Float,
    alpha: Float,
    primaryHalf: Color,
    secondaryHalf: Color,
    shadowColor: Color
) {
    withTransform({
        translate(left = center.x, top = center.y)
        rotate(degrees = rotationDeg, pivot = Offset.Zero)
        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
    }) {
        val halfW = widthPx / 2f
        val halfH = heightPx / 2f
        val corner = CornerRadius(halfH, halfH)

        drawRoundRect(
            color = shadowColor.copy(alpha = shadowColor.alpha * alpha),
            topLeft = Offset(-halfW + 1.5.dp.toPx(), -halfH + 3.dp.toPx()),
            size = Size(widthPx, heightPx),
            cornerRadius = corner
        )

        val capsulePath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(-halfW, -halfH, halfW, halfH),
                    cornerRadius = corner
                )
            )
        }

        clipPath(capsulePath) {
            drawRect(
                color = primaryHalf.copy(alpha = alpha),
                topLeft = Offset(-halfW, -halfH),
                size = Size(halfW, heightPx)
            )
            drawRect(
                color = secondaryHalf.copy(alpha = alpha),
                topLeft = Offset(0f, -halfH),
                size = Size(halfW, heightPx)
            )
            drawLine(
                color = primaryHalf.copy(alpha = 0.25f * alpha),
                start = Offset(0f, -halfH),
                end = Offset(0f, halfH),
                strokeWidth = 1.dp.toPx()
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.36f * alpha),
                topLeft = Offset(-halfW * 0.72f, -halfH * 0.65f),
                size = Size(widthPx * 0.65f, heightPx * 0.28f),
                cornerRadius = CornerRadius(halfH * 0.3f, halfH * 0.3f)
            )
        }

        drawRoundRect(
            color = primaryHalf.copy(alpha = 0.32f * alpha),
            topLeft = Offset(-halfW, -halfH),
            size = Size(widthPx, heightPx),
            cornerRadius = corner,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

private fun DrawScope.drawScoredTablet(
    center: Offset,
    radiusPx: Float,
    rotationDeg: Float,
    scale: Float,
    alpha: Float,
    tabletColor: Color,
    rimColor: Color,
    shadowColor: Color
) {
    withTransform({
        translate(left = center.x, top = center.y)
        rotate(degrees = rotationDeg, pivot = Offset.Zero)
        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
    }) {
        drawCircle(
            color = shadowColor.copy(alpha = shadowColor.alpha * alpha),
            radius = radiusPx,
            center = Offset(1.dp.toPx(), 2.5.dp.toPx())
        )
        drawCircle(
            color = rimColor.copy(alpha = alpha),
            radius = radiusPx,
            center = Offset.Zero
        )
        drawCircle(
            color = tabletColor.copy(alpha = 0.88f * alpha),
            radius = radiusPx * 0.78f,
            center = Offset.Zero
        )
        drawLine(
            color = rimColor.copy(alpha = 0.90f * alpha),
            start = Offset(-radiusPx * 0.56f, 0f),
            end = Offset(radiusPx * 0.56f, 0f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = tabletColor.copy(alpha = 0.4f * alpha),
            radius = radiusPx,
            center = Offset.Zero,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

private fun DrawScope.drawMiniMedicalCross(
    center: Offset,
    sizePx: Float,
    rotationDeg: Float,
    scale: Float,
    alpha: Float,
    crossColor: Color,
    badgeColor: Color,
    shadowColor: Color
) {
    withTransform({
        translate(left = center.x, top = center.y)
        rotate(degrees = rotationDeg, pivot = Offset.Zero)
        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
    }) {
        val radius = sizePx * 0.72f
        drawCircle(
            color = shadowColor.copy(alpha = shadowColor.alpha * alpha),
            radius = radius,
            center = Offset(1.dp.toPx(), 2.dp.toPx())
        )
        drawCircle(
            color = badgeColor.copy(alpha = alpha),
            radius = radius,
            center = Offset.Zero
        )
        drawCircle(
            color = crossColor.copy(alpha = 0.25f * alpha),
            radius = radius,
            center = Offset.Zero,
            style = Stroke(width = 1.dp.toPx())
        )
        val arm = sizePx * 0.36f
        val thickness = sizePx * 0.20f
        drawLine(
            color = crossColor.copy(alpha = alpha),
            start = Offset(-arm, 0f),
            end = Offset(arm, 0f),
            strokeWidth = thickness,
            cap = StrokeCap.Round
        )
        drawLine(
            color = crossColor.copy(alpha = alpha),
            start = Offset(0f, -arm),
            end = Offset(0f, arm),
            strokeWidth = thickness,
            cap = StrokeCap.Round
        )
    }
}
