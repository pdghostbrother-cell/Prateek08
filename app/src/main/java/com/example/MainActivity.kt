package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.BoardStageCanvas
import com.example.ui.GameModalRouter
import com.example.ui.HubOverlay
import com.example.ui.theme.ChronoPrismTheme
import com.example.ui.theme.LocalChronoPalette
import com.example.viewmodel.ActiveModal
import com.example.viewmodel.GameUiState
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: GameViewModel = viewModel()
            val uiState by vm.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                var lastNanos = 0L
                while (true) {
                    withFrameNanos { nanos ->
                        if (lastNanos != 0L) {
                            val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                            vm.stepPhysics(dt)
                        }
                        lastNanos = nanos
                    }
                }
            }

            LaunchedEffect(uiState.toastMessage) {
                if (uiState.toastMessage != null) {
                    delay(3000L)
                    vm.clearToast()
                }
            }

            val bundleExporter = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/octet-stream")
            ) { uri ->
                if (uri != null) {
                    vm.startFiftyMbBundleBuild(uri)
                }
            }

            BackHandler(enabled = uiState.activeModal !is ActiveModal.None || !uiState.inHub) {
                if (uiState.activeModal !is ActiveModal.None) {
                    vm.closeModal()
                } else if (!uiState.inHub) {
                    vm.openHub()
                }
            }

            ChronoPrismTheme(themeId = uiState.save.theme) {
                ChronoPrismAppScreen(
                    uiState = uiState,
                    vm = vm,
                    onLaunchBundleExport = {
                        bundleExporter.launch("chrono-prism-studio-rp956-50mb-bundle.bin")
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChronoPrismAppScreen(
    uiState: GameUiState,
    vm: GameViewModel,
    onLaunchBundleExport: () -> Unit
) {
    val palette = LocalChronoPalette.current
    val activeTier = vm.getActiveTier()
    val totalStars = uiState.save.campaignStars.values.sum()
    val leaderboard = remember(
        uiState.save.shards,
        uiState.save.coins,
        uiState.save.stats.levelsCleared,
        uiState.save.stats.totalMoves,
        uiState.save.playerName,
        uiState.save.playerCountryCode
    ) {
        vm.buildLeaderboard(uiState.save)
    }
    val playerRank = leaderboard.firstOrNull { it.isPlayer }?.rank ?: 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        // TOP HUD BAR (Pure 3D HUD with Levels & Rank buttons, zero drift)
        Surface(
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudButton("Hub", Icons.Filled.Home, "hud_hub_button") { vm.openHub() }
                    HudButton("Levels", Icons.Filled.Map, "hud_levels_button") {
                        vm.openModal(ActiveModal.LevelBrowser(0))
                    }
                    HudPill(
                        if (uiState.levelMeta.chapter > 0) "Ch.${uiState.levelMeta.chapter} • Lv ${uiState.levelMeta.num}"
                        else uiState.levelMeta.name
                    )
                    HudPill("M ${uiState.moves}/${uiState.levelMeta.par}")
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudPill("💎 ${uiState.save.shards}")
                    HudPill("🪙 ${uiState.save.coins}")
                    HudPill("⭐ $totalStars")
                    Button(
                        onClick = { vm.openModal(ActiveModal.Leaderboard) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(44.dp).testTag("hud_rank_button")
                    ) {
                        Icon(Icons.Filled.Leaderboard, contentDescription = "Open Rank Leaderboard", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("#$playerRank", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    HudIconButton(Icons.Filled.Science, "Physics Lab", "hud_lab_button") {
                        vm.openModal(ActiveModal.PhysicsLab)
                    }
                    HudIconButton(Icons.AutoMirrored.Filled.HelpOutline, "Physics Field Guide", "hud_help_button") {
                        vm.openModal(ActiveModal.Help)
                    }
                }
            }
        }

        // INTERACTIVE 3D STAGE
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(palette.stageBg)
        ) {
            BoardStageCanvas(
                uiState = uiState,
                physics = vm.physics,
                tier = activeTier,
                onTileTap = { r, c -> vm.interactTile(r, c) },
                onOrbit = { da, de -> vm.orbitCamera(da, de) },
                onZoom = { f -> vm.zoomCamera(f) }
            )

            // LIVE HYPER-PHYSICS TELEMETRY OVERLAY
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.surface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, palette.border),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
                    Text(
                        text = "STUDIO RP 956 • 3D HYPER-PHYSICS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent
                    )
                    Text(
                        text = "Tier: ${activeTier.label} • 60 FPS • g: ${String.format("%.1f", uiState.save.gravity)} m/s²",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.text
                    )
                    Text(
                        text = "Field: ${vm.physics.fieldTelemetryRate} samples/s • Pool: ${activeTier.maxParticles}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.text
                    )
                    Text(
                        text = "Targets: ${uiState.optics.satisfiedCount}/${uiState.optics.totalTargets} • Echoes: ${uiState.pendingEchoes} pending",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.text
                    )
                }
            }

            // SLIDER DIRECTIONAL IMPULSE PAD
            val selSlider = uiState.selectedSlider
            if (selSlider != null && !uiState.inHub) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = { vm.interactTile(selSlider.first, selSlider.second, 0) },
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(44.dp).testTag("slider_push_north")
                        ) { Text("▲") }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Button(
                                onClick = { vm.interactTile(selSlider.first, selSlider.second, 3) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(44.dp).testTag("slider_push_west")
                            ) { Text("◀") }
                            OutlinedButton(
                                onClick = { vm.clearSelectedSlider() },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(44.dp).testTag("slider_pad_close")
                            ) { Icon(Icons.Filled.Close, contentDescription = "Close pad", modifier = Modifier.size(16.dp)) }
                            Button(
                                onClick = { vm.interactTile(selSlider.first, selSlider.second, 1) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(44.dp).testTag("slider_push_east")
                            ) { Text("▶") }
                        }
                        Button(
                            onClick = { vm.interactTile(selSlider.first, selSlider.second, 2) },
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(44.dp).testTag("slider_push_south")
                        ) { Text("▼") }
                    }
                }
            }

            // TOAST BANNER
            androidx.compose.animation.AnimatedVisibility(
                visible = uiState.toastMessage != null,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surface,
                    border = BorderStroke(1.5.dp, palette.accent),
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = uiState.toastMessage ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.text,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            // HUB OVERLAY
            if (uiState.inHub) {
                HubOverlay(
                    uiState = uiState,
                    playerRank = playerRank,
                    onPlayCampaign = { vm.startCampaignFromHub() },
                    onPlayDaily = { vm.startDailyChallenge() },
                    onOpenModal = { vm.openModal(it) }
                )
            }
        }

        // BOTTOM CONTROL STRIP (Pure 3D Camera Controls + Puzzle Actions)
        Surface(
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BottomControlBtn("Undo", Icons.AutoMirrored.Filled.Undo, uiState.canUndo, "bottom_undo_button") { vm.undo() }
                BottomControlBtn("Redo", Icons.AutoMirrored.Filled.Redo, uiState.canRedo, "bottom_redo_button") { vm.redo() }
                BottomControlBtn("Restart", Icons.Filled.Refresh, true, "bottom_restart_button") { vm.restartLevel() }
                BottomControlBtn(
                    if (uiState.pendingEchoes > 0) "Pulse (${uiState.pendingEchoes})" else "Pulse",
                    Icons.Filled.HourglassBottom,
                    uiState.pendingEchoes > 0,
                    "bottom_echo_pulse_button"
                ) { vm.pulseEchoTurn() }
                Button(
                    onClick = { vm.useSmartHint() },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent2, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(44.dp).padding(horizontal = 2.dp).testTag("bottom_hint_button")
                ) {
                    Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Hint 15💎", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                BottomControlBtn("Reset", Icons.Filled.CenterFocusStrong, true, "bottom_cam_reset") { vm.resetCamera() }
                BottomControlBtn("Top", Icons.Filled.VerticalAlignBottom, true, "bottom_cam_top") { vm.topCamera() }
                BottomControlBtn("Levels", Icons.Filled.Map, true, "bottom_levels_button") {
                    vm.openModal(ActiveModal.LevelBrowser(0))
                }
            }
        }
    }

    GameModalRouter(
        uiState = uiState,
        leaderboardEntries = leaderboard,
        onDismiss = { vm.closeModal() },
        onLoadLevel = { vm.loadLevel(it) },
        onLoadSeeded = { vm.startSeededLevel(it) },
        onGenerateEndless = { sz, diff -> vm.startEndlessLevel(sz, diff) },
        onSelectTheme = { vm.selectOrBuyTheme(it) },
        onSelectSkin = { vm.selectOrBuySkin(it) },
        onSelectSound = { vm.selectOrBuySound(it) },
        onUpdatePhysics = { p, r, ts, tier, m, v, vec ->
            vm.updatePhysicsSettings(p, r, ts, tier, m, v, vec)
        },
        onUpdateProfile = { name, code -> vm.updatePlayerProfile(name, code) },
        onExportSave = { vm.exportSaveJson() },
        onImportSave = { vm.importSaveJson(it) },
        onResetSave = { vm.resetSave() },
        onLaunchBundleExport = onLaunchBundleExport,
        onBuildBundleInternal = { vm.startFiftyMbBundleBuild(null) }
    )
}

@Composable
private fun HudPill(text: String) {
    val palette = LocalChronoPalette.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = palette.surface2,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = palette.text,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun HudButton(label: String, icon: ImageVector, testTag: String, onClick: () -> Unit) {
    val palette = LocalChronoPalette.current
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.surface2, contentColor = palette.text),
        border = BorderStroke(1.dp, palette.border),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
        modifier = Modifier.height(44.dp).testTag(testTag)
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp))
        Spacer(Modifier.size(4.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun HudIconButton(icon: ImageVector, contentDescription: String, testTag: String, onClick: () -> Unit) {
    val palette = LocalChronoPalette.current
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.surface2, contentColor = palette.text),
        border = BorderStroke(1.dp, palette.border),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.size(44.dp).testTag(testTag)
    ) {
        Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun BottomControlBtn(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalChronoPalette.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.surface2, contentColor = palette.text),
        border = BorderStroke(1.dp, palette.border),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
        modifier = Modifier.height(44.dp).padding(horizontal = 2.dp).testTag(testTag)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.size(4.dp))
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
