package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AbyssalTypography
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ArcaneViolet
import com.example.ui.theme.Bone
import com.example.ui.theme.BoneMuted
import com.example.ui.theme.CinzelDecorativeFamily
import com.example.ui.theme.Crimson
import com.example.ui.theme.HotMagenta
import com.example.ui.theme.ManaCyan
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SplashEmber(
    val x: Float,
    val speed: Float,
    val phase: Float,
    val size: Float,
    val kind: Int,
)

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
) {
    val reveal = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val sheenSweep = remember { Animatable(-0.4f) }
    val flashPulse = remember { Animatable(0f) }

    val inf = rememberInfiniteTransition(label = "splash_fx")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Restart),
        label = "ring_spin",
    )
    val emberT by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7500, easing = LinearEasing), RepeatMode.Restart),
        label = "embers",
    )
    val pulse by inf.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )

    val embers = remember {
        List(48) { idx ->
            SplashEmber(
                x = ((idx * 41 + 17) % 100) / 100f,
                speed = 0.45f + (idx % 6) * 0.22f,
                phase = (idx * 0.11f) % 1f,
                size = 1.6f + (idx % 4) * 1.15f,
                kind = idx % 3,
            )
        }
    }

    LaunchedEffect(Unit) {
        reveal.animateTo(1f, tween(1300, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(450)
        flashPulse.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        flashPulse.animateTo(0f, tween(520))
    }
    LaunchedEffect(Unit) {
        delay(500)
        titleAlpha.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
        sheenSweep.animateTo(1.4f, tween(1100, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssNavy)
            .testTag("splash_screen")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onFinished() },
    ) {
        // 1. Key Art Portal Cathedral Background with slow cinematic push-in zoom
        Image(
            painter = painterResource(R.drawable.img_splash_portal_1797476508611),
            contentDescription = "Abyssal Gate Portal",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val sc = 1.02f + 0.10f * reveal.value
                    scaleX = sc
                    scaleY = sc
                },
        )

        // Atmospheric Vignette + Lower Title Contrast Wash
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x55060912),
                            Color(0x220A0E17),
                            Color(0xBB070A12),
                        )
                    )
                ),
        )

        // 2. Animated Arcane Summoning Rings, Portal Burst, Soul Wisps & Additive Embers
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val portalCenter = Offset(w * 0.50f, h * 0.44f)
            val baseR = h * 0.34f * (0.4f + 0.6f * reveal.value)

            // Central Abyssal Vortex Glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ArcaneViolet.copy(alpha = 0.42f * pulse),
                        HotMagenta.copy(alpha = 0.22f * pulse),
                        AntiqueGold.copy(alpha = 0.10f),
                        Color.Transparent,
                    ),
                    center = portalCenter,
                    radius = baseR * 1.45f,
                ),
                center = portalCenter,
                radius = baseR * 1.45f,
                blendMode = BlendMode.Plus,
            )

            // Rotating Outer Golden Sigil Ring
            rotate(degrees = spin, pivot = portalCenter) {
                drawCircle(
                    color = AntiqueGold.copy(alpha = 0.62f * reveal.value),
                    center = portalCenter,
                    radius = baseR,
                    style = Stroke(width = 2.2.dp.toPx()),
                )
                drawCircle(
                    color = ArcaneViolet.copy(alpha = 0.48f * reveal.value),
                    center = portalCenter,
                    radius = baseR * 0.86f,
                    style = Stroke(width = 1.4.dp.toPx()),
                )
                for (i in 0 until 8) {
                    val ang = i * (PI / 4.0)
                    val p1 = Offset(
                        portalCenter.x + (cos(ang) * baseR * 0.86f).toFloat(),
                        portalCenter.y + (sin(ang) * baseR * 0.86f).toFloat(),
                    )
                    val p2 = Offset(
                        portalCenter.x + (cos(ang) * baseR * 1.04f).toFloat(),
                        portalCenter.y + (sin(ang) * baseR * 1.04f).toFloat(),
                    )
                    drawLine(AntiqueGold.copy(alpha = 0.78f * reveal.value), p1, p2, 2.dp.toPx())
                    drawCircle(
                        color = if (i % 2 == 0) ManaCyan else HotMagenta,
                        radius = 3.2.dp.toPx(),
                        center = p2,
                        blendMode = BlendMode.Plus,
                    )
                }
            }

            // Counter-rotating Inner Rune Star
            rotate(degrees = -spin * 1.4f, pivot = portalCenter) {
                val rIn = baseR * 0.68f
                val hex = Path()
                for (i in 0 until 6) {
                    val a = i * (PI / 3.0)
                    val pt = Offset(
                        portalCenter.x + (cos(a) * rIn).toFloat(),
                        portalCenter.y + (sin(a) * rIn).toFloat(),
                    )
                    if (i == 0) hex.moveTo(pt.x, pt.y) else hex.lineTo(pt.x, pt.y)
                }
                hex.close()
                drawPath(hex, AntiqueGold.copy(alpha = 0.42f * reveal.value), style = Stroke(1.5.dp.toPx()))
            }

            // Rising Additive Embers & Spectral Soul Wisps
            embers.forEach { e ->
                val yn = 1f - ((emberT * e.speed + e.phase) % 1f)
                val sway = sin((emberT * 2f * PI + e.phase * 14f).toDouble()).toFloat() * 24f
                val ex = e.x * w + sway
                val ey = yn * h
                val col = when (e.kind) {
                    0 -> AntiqueGold
                    1 -> ManaCyan
                    else -> Crimson
                }
                val alpha = (1f - yn * 0.45f) * 0.85f
                drawCircle(
                    color = col.copy(alpha = alpha * 0.35f),
                    radius = (e.size * 2.5f).dp.toPx(),
                    center = Offset(ex, ey),
                    blendMode = BlendMode.Plus,
                )
                drawCircle(
                    color = col.copy(alpha = alpha),
                    radius = e.size.dp.toPx(),
                    center = Offset(ex, ey),
                    blendMode = BlendMode.Plus,
                )
            }

            // Ignition Flash Surge when Title Locks In
            if (flashPulse.value > 0.01f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.55f * flashPulse.value),
                            AntiqueGold.copy(alpha = 0.35f * flashPulse.value),
                            Color.Transparent,
                        ),
                        center = portalCenter,
                        radius = w * 0.45f,
                    ),
                    center = portalCenter,
                    radius = w * 0.45f,
                    blendMode = BlendMode.Plus,
                )
            }

            // Metallic light sweep across emblem zone
            val sweepX = w * sheenSweep.value
            if (sheenSweep.value in -0.2f..1.2f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, AntiqueGold.copy(alpha = 0.22f), Color.Transparent),
                        startX = sweepX - 140f,
                        endX = sweepX + 140f,
                    ),
                    topLeft = Offset(0f, h * 0.54f),
                    size = Size(w, h * 0.36f),
                    blendMode = BlendMode.Plus,
                )
            }
        }

        // 3. Staged Gothic Title Emblem + Subtitle + Interactive TAP TO ENTER Plinth
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha.value
                    translationY = (1f - titleAlpha.value) * 24f
                },
            ) {
                Text(
                    text = "ABYSSAL GATE",
                    style = AbyssalTypography.displayLarge.copy(
                        fontSize = 56.sp,
                        lineHeight = 60.sp,
                        color = AntiqueGold,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.92f),
                            offset = Offset(0f, 6f),
                            blurRadius = 14f,
                        ),
                    ),
                )

                // Ornamental Gold Expansion Line
                Box(
                    modifier = Modifier
                        .width(340.dp * titleAlpha.value)
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, AntiqueGold, Color.White, AntiqueGold, Color.Transparent)
                            )
                        ),
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "THE LADDER NEVER ENDS  ·  NOTHING IS CAPPED",
                    style = AbyssalTypography.labelLarge.copy(
                        fontFamily = CinzelDecorativeFamily,
                        fontSize = 11.sp,
                        letterSpacing = 2.6.sp,
                        color = Bone,
                        fontWeight = FontWeight.Bold,
                        shadow = Shadow(Color.Black, Offset(0f, 3f), 8f),
                    ),
                )

                Spacer(Modifier.height(14.dp))

                // Interactive Frosted-Gold TAP TO ENTER Plinth
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .width(240.dp)
                        .graphicsLayer { alpha = 0.72f + 0.28f * pulse }
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0x88141A28), Color(0xBB20172A), Color(0x88141A28))
                            ),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                        )
                        .clickable { onFinished() }
                        .testTag("splash_enter_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRoundRect(
                            color = AntiqueGold.copy(alpha = 0.65f + 0.35f * pulse),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx()),
                            style = Stroke(1.6.dp.toPx()),
                        )
                    }
                    Text(
                        text = "TAP TO ENTER",
                        style = AbyssalTypography.titleLarge.copy(
                            fontFamily = CinzelDecorativeFamily,
                            color = AntiqueGold,
                            fontSize = 15.sp,
                            letterSpacing = 3.sp,
                            fontWeight = FontWeight.Bold,
                            shadow = Shadow(Color.Black, Offset(0f, 2f), 6f),
                        ),
                    )
                }
            }
        }
    }
}
