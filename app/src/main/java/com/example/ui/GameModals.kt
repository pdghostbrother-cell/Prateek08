package com.example.ui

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.LevelRepository
import com.example.model.GravityPreset
import com.example.model.LeaderboardEntry
import com.example.model.LevelMeta
import com.example.model.PrismSkinId
import com.example.model.SoundPackId
import com.example.model.VisualThemeId
import com.example.ui.theme.LocalChronoPalette
import com.example.viewmodel.ActiveModal
import com.example.viewmodel.GameUiState
import com.example.viewmodel.GameViewModel

@Composable
fun GameModalRouter(
    uiState: GameUiState,
    leaderboardEntries: List<LeaderboardEntry>,
    onDismiss: () -> Unit,
    onLoadLevel: (LevelMeta) -> Unit,
    onLoadSeeded: (Int) -> Unit,
    onGenerateEndless: (Int, String) -> Unit,
    onSelectTheme: (VisualThemeId) -> Unit,
    onSelectSkin: (PrismSkinId) -> Unit,
    onSelectSound: (SoundPackId) -> Unit,
    onUpdatePhysics: (GravityPreset?, Float?, Float?, String?, Boolean?, Boolean?, Boolean?) -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onExportSave: () -> String,
    onImportSave: (String) -> Unit,
    onResetSave: () -> Unit,
    onLaunchBundleExport: () -> Unit,
    onBuildBundleInternal: () -> Unit
) {
    val modal = uiState.activeModal
    if (modal is ActiveModal.None) return

    val palette = LocalChronoPalette.current
    val title = when (modal) {
        is ActiveModal.LevelBrowser -> "🗺 Levels • Campaign & 120 Seeded"
        is ActiveModal.EndlessGenerator -> "♾ Endless Physics Puzzle Generator"
        is ActiveModal.Shop -> "🛒 Chrono-Shop (💎 ${uiState.save.shards})"
        is ActiveModal.PhysicsLab -> "⚛ Hyper-Physics Lab, Settings & Save"
        is ActiveModal.Achievements -> "🏆 Achievements & Telemetry Stats"
        is ActiveModal.Leaderboard -> "🏅 Global Rank Board • Studio RP 956"
        is ActiveModal.Help -> "📘 3D Physics & Optics Field Guide"
        is ActiveModal.BundleBuilder -> "📦 50 MB+ Asset & Level Bundle"
        is ActiveModal.Victory -> "✨ Optical Resonance Achieved!"
        ActiveModal.None -> ""
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(14.dp)
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(16.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.text,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("modal_close_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close modal", tint = palette.text)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (modal) {
                        is ActiveModal.LevelBrowser -> LevelBrowserContent(
                            uiState = uiState,
                            initialTab = modal.initialTab,
                            onSelectCampaign = onLoadLevel,
                            onSelectSeeded = onLoadSeeded
                        )
                        is ActiveModal.EndlessGenerator -> EndlessContent(onGenerateEndless)
                        is ActiveModal.Shop -> ShopContent(uiState, onSelectTheme, onSelectSkin, onSelectSound)
                        is ActiveModal.PhysicsLab -> PhysicsLabContent(
                            uiState = uiState,
                            onUpdatePhysics = onUpdatePhysics,
                            onExportSave = onExportSave,
                            onImportSave = onImportSave,
                            onResetSave = onResetSave
                        )
                        is ActiveModal.Achievements -> AchievementsContent(uiState)
                        is ActiveModal.Leaderboard -> LeaderboardContent(
                            uiState = uiState,
                            entries = leaderboardEntries,
                            onUpdateProfile = onUpdateProfile
                        )
                        is ActiveModal.Help -> HelpContent()
                        is ActiveModal.BundleBuilder -> BundleBuilderContent(
                            uiState = uiState,
                            onLaunchBundleExport = onLaunchBundleExport,
                            onBuildBundleInternal = onBuildBundleInternal
                        )
                        is ActiveModal.Victory -> VictoryContent(
                            modal = modal,
                            onReplay = { onLoadLevel(modal.level) },
                            onNext = {
                                if (modal.level.chapter > 0 && modal.level.num < LevelRepository.CAMPAIGN_LEVELS.size) {
                                    onLoadLevel(LevelRepository.CAMPAIGN_LEVELS[modal.level.num])
                                } else if (modal.level.isSeeded) {
                                    onLoadSeeded(modal.level.num + 1)
                                } else {
                                    onGenerateEndless(5, "Adept")
                                }
                            }
                        )
                        ActiveModal.None -> Unit
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LeaderboardContent(
    uiState: GameUiState,
    entries: List<LeaderboardEntry>,
    onUpdateProfile: (String, String) -> Unit
) {
    val palette = LocalChronoPalette.current
    var nameInput by remember(uiState.save.playerName) { mutableStateOf(uiState.save.playerName) }
    var countryCode by remember(uiState.save.playerCountryCode) { mutableStateOf(uiState.save.playerCountryCode) }
    val playerEntry = entries.firstOrNull { it.isPlayer }

    // Top 3 Podium Showcase
    if (entries.size >= 3) {
        SectionCard("🏆 Live Arena Podium (Rivals Co-Progress With You)") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val medals = listOf("🥇 #1", "🥈 #2", "🥉 #3")
                val podiumCols = listOf(Color(0xFFD4AF37), Color(0xFF94A3B8), Color(0xFFC47C38))
                for (idx in 0 until 3) {
                    val e = entries[idx]
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (e.isPlayer) palette.accent.copy(alpha = 0.14f) else palette.surface,
                        border = BorderStroke(if (e.isPlayer) 2.dp else 1.2.dp, podiumCols[idx]),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(medals[idx], fontWeight = FontWeight.Bold, fontSize = 11.sp, color = podiumCols[idx])
                            Text("${e.countryFlag} ${e.countryCode}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = e.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = palette.text
                            )
                            Text("💎 ${e.diamonds}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.accent)
                            Text("🪙 ${e.coins}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.accent2)
                        }
                    }
                }
            }
            Text(
                text = "Your Rank: #${playerEntry?.rank ?: 1} • As you play moves, clear levels & earn 💎/🪙, rivals keep playing & growing alongside you!",
                fontSize = 11.sp,
                color = palette.textMuted
            )
        }
    }

    // Strict Columnar Table: Rank (Left) -> Country -> Name -> Diamonds -> Coins
    SectionCard("Global Standings (Rank • Country • Name • 💎 • 🪙)") {
        // Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("RANK", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.textMuted, modifier = Modifier.width(44.dp))
            Text("CTRY", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.textMuted, modifier = Modifier.width(58.dp))
            Text("NAME", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.textMuted, modifier = Modifier.weight(1f))
            Text("💎", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.textMuted, modifier = Modifier.width(56.dp))
            Text("🪙", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.textMuted, modifier = Modifier.width(62.dp))
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            entries.forEach { entry ->
                val badgeColor = when (entry.rank) {
                    1 -> Color(0xFFD4AF37)
                    2 -> Color(0xFF64748B)
                    3 -> Color(0xFFC47C38)
                    else -> palette.accent
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (entry.isPlayer) palette.accent.copy(alpha = 0.14f) else palette.surface,
                    border = BorderStroke(
                        width = if (entry.isPlayer) 1.8.dp else 1.dp,
                        color = if (entry.isPlayer) palette.accent else palette.border
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("rank_row_${entry.rank}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. RANK (Far Left)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = badgeColor.copy(alpha = 0.18f),
                            modifier = Modifier.width(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 3.dp)) {
                                Text(
                                    text = "#${entry.rank}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor
                                )
                            }
                        }
                        Spacer(Modifier.width(6.dp))

                        // 2. COUNTRY
                        Text(
                            text = "${entry.countryFlag} ${entry.countryCode}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.text,
                            modifier = Modifier.width(58.dp)
                        )

                        // 3. NAME
                        Text(
                            text = entry.name,
                            fontSize = 12.sp,
                            fontWeight = if (entry.isPlayer) FontWeight.Bold else FontWeight.Medium,
                            color = if (entry.isPlayer) palette.accent else palette.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 4.dp)
                        )

                        // 4. DIAMONDS
                        Text(
                            text = "💎${entry.diamonds}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.text,
                            modifier = Modifier.width(56.dp)
                        )

                        // 5. COINS
                        Text(
                            text = "🪙${entry.coins}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent2,
                            modifier = Modifier.width(62.dp)
                        )
                    }
                }
            }
        }
    }

    // Player Identity Card (Name & Country Picker)
    SectionCard("Customize Your Player Card") {
        OutlinedTextField(
            value = nameInput,
            onValueChange = { nameInput = it.take(18) },
            label = { Text("Player Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
        )
        Text("Select Country Flag:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.text)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GameViewModel.COUNTRIES.forEach { c ->
                val selected = countryCode == c.code
                OutlinedButton(
                    onClick = { countryCode = c.code },
                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) palette.accent else palette.border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (selected) palette.accent.copy(alpha = 0.14f) else palette.surface,
                        contentColor = palette.text
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(44.dp).testTag("country_chip_${c.code}")
                ) {
                    Text("${c.flag} ${c.code}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Button(
            onClick = { onUpdateProfile(nameInput, countryCode) },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_profile_button")
        ) {
            Text("Save Name & Country to Rank Board", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    val palette = LocalChronoPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surface2,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.text)
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LevelBrowserContent(
    uiState: GameUiState,
    initialTab: Int,
    onSelectCampaign: (LevelMeta) -> Unit,
    onSelectSeeded: (Int) -> Unit
) {
    var tab by remember { mutableIntStateOf(initialTab) }
    val palette = LocalChronoPalette.current

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { tab = 0 },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (tab == 0) palette.accent else palette.surface2,
                contentColor = if (tab == 0) Color.White else palette.text
            ),
            modifier = Modifier.height(48.dp)
        ) { Text("Campaign (18)") }

        Button(
            onClick = { tab = 1 },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (tab == 1) palette.accent else palette.surface2,
                contentColor = if (tab == 1) Color.White else palette.text
            ),
            modifier = Modifier.height(48.dp)
        ) { Text("120 Seeded Levels") }
    }

    if (tab == 0) {
        val chTitles = mapOf(
            1 to "Chapter 1: Optical Foundations & Impulse Dynamics",
            2 to "Chapter 2: Temporal Echoes, Gravity & Pendulums",
            3 to "Chapter 3: Phase Portals, Filters & Grand Synthesis"
        )
        listOf(1, 2, 3).forEach { ch ->
            SectionCard(chTitles[ch] ?: "Chapter $ch") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LevelRepository.CAMPAIGN_LEVELS.filter { it.chapter == ch }.forEach { lvl ->
                        val stars = uiState.save.campaignStars[lvl.id] ?: 0
                        val active = uiState.levelMeta.id == lvl.id
                        OutlinedButton(
                            onClick = { onSelectCampaign(lvl) },
                            border = BorderStroke(if (active) 2.dp else 1.dp, if (active) palette.accent else palette.border),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.surface, contentColor = palette.text),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.widthIn(min = 128.dp).heightIn(min = 56.dp)
                        ) {
                            Column {
                                Text("Lv ${lvl.num}: ${lvl.name}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("⭐".repeat(stars) + "☆".repeat(3 - stars), fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    } else {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (i in 1..120) {
                val diff = when {
                    i <= 40 -> "Apprentice"
                    i <= 80 -> "Adept"
                    else -> "Architect"
                }
                val sz = if (i % 3 == 0) 5 else 4
                val stars = uiState.save.seededSolved["proc_${1000 + i}"] ?: 0
                OutlinedButton(
                    onClick = { onSelectSeeded(i) },
                    border = BorderStroke(1.dp, palette.border),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.surface, contentColor = palette.text),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.widthIn(min = 112.dp).heightIn(min = 52.dp)
                ) {
                    Column {
                        Text("#$i ($sz×$sz)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(if (stars > 0) "⭐".repeat(stars) else diff, fontSize = 10.sp, color = palette.textMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun EndlessContent(onGenerateEndless: (Int, String) -> Unit) {
    var size by remember { mutableIntStateOf(5) }
    var diff by remember { mutableStateOf("Adept") }
    val palette = LocalChronoPalette.current

    SectionCard("Configure Procedural Generator") {
        Text("Grid Size:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(4, 5).forEach { sz ->
                Button(
                    onClick = { size = sz },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (size == sz) palette.accent else palette.surface,
                        contentColor = if (size == sz) Color.White else palette.text
                    ),
                    modifier = Modifier.height(48.dp)
                ) { Text("$sz × $sz") }
            }
        }
        Text("Difficulty:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Apprentice", "Adept", "Architect").forEach { d ->
                Button(
                    onClick = { diff = d },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (diff == d) palette.accent else palette.surface,
                        contentColor = if (diff == d) Color.White else palette.text
                    ),
                    modifier = Modifier.height(48.dp)
                ) { Text(d, fontSize = 12.sp) }
            }
        }
        Button(
            onClick = { onGenerateEndless(size, diff) },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent2, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_endless_button")
        ) {
            Text("⚡ Generate Fresh Physics Puzzle", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ShopContent(
    uiState: GameUiState,
    onSelectTheme: (VisualThemeId) -> Unit,
    onSelectSkin: (PrismSkinId) -> Unit,
    onSelectSound: (SoundPackId) -> Unit
) {
    val palette = LocalChronoPalette.current

    SectionCard("Visual Themes (Eye-Care Parchment Default)") {
        VisualThemeId.entries.forEach { t ->
            val owned = t.id in uiState.save.unlockedThemes
            val equipped = uiState.save.theme == t
            ShopRow(t.title, t.desc, t.cost, owned, equipped, palette.accent) { onSelectTheme(t) }
        }
    }
    SectionCard("Prism & Physics Skins") {
        PrismSkinId.entries.forEach { s ->
            val owned = s.id in uiState.save.unlockedSkins
            val equipped = uiState.save.skin == s
            ShopRow(s.title, s.desc, s.cost, owned, equipped, palette.accent) { onSelectSkin(s) }
        }
    }
    SectionCard("Web Audio Synthesizer Packs") {
        SoundPackId.entries.forEach { p ->
            val owned = p.id in uiState.save.unlockedSounds
            val equipped = uiState.save.soundPack == p
            ShopRow(p.title, p.desc, p.cost, owned, equipped, palette.accent) { onSelectSound(p) }
        }
    }
}

@Composable
private fun ShopRow(
    title: String,
    desc: String,
    cost: Int,
    owned: Boolean,
    equipped: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val palette = LocalChronoPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = palette.text)
            Text(desc, fontSize = 11.sp, color = palette.textMuted)
        }
        Button(
            onClick = onClick,
            enabled = !equipped,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (equipped) accent else palette.surface,
                contentColor = if (equipped) Color.White else palette.text
            ),
            modifier = Modifier.height(44.dp)
        ) {
            Text(
                when {
                    equipped -> "✓ Equipped"
                    owned -> "Equip"
                    else -> "Buy ($cost💎)"
                },
                fontSize = 12.sp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhysicsLabContent(
    uiState: GameUiState,
    onUpdatePhysics: (GravityPreset?, Float?, Float?, String?, Boolean?, Boolean?, Boolean?) -> Unit,
    onExportSave: () -> String,
    onImportSave: (String) -> Unit,
    onResetSave: () -> Unit
) {
    val palette = LocalChronoPalette.current
    var saveText by remember { mutableStateOf("") }

    SectionCard("Gravity, Restitution & Time-Scale Sandbox") {
        Text("Gravity Preset:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            GravityPreset.entries.forEach { preset ->
                val active = uiState.save.gravityPreset == preset
                Button(
                    onClick = { onUpdatePhysics(preset, null, null, null, null, null, null) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) palette.accent else palette.surface,
                        contentColor = if (active) Color.White else palette.text
                    ),
                    modifier = Modifier.height(44.dp)
                ) { Text(preset.label, fontSize = 11.sp) }
            }
        }

        Text("Restitution / Bounciness: ${String.format("%.2f", uiState.save.restitution)}", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        Slider(
            value = uiState.save.restitution,
            onValueChange = { onUpdatePhysics(null, it, null, null, null, null, null) },
            valueRange = 0f..0.9f
        )

        Text("Time-Scale:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0.25f to "0.25× Slow-Mo", 1.0f to "1.0× Real-Time", 1.5f to "1.5× Turbo").forEach { (ts, lbl) ->
                val active = uiState.save.timeScale == ts
                Button(
                    onClick = { onUpdatePhysics(null, null, ts, null, null, null, null) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) palette.accent else palette.surface,
                        contentColor = if (active) Color.White else palette.text
                    ),
                    modifier = Modifier.height(44.dp)
                ) { Text(lbl, fontSize = 11.sp) }
            }
        }

        Text("Device Performance Tier:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("AUTO", "LOW", "MEDIUM", "HIGH").forEach { tier ->
                val active = uiState.save.tierOverride == tier
                Button(
                    onClick = { onUpdatePhysics(null, null, null, tier, null, null, null) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) palette.accent else palette.surface,
                        contentColor = if (active) Color.White else palette.text
                    ),
                    modifier = Modifier.height(44.dp)
                ) { Text(tier, fontSize = 11.sp) }
            }
        }
    }

    SectionCard("Audio, Voice & Vector Telemetry") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onUpdatePhysics(null, null, null, null, !uiState.save.muted, null, null) },
                modifier = Modifier.height(44.dp)
            ) { Text(if (uiState.save.muted) "🔇 Audio: OFF" else "🔊 Audio: ON", fontSize = 12.sp) }

            Button(
                onClick = { onUpdatePhysics(null, null, null, null, null, !uiState.save.voiceCues, null) },
                modifier = Modifier.height(44.dp)
            ) { Text(if (uiState.save.voiceCues) "🗣 Voice: ON" else "🗣 Voice: OFF", fontSize = 12.sp) }

            Button(
                onClick = { onUpdatePhysics(null, null, null, null, null, null, !uiState.save.showVectors) },
                modifier = Modifier.height(44.dp)
            ) { Text(if (uiState.save.showVectors) "↗ 3D Vectors: ON" else "↗ 3D Vectors: OFF", fontSize = 12.sp) }
        }
    }

    SectionCard("Save Export / Import (JSON)") {
        OutlinedTextField(
            value = saveText,
            onValueChange = { saveText = it },
            placeholder = { Text("Paste save JSON here to import...") },
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { saveText = onExportSave() }, modifier = Modifier.height(44.dp)) { Text("📤 Export") }
            Button(onClick = { onImportSave(saveText) }, modifier = Modifier.height(44.dp)) { Text("📥 Import") }
            Button(
                onClick = onResetSave,
                colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = Color.White),
                modifier = Modifier.height(44.dp)
            ) { Text("🗑 Reset") }
        }
    }
}

