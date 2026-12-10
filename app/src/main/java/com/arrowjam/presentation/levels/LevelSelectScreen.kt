package com.arrowjam.presentation.levels

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowjam.data.repository.GameRepository
import com.arrowjam.data.repository.LevelItemUiModel
import com.arrowjam.ui.theme.BackgroundLight
import com.arrowjam.ui.theme.BorderSubtle
import com.arrowjam.ui.theme.CardSurface
import com.arrowjam.ui.theme.PrimaryBlue
import com.arrowjam.ui.theme.StarEmpty
import com.arrowjam.ui.theme.StarGold
import com.arrowjam.ui.theme.TextPrimary
import com.arrowjam.ui.theme.TextSecondary
import java.util.Locale

/**
 * Level selection screen displaying total stars, 80% milestone progress, 100-level chapter tabs,
 * and an adaptive grid of [LevelTile] cards.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelSelectScreen(
    repository: GameRepository,
    onSelectLevel: (Int) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val levelItems = remember { repository.getAllLevelsWithProgress() }
    val totalStars = remember { repository.getTotalStars() }
    val maxStars = levelItems.size * 3

    val completedCount = remember(levelItems) { levelItems.count { it.isCompleted } }
    val totalCount = levelItems.size
    val milestoneGoal = (totalCount * 0.8).toInt()
    val chaptersCount = (totalCount + 99) / 100
    val defaultChapter = remember(chaptersCount) {
        ((repository.settings.value.lastPlayedLevel - 1) / 100).coerceIn(0, maxOf(0, chaptersCount - 1))
    }
    var selectedChapter by remember(chaptersCount) { mutableIntStateOf(defaultChapter) }

    val displayedItems = remember(levelItems, selectedChapter) {
        if (chaptersCount > 1) {
            levelItems.filter { (it.levelId - 1) / 100 == selectedChapter }
        } else {
            levelItems
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "SELECT LEVEL",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardSurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = StarGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = "$totalStars / $maxStars",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundLight
                )
            )
        },
        containerColor = BackgroundLight,
        modifier = modifier
    ) { innerPadding ->
        val configuration = androidx.compose.ui.platform.LocalConfiguration.current
        val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Milestone Progress Banner
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 800.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PROGRESSION",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "$completedCount / $totalCount completed",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val progressFraction = if (totalCount > 0) (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f
                    val animatedProgress by animateFloatAsState(
                        targetValue = progressFraction,
                        label = "progressAnim"
                    )

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = PrimaryBlue,
                        trackColor = BorderSubtle
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val remainingForMilestone = milestoneGoal - completedCount
                    Text(
                        text = if (remainingForMilestone > 0) {
                            "$remainingForMilestone more to generate +100 levels (80% milestone)"
                        } else {
                            "✨ 80% milestone reached! Next 100 levels unlocked!"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (remainingForMilestone > 0) TextSecondary else Color(0xFF2E7D32)
                    )
                }
            }

            // Chapter / Batch Filter Chips (if more than 100 levels)
            if (chaptersCount > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .widthIn(max = 800.dp)
                        .padding(bottom = 8.dp)
                ) {
                    items(chaptersCount) { chapterIdx ->
                        val start = chapterIdx * 100 + 1
                        val end = minOf((chapterIdx + 1) * 100, totalCount)
                        val isSelected = selectedChapter == chapterIdx
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) PrimaryBlue else CardSurface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) PrimaryBlue else BorderSubtle
                            ),
                            modifier = Modifier.clickable { selectedChapter = chapterIdx }
                        ) {
                            Text(
                                text = "Levels $start–$end",
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else TextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Level Grid: Responsive columns (Adaptive min 82.dp for landscape tablets, 4 fixed for portrait)
            LazyVerticalGrid(
                columns = if (isLandscape) GridCells.Adaptive(minSize = 82.dp) else GridCells.Fixed(4),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                items(displayedItems) { item ->
                    LevelTile(
                        item = item,
                        onClick = {
                            if (item.isUnlocked) {
                                onSelectLevel(item.levelId)
                            }
                        }
                    )
                }
            }
        }
    }
}

/**
 * Individual level card showing lock status, level number, and earned star rating.
 */
@Composable
fun LevelTile(
    item: LevelItemUiModel,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.isUnlocked) CardSurface else CardSurface.copy(alpha = 0.5f)
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = if (item.isCompleted) 2.dp else 1.dp,
            color = if (item.isCompleted) PrimaryBlue.copy(alpha = 0.4f) else BorderSubtle
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (item.isUnlocked) 2.dp else 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = item.isUnlocked, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (!item.isUnlocked) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Locked",
                    tint = TextSecondary.copy(alpha = 0.5f),
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = String.format(Locale.ROOT, "%02d", item.levelId),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary.copy(alpha = 0.5f)
                )
            } else {
                Text(
                    text = String.format(Locale.ROOT, "%02d", item.levelId),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 1..3) {
                        val isFilled = i <= item.stars
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = if (isFilled) StarGold else StarEmpty,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
