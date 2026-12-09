package com.example.model

import androidx.compose.ui.graphics.Color

enum class TileType {
    EMPTY,
    WALL,
    EMITTER,
    TARGET,
    MIRROR,
    SPLITTER,
    SLIDER,
    SPRING_BUMPER,
    PENDULUM,
    DROP_WEIGHT,
    FILTER,
    PORTAL,
    ECHO_ANCHOR
}

enum class BeamColor(val label: String, val hexColor: Color) {
    CYAN("Cyan", Color(0xFF0891B2)),
    AMBER("Amber", Color(0xFFD97706)),
    MAGENTA("Magenta", Color(0xFFC026D3)),
    WHITE("White", Color(0xFFF8FAFC)),
    ANY("Any", Color(0xFF64748B))
}

enum class ViewMode {
    VIEW_3D
}

enum class DeviceTier(val label: String, val maxParticles: Int, val subIter: Int) {
    LOW("LOW", 180, 1),
    MEDIUM("MEDIUM", 450, 2),
    HIGH("HIGH", 900, 3)
}

enum class GravityPreset(val label: String, val gravity: Float) {
    MOON("Moon / Low-G Prism (3.2 m/s²)", 3.2f),
    EARTH("Earth Standard (9.8 m/s²)", 9.8f),
    CORE("High-G Core (18.0 m/s²)", 18.0f)
}

enum class VisualThemeId(val id: String, val title: String, val cost: Int, val desc: String) {
    PARCHMENT("parchment", "Eye-Care Parchment", 0, "Warm ivory & sage, ultra-gentle on eyes"),
    NORDIC("nordic", "Nordic Daylight", 40, "Crisp daylight slate & cobalt optics"),
    TERRACOTTA("terracotta", "Terracotta Studio", 60, "Warm clay & bronze studio palette"),
    MIDNIGHT("midnight", "Midnight Prism", 80, "Deep observatory night & neon rays")
}

enum class PrismSkinId(val id: String, val title: String, val cost: Int, val desc: String) {
    CRYSTAL("crystal", "Frosted Crystal", 0, "Translucent quartz & brushed alloy"),
    ARCANE("arcane", "Arcane Pulse", 50, "Iridescent violet-gold resonance"),
    GILDED("gilded", "Gilded Relic", 75, "Brass astrolabe & emerald glass")
}

enum class SoundPackId(val id: String, val title: String, val cost: Int, val desc: String) {
    CHIMES("chimes", "Harmonic Chimes", 0, "Pure sinusoidal crystal bells"),
    SYNTH("synth", "Synth Wave", 45, "Warm analog triangle oscillators"),
    CLICK("click", "Tactile Click", 35, "Crisp mechanical atelier detents")
}

data class EchoQueue(
    val turnsLeft: Int,
    val nextDir: Int? = null,
    val nextDropped: Boolean? = null
)

data class TileCell(
    val type: TileType = TileType.EMPTY,
    val dir: Int = 0, // 0: '/' or N, 1: '\' or E, 2: S, 3: W
    val color: BeamColor = BeamColor.CYAN,
    val reqColor: BeamColor = BeamColor.CYAN,
    val filterColor: BeamColor = BeamColor.AMBER,
    val portalId: String = "A",
    val echoDelay: Int = 0,
    val echoQueue: EchoQueue? = null,
    val dropped: Boolean = false,
    val rotatable: Boolean = true,
    val slidable: Boolean = false
)

data class LevelMeta(
    val id: String,
    val chapter: Int,
    val num: Int,
    val name: String,
    val par: Int,
    val hint: String,
    val grid: List<List<TileCell>>,
    val solvedGrid: List<List<TileCell>>? = null,
    val isDaily: Boolean = false,
    val isSeeded: Boolean = false
)

data class BeamSegment(
    val r1: Float,
    val c1: Float,
    val r2: Float,
    val c2: Float,
    val color: BeamColor,
    val dir: Int
)

data class TargetState(
    val satisfied: Boolean,
    val received: BeamColor?
)

data class OpticSimulationResult(
    val segments: List<BeamSegment>,
    val targetStates: Map<String, TargetState>,
    val satisfiedCount: Int,
    val totalTargets: Int,
    val won: Boolean
)

data class GameSnapshot(
    val grid: List<List<TileCell>>,
    val moves: Int,
    val anchorLocked: Boolean,
    val selectedSlider: Pair<Int, Int>?
)

data class AchievementDef(
    val id: String,
    val title: String,
    val desc: String,
    val reward: Int
)

data class CareerStats(
    val levelsCleared: Int = 0,
    val totalMoves: Int = 0,
    val physicsCollisions: Int = 0,
    val echoesTriggered: Int = 0,
    val hintsUsed: Int = 0,
    val bundlesBuilt: Int = 0
)

data class CountryOption(
    val code: String,
    val flag: String,
    val name: String
)

data class LeaderboardEntry(
    val rank: Int,
    val countryFlag: String,
    val countryCode: String,
    val name: String,
    val diamonds: Int,
    val coins: Int,
    val isPlayer: Boolean
)

data class PlayerSaveState(
    val shards: Int = 120,
    val coins: Int = 250,
    val playerName: String = "You",
    val playerCountryCode: String = "IN",
    val theme: VisualThemeId = VisualThemeId.PARCHMENT,
    val skin: PrismSkinId = PrismSkinId.CRYSTAL,
    val soundPack: SoundPackId = SoundPackId.CHIMES,
    val unlockedThemes: Set<String> = setOf("parchment"),
    val unlockedSkins: Set<String> = setOf("crystal"),
    val unlockedSounds: Set<String> = setOf("chimes"),
    val muted: Boolean = false,
    val voiceCues: Boolean = false,
    val showVectors: Boolean = true,
    val gravityPreset: GravityPreset = GravityPreset.EARTH,
    val gravity: Float = 9.8f,
    val restitution: Float = 0.55f,
    val timeScale: Float = 1.0f,
    val tierOverride: String = "AUTO",
    val campaignStars: Map<String, Int> = emptyMap(),
    val seededSolved: Map<String, Int> = emptyMap(),
    val dailyCompleted: Map<String, Int> = emptyMap(),
    val dailyStreak: Int = 0,
    val lastDailyDate: String = "",
    val achievements: Map<String, Long> = emptyMap(),
    val stats: CareerStats = CareerStats()
)
