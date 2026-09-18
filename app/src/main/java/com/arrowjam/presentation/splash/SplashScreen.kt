package com.arrowjam.presentation.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowjam.R
import com.arrowjam.audio.HapticsHelper
import com.arrowjam.audio.SoundEffectsPlayer
import com.arrowjam.ui.theme.BackgroundLight
import com.arrowjam.ui.theme.PrimaryBlue
import com.arrowjam.ui.theme.TextPrimary
import com.arrowjam.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SplashScreen(
    soundPlayer: SoundEffectsPlayer,
    hapticsHelper: HapticsHelper,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean = true,
    onSplashComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val logoScale = remember { Animatable(0.6f) }
    val logoAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val tagAlpha = remember { Animatable(0f) }

    // Subtle ambient breathing float
    val infiniteTransition = rememberInfiniteTransition(label = "SplashBreathing")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "FloatOffset"
    )

    // Directional escape whoosh arrows across the splash canvas
    val arrowProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Sound and tactile trigger on entry
        soundPlayer.playSplash(soundEnabled)
        hapticsHelper.tap(hapticsEnabled)

        // 1. Logo spring entrance
        launch {
            logoAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        // 2. Animated arrow escape whoosh across screen
        launch {
            delay(350)
            arrowProgress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        }

        // 3. Text entrance
        launch {
            delay(400)
            textAlpha.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
            delay(150)
            tagAlpha.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
        }

        // 4. Auto transition after ~2.3 seconds
        delay(2300)
        onSplashComplete()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSplashComplete // Tap to skip immediately
            ),
        contentAlignment = Alignment.Center
    ) {
        // Soft background glow
        Surface(
            color = BackgroundLight,
            modifier = Modifier.fillMaxSize()
        ) {}

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .offset { IntOffset(0, floatOffset.roundToInt()) }
                .padding(horizontal = 24.dp)
        ) {
            // App Logo
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(200.dp)
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
                    .shadow(
                        elevation = 20.dp,
                        shape = RoundedCornerShape(44.dp),
                        spotColor = PrimaryBlue.copy(alpha = 0.25f),
                        ambientColor = PrimaryBlue.copy(alpha = 0.1f)
                    )
                    .clip(RoundedCornerShape(44.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = "Arrow Jam Logo",
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Game Title
            Text(
                text = "ARROW JAM",
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                color = TextPrimary,
                modifier = Modifier.alpha(textAlpha.value)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Tagline
            Text(
                text = "Untangle. Tap. Escape.",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
                color = TextSecondary,
                modifier = Modifier.alpha(tagAlpha.value)
            )
        }

        // Version & branding footer
        Text(
            text = "TAP TO START",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            color = TextSecondary.copy(alpha = 0.6f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 44.dp)
                .alpha(tagAlpha.value)
        )
    }
}
