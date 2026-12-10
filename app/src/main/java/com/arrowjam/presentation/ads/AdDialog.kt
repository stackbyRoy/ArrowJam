package com.arrowjam.presentation.ads

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.arrowjam.ads.FallbackAdType
import com.arrowjam.ui.theme.BorderSubtle
import com.arrowjam.ui.theme.CardSurface
import com.arrowjam.ui.theme.DeepBlue
import com.arrowjam.ui.theme.PrimaryBlue
import com.arrowjam.ui.theme.StarGold
import com.arrowjam.ui.theme.TextPrimary
import com.arrowjam.ui.theme.TextSecondary
import kotlinx.coroutines.delay

/**
 * In-app simulated interstitial or rewarded ad overlay displayed when AdMob is unavailable.
 */
@Composable
fun AdDialog(
    adType: FallbackAdType,
    onDismiss: (rewardEarned: Boolean) -> Unit
) {
    if (adType == FallbackAdType.NONE) return

    val totalDurationSeconds = if (adType == FallbackAdType.REWARDED) 5 else 3
    var secondsRemaining by remember(adType) { mutableIntStateOf(totalDurationSeconds) }
    var rewardEarned by remember(adType) { androidx.compose.runtime.mutableStateOf(false) }

    LaunchedEffect(adType) {
        secondsRemaining = totalDurationSeconds
        while (secondsRemaining > 0) {
            delay(1000)
            secondsRemaining--
        }
        rewardEarned = true
    }

    val progress by animateFloatAsState(
        targetValue = 1f - (secondsRemaining.toFloat() / totalDurationSeconds),
        animationSpec = tween(durationMillis = 1000, easing = LinearEasing),
        label = "AdProgress"
    )

    Dialog(
        onDismissRequest = {
            if (secondsRemaining <= 0) {
                onDismiss(rewardEarned && adType == FallbackAdType.REWARDED)
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = secondsRemaining <= 0,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top header: Ad Tag + Close button when time is up
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PrimaryBlue.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = if (adType == FallbackAdType.REWARDED) "REWARDED AD" else "ADVERTISEMENT",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryBlue,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        if (secondsRemaining > 0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BorderSubtle
                            ) {
                                Text(
                                    text = "${secondsRemaining}s",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { onDismiss(rewardEarned && adType == FallbackAdType.REWARDED) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = TextPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Ad Visual Mockup
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DeepBlue.copy(alpha = 0.06f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (adType == FallbackAdType.REWARDED) StarGold.copy(alpha = 0.15f) else PrimaryBlue.copy(alpha = 0.15f),
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (adType == FallbackAdType.REWARDED) Icons.Default.Lightbulb else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = if (adType == FallbackAdType.REWARDED) StarGold else PrimaryBlue,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = if (adType == FallbackAdType.REWARDED) "Watching for Free Hint..." else "Arrow Jam Sponsor",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = if (secondsRemaining > 0) "Reward in $secondsRemaining seconds" else "Reward Completed! 🎉",
                                fontSize = 12.sp,
                                color = if (secondsRemaining == 0) PrimaryBlue else TextSecondary,
                                fontWeight = if (secondsRemaining == 0) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Progress bar
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = PrimaryBlue,
                        trackColor = BorderSubtle,
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Action Button
                    Button(
                        onClick = {
                            if (secondsRemaining <= 0) {
                                onDismiss(rewardEarned && adType == FallbackAdType.REWARDED)
                            }
                        },
                        enabled = secondsRemaining <= 0,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryBlue,
                            disabledContainerColor = BorderSubtle,
                            contentColor = Color.White,
                            disabledContentColor = TextSecondary.copy(alpha = 0.5f)
                        )
                    ) {
                        Text(
                            text = when {
                                secondsRemaining > 0 -> "Please wait $secondsRemaining s..."
                                adType == FallbackAdType.REWARDED -> "Claim Hint & Continue"
                                else -> "Continue Game"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
