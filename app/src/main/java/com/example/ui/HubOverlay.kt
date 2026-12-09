package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalChronoPalette
import com.example.viewmodel.ActiveModal
import com.example.viewmodel.GameUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HubOverlay(
    uiState: GameUiState,
    playerRank: Int,
    onPlayCampaign: () -> Unit,
    onPlayDaily: () -> Unit,
    onOpenModal: (ActiveModal) -> Unit
) {
    val palette = LocalChronoPalette.current
    val totalStars = uiState.save.campaignStars.values.sum()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg.copy(alpha = 0.92f))
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            tonalElevation = 6.dp,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.surface2,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Text(
                            text = "STUDIO RP 956 • 3D PHYSICS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.surface2,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Text(
                            text = "#$playerRank • 💎${uiState.save.shards} • 🪙${uiState.save.coins} • ⭐$totalStars",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.text,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.img_hero_prism_1796798153734),
                    contentDescription = "Chrono-Prism optical drafting studio illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clip(RoundedCornerShape(12.dp))
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "CHRONO-PRISM:\nECHOES OF LIGHT",
                        style = MaterialTheme.typography.displaySmall,
                        fontSize = 24.sp,
                        lineHeight = 28.sp,
                        color = palette.text
                    )
                    Text(
                        text = "Bend light across 3D rigid-body sliders, Hooke's Law spring bumpers, gravity pendulums, drop-weights, phase portals, and temporal echo tiles.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    maxItemsInEachRow = 2,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HubActionButton(
                        label = "Campaign (18)",
                        icon = Icons.Filled.PlayArrow,
                        container = palette.accent,
                        content = Color.White,
                        testTag = "hub_play_campaign",
                        modifier = Modifier.weight(1f),
                        onClick = onPlayCampaign
                    )
                    HubActionButton(
                        label = "Daily Challenge",
                        icon = Icons.Filled.CalendarToday,
                        container = palette.accent2,
                        content = Color.White,
                        testTag = "hub_daily_button",
                        modifier = Modifier.weight(1f),
                        onClick = onPlayDaily
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    maxItemsInEachRow = 2,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HubSecondaryButton("Levels (18)", Icons.Filled.Map, "hub_levels_button", Modifier.weight(1f)) {
                        onOpenModal(ActiveModal.LevelBrowser(0))
                    }
                    HubSecondaryButton("Rank Board (#$playerRank)", Icons.Filled.Leaderboard, "hub_rank_button", Modifier.weight(1f)) {
                        onOpenModal(ActiveModal.Leaderboard)
                    }
                    HubSecondaryButton("120+ Seeded", Icons.Filled.Explore, "hub_seeded_button", Modifier.weight(1f)) {
                        onOpenModal(ActiveModal.LevelBrowser(1))
                    }
                    HubSecondaryButton("Endless Lab", Icons.Filled.AutoAwesome, "hub_endless_button", Modifier.weight(1f)) {
                        onOpenModal(ActiveModal.EndlessGenerator)
                    }
                    HubSecondaryButton("Chrono-Shop", Icons.Filled.ShoppingCart, "hub_shop_button", Modifier.weight(1f)) {
                        onOpenModal(ActiveModal.Shop)
                    }
                    HubSecondaryButton("Achievements", Icons.Filled.EmojiEvents, "hub_achievements_button", Modifier.weight(1f)) {
                        onOpenModal(ActiveModal.Achievements)
                    }
                    HubSecondaryButton("50 MB+ Bundle", Icons.Filled.Archive, "hub_bundle_button", Modifier.weight(1f)) {
                        onOpenModal(ActiveModal.BundleBuilder)
                    }
                    HubSecondaryButton("Physics Lab", Icons.Filled.Science, "hub_lab_button", Modifier.weight(1f)) {
                        onOpenModal(ActiveModal.PhysicsLab)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Daily Streak: ${uiState.save.dailyStreak} days",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                    Text(
                        text = "Theme: ${uiState.save.theme.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun HubActionButton(
    label: String,
    icon: ImageVector,
    container: Color,
    content: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(6.dp))
        Text(label, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun HubSecondaryButton(
    label: String,
    icon: ImageVector,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalChronoPalette.current
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = palette.surface2,
            contentColor = palette.text
        ),
        border = BorderStroke(1.dp, palette.border),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp), tint = palette.accent)
        Spacer(Modifier.size(6.dp))
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
    }
}