@Composable
private fun BundleBuilderContent(
    uiState: GameUiState,
    onLaunchBundleExport: () -> Unit,
    onBuildBundleInternal: () -> Unit
) {
    val palette = LocalChronoPalette.current
    SectionCard("Studio RP 956 — Full Procedural Asset Archive") {
        Text(
            text = "Synthesizes verified binary assets strictly ≥ 52,428,800 bytes (51.00 MB):\n" +
                "• 2048×2048 Crystal Normal Texture Atlas (16.0 MB)\n" +
                "• 2048×2048 Eye-Care Parchment & Specular Map (16.0 MB)\n" +
                "• 1024×1024 Caustic Interference Map (4.0 MB)\n" +
                "• 48 kHz Stereo PCM Harmonic Audio Bank (8.0 MB)\n" +
                "• 18 Campaign + 120 Seeded Levels & Physics LUTs (7.0 MB)",
            fontSize = 12.sp,
            color = palette.textMuted
        )
        LinearProgressIndicator(
            progress = { uiState.bundleProgress },
            modifier = Modifier.fillMaxWidth().height(12.dp),
            color = palette.accent,
            trackColor = palette.surface
        )
        Text(uiState.bundleStatus, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = palette.text)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onLaunchBundleExport,
                enabled = !uiState.bundleBuilding,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.White),
                modifier = Modifier.weight(1f).height(48.dp).testTag("build_export_bundle_button")
            ) {
                Text("⚡ Save 51 MB Bundle (.bin)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onBuildBundleInternal,
                enabled = !uiState.bundleBuilding,
                modifier = Modifier.height(48.dp).testTag("build_internal_bundle_button")
            ) {
                Text("Verify Cache", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun AchievementsContent(uiState: GameUiState) {
    val palette = LocalChronoPalette.current
    SectionCard("Career Telemetry Stats") {
        val st = uiState.save.stats
        Text("Levels Cleared: ${st.levelsCleared}  •  Total Moves: ${st.totalMoves}", fontSize = 12.sp)
        Text("Impulse Collisions: ${st.physicsCollisions}  •  Echoes Manifested: ${st.echoesTriggered}", fontSize = 12.sp)
        Text("Daily Streak: ${uiState.save.dailyStreak} days  •  50MB Bundles Built: ${st.bundlesBuilt}", fontSize = 12.sp)
    }
    LevelRepository.ACHIEVEMENTS.forEach { a ->
        val unlocked = uiState.save.achievements.containsKey(a.id)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = palette.surface2.copy(alpha = if (unlocked) 1f else 0.6f),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text((if (unlocked) "🏆 " else "🔒 ") + a.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(a.desc, fontSize = 11.sp, color = palette.textMuted)
                }
                Text("+${a.reward}💎", fontWeight = FontWeight.Bold, color = palette.accent, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun HelpContent() {
    SectionCard("Core Optical Mechanics") {
        Text(
            "• Mirrors (/ \\): Tap to rotate 90° with spring-damper torque.\n" +
                "• Beam Splitters: Both reflect 90° and transmit straight through.\n" +
                "• Color Synthesis: Combine Cyan + Amber, Cyan + Magenta, or Amber + Magenta onto a White Core.\n" +
                "• Polarizing Filters: Pass beams aligned with their slit axis and tint them.\n" +
                "• Phase Portals (P-A): Teleport beams across obstacles while preserving direction.",
            fontSize = 12.sp
        )
    }
    SectionCard("Hyper-Physics & Temporal Echoes") {
        Text(
            "• Rigid-Body Sliders: Tap or use ▲◀▶▼ to impulse-push along open rails and transfer momentum to adjacent Sliders.\n" +
                "• Spring Bumpers: Hooke's Law harmonic oscillation upon impact/tap.\n" +
                "• Gravity Pendulums & Drop-Weights: Swing or drop onto the deck under current Gravity (g) with Restitution bounce (e).\n" +
                "• Temporal Echoes (E+1 / E+2): Queued changes manifest 1 or 2 moves later; use Echo Anchor or ⏳ Echo Pulse to coordinate!",
            fontSize = 12.sp
        )
    }
    SectionCard("3D Stage Touch Controls") {
        Text(
            "• Tap (<8dp) on any mirror, splitter, slider, drop-weight, or pendulum to interact.\n" +
                "• Drag (≥8dp) anywhere on the 3D stage to orbit the camera.\n" +
                "• Pinch to zoom in/out, or use Reset / Top camera buttons below the stage.",
            fontSize = 12.sp
        )
    }
}

@Composable
private fun VictoryContent(
    modal: ActiveModal.Victory,
    onReplay: () -> Unit,
    onNext: () -> Unit
) {
    val palette = LocalChronoPalette.current
    SectionCard("Stage Summary") {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("⭐".repeat(modal.stars) + "☆".repeat(3 - modal.stars), fontSize = 26.sp)
        }
        Text(
            text = "${modal.level.name} cleared in ${modal.moves} moves (Par ${modal.level.par})",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
        Text(
            text = "+${modal.shardsEarned} 💎 Diamonds  •  +${modal.coinsEarned} 🪙 Coins earned!",
            fontWeight = FontWeight.Bold,
            color = palette.accent,
            fontSize = 14.sp
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onReplay, modifier = Modifier.weight(1f).height(48.dp)) {
            Text("⟳ Replay")
        }
        Button(
            onClick = onNext,
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.White),
            modifier = Modifier.weight(1f).height(48.dp)
        ) {
            Text("Next Level ▶", fontWeight = FontWeight.Bold)
        }
    }
}
