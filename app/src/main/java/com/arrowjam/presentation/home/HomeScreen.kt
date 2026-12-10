package com.arrowjam.presentation.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowjam.R
import com.arrowjam.ui.theme.BackgroundLight
import com.arrowjam.ui.theme.PrimaryBlue
import com.arrowjam.ui.theme.TextPrimary
import com.arrowjam.ui.theme.TextSecondary

/**
 * Main landing screen featuring adaptive portrait/landscape layouts, a continue-level action,
 * level catalog access, and settings trigger.
 */
@Composable
fun HomeScreen(
    lastPlayedLevel: Int,
    onContinueGame: (Int) -> Unit,
    onOpenLevels: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Subtle float animation for hero arrows
    val floatAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        floatAnim.animateTo(
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            )
        )
    }

    Surface(
        color = BackgroundLight,
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Settings button in top-right
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = TextSecondary,
                    modifier = Modifier.size(28.dp)
                )
            }

            val configuration = androidx.compose.ui.platform.LocalConfiguration.current
            val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

            if (isLandscape) {
                // Landscape (16:9 Tablet) Balanced Two-Column Layout
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 900.dp)
                        .padding(horizontal = 48.dp, vertical = 24.dp)
                        .align(Alignment.Center),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Column: Floating Animated Logo
                    HomeFloatingLogo(
                        floatValue = floatAnim.value,
                        containerSize = 240.dp,
                        logoSize = 200.dp,
                        cornerRadius = 44.dp,
                        elevation = 20.dp,
                        spotAlpha = 0.25f,
                        ambientAlpha = 0.10f
                    )

                    Spacer(modifier = Modifier.width(48.dp))

                    // Right Column: Title, Tagline, Action Buttons
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 420.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        HomeTitleHeader(titleFontSize = 38.sp, taglineTopSpacing = 8.dp)

                        Spacer(modifier = Modifier.height(28.dp))

                        HomeActionButtons(
                            lastPlayedLevel = lastPlayedLevel,
                            onContinueGame = onContinueGame,
                            onOpenLevels = onOpenLevels
                        )
                    }
                }
            } else {
                // Portrait Layout (Centered max-width for tablets & phones)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 480.dp)
                        .align(Alignment.Center)
                        .padding(horizontal = 32.dp, vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(modifier = Modifier.height(30.dp))

                    // Logo & Tagline
                    HomeTitleHeader(titleFontSize = 36.sp, taglineTopSpacing = 10.dp)

                    // Decorative Interactive Animated Hero Graphic
                    HomeFloatingLogo(
                        floatValue = floatAnim.value,
                        containerSize = 200.dp,
                        logoSize = 170.dp,
                        cornerRadius = 38.dp,
                        elevation = 16.dp,
                        spotAlpha = 0.22f,
                        ambientAlpha = 0.08f
                    )

                    // Action Buttons
                    HomeActionButtons(
                        lastPlayedLevel = lastPlayedLevel,
                        onContinueGame = onContinueGame,
                        onOpenLevels = onOpenLevels
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTitleHeader(
    titleFontSize: TextUnit,
    taglineTopSpacing: Dp
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "ARROW JAM",
            fontSize = titleFontSize,
            fontWeight = FontWeight.Black,
            letterSpacing = 4.sp,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(taglineTopSpacing))

        Text(
            text = "Untangle. Tap. Escape.",
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.sp,
            color = TextSecondary
        )
    }
}

@Composable
private fun HomeFloatingLogo(
    floatValue: Float,
    containerSize: Dp,
    logoSize: Dp,
    cornerRadius: Dp,
    elevation: Dp,
    spotAlpha: Float,
    ambientAlpha: Float
) {
    Box(
        modifier = Modifier
            .size(containerSize)
            .offset { IntOffset(0, (floatValue * 12f).toInt()) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(logoSize)
                .shadow(
                    elevation = elevation,
                    shape = RoundedCornerShape(cornerRadius),
                    spotColor = PrimaryBlue.copy(alpha = spotAlpha),
                    ambientColor = PrimaryBlue.copy(alpha = ambientAlpha)
                )
                .clip(RoundedCornerShape(cornerRadius))
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_logo),
                contentDescription = "Arrow Jam Logo",
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun HomeActionButtons(
    lastPlayedLevel: Int,
    onContinueGame: (Int) -> Unit,
    onOpenLevels: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Button(
            onClick = { onContinueGame(lastPlayedLevel) },
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
            shape = RoundedCornerShape(18.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (lastPlayedLevel <= 1) "PLAY" else "CONTINUE LEVEL $lastPlayedLevel",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedButton(
            onClick = onOpenLevels,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = "ALL LEVELS",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = TextPrimary
            )
        }
    }
}
