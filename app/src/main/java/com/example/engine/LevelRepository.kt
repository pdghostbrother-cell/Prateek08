package com.example.engine

import com.example.model.AchievementDef
import com.example.model.BeamColor
import com.example.model.LevelMeta
import com.example.model.TileCell
import com.example.model.TileType
import kotlin.math.max

object LevelRepository {

    val ACHIEVEMENTS = listOf(
        AchievementDef("first_light", "First Refraction", "Clear your first optical puzzle", 15),
        AchievementDef("ch1_master", "Impulse Adept", "Clear all 6 Chapter 1 levels", 40),
        AchievementDef("ch2_master", "Temporal Steward", "Clear all 6 Chapter 2 levels", 50),
        AchievementDef("ch3_master", "Prism Grandmaster", "Clear all 18 Campaign levels", 100),
        AchievementDef("three_star_5", "Precision Optics", "Earn 3 Stars on 5 Campaign levels", 35),
        AchievementDef("collision_25", "Momentum Engineer", "Trigger 25 rigid-body impulse collisions", 25),
        AchievementDef("echo_15", "Chrono Harmonic", "Manifest 15 temporal echo transitions", 25),
        AchievementDef("daily_1", "Solar Alignment", "Complete a Daily Challenge", 30),
        AchievementDef("seeded_5", "Cartographer", "Clear 5 Seeded Challenge levels", 35),
        AchievementDef("bundle_1", "Archive Architect", "Build the 50 MB+ Asset Bundle", 50),
        AchievementDef("collector", "Atelier Patron", "Unlock an item in the Chrono-Shop", 20),
        AchievementDef("century_moves", "Relentless Physicist", "Make 100 tactical moves", 25)
    )

    fun buildEmptyGrid(rows: Int, cols: Int): MutableList<MutableList<TileCell>> {
        return MutableList(rows) {
            MutableList(cols) { TileCell(type = TileType.EMPTY, rotatable = false) }
        }
    }

    fun cloneGrid(grid: List<List<TileCell>>): MutableList<MutableList<TileCell>> {
        return grid.map { row ->
            row.map { cell ->
                cell.copy(echoQueue = cell.echoQueue?.copy())
            }.toMutableList()
        }.toMutableList()
    }

    val CAMPAIGN_LEVELS: List<LevelMeta> by lazy { createCampaignLevels() }

    private fun createCampaignLevels(): List<LevelMeta> {
        val list = mutableListOf<LevelMeta>()

        // Lv 1: First Refraction (4x4, Par 2)
        run {
            val g = buildEmptyGrid(4, 4)
            g[0][0] = TileCell(TileType.EMITTER, dir = 1, color = BeamColor.CYAN, rotatable = false)
            g[0][3] = TileCell(TileType.MIRROR, dir = 0)
            g[3][3] = TileCell(TileType.MIRROR, dir = 1)
            g[3][1] = TileCell(TileType.TARGET, reqColor = BeamColor.CYAN, rotatable = false)
            list.add(LevelMeta("c1", 1, 1, "First Refraction", 2, "Rotate both corner mirrors so the Cyan beam bends South, then West into the Target.", g))
        }

        // Lv 2: Beam Splitter (4x4, Par 3)
        run {
            val g = buildEmptyGrid(4, 4)
            g[0][1] = TileCell(TileType.EMITTER, dir = 2, color = BeamColor.CYAN, rotatable = false)
            g[2][1] = TileCell(TileType.SPLITTER, dir = 0)
            g[3][1] = TileCell(TileType.MIRROR, dir = 1)
            g[3][0] = TileCell(TileType.TARGET, reqColor = BeamColor.CYAN, rotatable = false)
            g[2][3] = TileCell(TileType.MIRROR, dir = 1)
            g[0][3] = TileCell(TileType.TARGET, reqColor = BeamColor.CYAN, rotatable = false)
            list.add(LevelMeta("c2", 1, 2, "Beam Splitter", 3, "Set the Splitter to \\ so half the beam passes South and half reflects East.", g))
        }

        // Lv 3: Spring Harmonic (4x4, Par 3)
        run {
            val g = buildEmptyGrid(4, 4)
            g[3][0] = TileCell(TileType.EMITTER, dir = 0, color = BeamColor.AMBER, rotatable = false)
            g[1][0] = TileCell(TileType.SPRING_BUMPER, dir = 1)
            g[1][2] = TileCell(TileType.MIRROR, dir = 0)
            g[3][2] = TileCell(TileType.SPRING_BUMPER, dir = 0)
            g[3][3] = TileCell(TileType.TARGET, reqColor = BeamColor.AMBER, rotatable = false)
            list.add(LevelMeta("c3", 1, 3, "Spring Harmonic", 3, "Spring Bumpers oscillate with Hooke's Law when tapped. Align all 3 reflectors.", g))
        }

        // Lv 4: Impulse Rail (4x4, Par 3)
        run {
            val g = buildEmptyGrid(4, 4)
            g[0][0] = TileCell(TileType.EMITTER, dir = 1, color = BeamColor.CYAN, rotatable = false)
            g[0][2] = TileCell(TileType.MIRROR, dir = 0)
            g[2][1] = TileCell(TileType.SLIDER, dir = 0, rotatable = false, slidable = true)
            g[2][3] = TileCell(TileType.WALL, rotatable = false)
            g[2][0] = TileCell(TileType.MIRROR, dir = 0)
            g[1][0] = TileCell(TileType.TARGET, reqColor = BeamColor.CYAN, rotatable = false)
            list.add(LevelMeta("c4", 1, 4, "Impulse Rail", 3, "Push the Sliding Prism East into column 2, then align the two static mirrors.", g))
        }

        // Lv 5: Momentum Transfer (5x5, Par 4)
        run {
            val g = buildEmptyGrid(5, 5)
            g[0][2] = TileCell(TileType.EMITTER, dir = 2, color = BeamColor.AMBER, rotatable = false)
            g[2][0] = TileCell(TileType.SLIDER, dir = 1, rotatable = false, slidable = true)
            g[2][1] = TileCell(TileType.SLIDER, dir = 0, rotatable = false, slidable = true)
            g[0][1] = TileCell(TileType.MIRROR, dir = 0)
            g[0][0] = TileCell(TileType.MIRROR, dir = 1)
            g[4][0] = TileCell(TileType.MIRROR, dir = 0)
            g[4][4] = TileCell(TileType.TARGET, reqColor = BeamColor.AMBER, rotatable = false)
            list.add(LevelMeta("c5", 1, 5, "Momentum Transfer", 4, "Push the left Slider East to transfer elastic impulse into the second Slider!", g))
        }

        // Lv 6: Chromatic Synthesis (5x5, Par 4)
        run {
            val g = buildEmptyGrid(5, 5)
            g[0][0] = TileCell(TileType.EMITTER, dir = 2, color = BeamColor.CYAN, rotatable = false)
            g[2][0] = TileCell(TileType.MIRROR, dir = 0)
            g[4][4] = TileCell(TileType.EMITTER, dir = 3, color = BeamColor.AMBER, rotatable = false)
            g[4][2] = TileCell(TileType.MIRROR, dir = 0)
            g[1][2] = TileCell(TileType.MIRROR, dir = 1)
            g[1][4] = TileCell(TileType.MIRROR, dir = 0)
            g[2][4] = TileCell(TileType.TARGET, reqColor = BeamColor.WHITE, rotatable = false)
            list.add(LevelMeta("c6", 1, 6, "Chromatic Synthesis", 4, "Cyan + Amber combine into White light! Route both emitters onto the White Core.", g))
        }

        // Lv 7: Echoes in Glass (4x4, Par 3)
        run {
            val g = buildEmptyGrid(4, 4)
            g[0][0] = TileCell(TileType.EMITTER, dir = 1, color = BeamColor.CYAN, rotatable = false)
            g[0][2] = TileCell(TileType.MIRROR, dir = 0, echoDelay = 1)
            g[2][2] = TileCell(TileType.MIRROR, dir = 0)
            g[2][3] = TileCell(TileType.MIRROR, dir = 0)
            g[3][3] = TileCell(TileType.TARGET, reqColor = BeamColor.CYAN, rotatable = false)
            list.add(LevelMeta("c7", 2, 7, "Echoes in Glass", 3, "Echo tiles (E+1) manifest 1 move after rotation. Queue (0,2) first, then align the rest!", g))
        }

        // Lv 8: Pendulum Swing (4x4, Par 3)
        run {
            val g = buildEmptyGrid(4, 4)
            g[3][0] = TileCell(TileType.EMITTER, dir = 0, color = BeamColor.MAGENTA, rotatable = false)
            g[1][0] = TileCell(TileType.PENDULUM, dir = 1)
            g[1][3] = TileCell(TileType.MIRROR, dir = 0)
            g[3][3] = TileCell(TileType.PENDULUM, dir = 1)
            g[3][1] = TileCell(TileType.TARGET, reqColor = BeamColor.MAGENTA, rotatable = false)
            list.add(LevelMeta("c8", 2, 8, "Pendulum Swing", 3, "Tap suspended Pendulums to swing them under gravity into their opposite angle.", g))
        }

        // Lv 9: Double Horizon (5x5, Par 4)
        run {
            val g = buildEmptyGrid(5, 5)
            g[0][0] = TileCell(TileType.EMITTER, dir = 2, color = BeamColor.AMBER, rotatable = false)
            g[3][0] = TileCell(TileType.MIRROR, dir = 0, echoDelay = 2)
            g[3][4] = TileCell(TileType.MIRROR, dir = 1, echoDelay = 1)
            g[0][4] = TileCell(TileType.MIRROR, dir = 0)
            g[0][2] = TileCell(TileType.MIRROR, dir = 1)
            g[2][2] = TileCell(TileType.TARGET, reqColor = BeamColor.AMBER, rotatable = false)
            list.add(LevelMeta("c9", 2, 9, "Double Horizon", 4, "Queue the E+2 mirror first, then E+1, then rotate the instant mirrors so all lock together.", g))
        }

        // Lv 10: Gravity Drop (5x5, Par 4)
        run {
            val g = buildEmptyGrid(5, 5)
            g[2][0] = TileCell(TileType.EMITTER, dir = 1, color = BeamColor.CYAN, rotatable = false)
            g[2][2] = TileCell(TileType.DROP_WEIGHT, dir = 1, dropped = false)
            g[4][1] = TileCell(TileType.SLIDER, dir = 1, rotatable = false, slidable = true)
            g[4][4] = TileCell(TileType.MIRROR, dir = 1)
            g[1][4] = TileCell(TileType.DROP_WEIGHT, dir = 1, dropped = false)
            g[1][1] = TileCell(TileType.TARGET, reqColor = BeamColor.CYAN, rotatable = false)
            list.add(LevelMeta("c10", 2, 10, "Gravity Drop", 4, "Tap elevated Drop-Weights to drop them onto the deck under gravity and intercept the ray!", g))
        }

        // Lv 11: Anchored Time (5x5, Par 4)
        run {
            val g = buildEmptyGrid(5, 5)
            g[0][0] = TileCell(TileType.EMITTER, dir = 1, color = BeamColor.MAGENTA, rotatable = false)
            g[0][2] = TileCell(TileType.SPLITTER, dir = 0, echoDelay = 1)
            g[0][4] = TileCell(TileType.MIRROR, dir = 0)
            g[2][4] = TileCell(TileType.TARGET, reqColor = BeamColor.MAGENTA, rotatable = false)
            g[3][2] = TileCell(TileType.MIRROR, dir = 0, echoDelay = 1)
            g[3][4] = TileCell(TileType.TARGET, reqColor = BeamColor.MAGENTA, rotatable = false)
            g[2][1] = TileCell(TileType.ECHO_ANCHOR, dir = 0, rotatable = false)
            list.add(LevelMeta("c11", 2, 11, "Anchored Time", 4, "Use the Echo Anchor to freeze/release pending echoes, or sequence your E+1 rotations.", g))
        }

        // Lv 12: Harmonic Resonance (5x5, Par 5)
        run {
            val g = buildEmptyGrid(5, 5)
            g[4][2] = TileCell(TileType.EMITTER, dir = 0, color = BeamColor.CYAN, rotatable = false)
            g[2][2] = TileCell(TileType.SPLITTER, dir = 1)
            g[0][2] = TileCell(TileType.MIRROR, dir = 0, echoDelay = 1)
            g[0][0] = TileCell(TileType.TARGET, reqColor = BeamColor.CYAN, rotatable = false)
            g[2][4] = TileCell(TileType.SPRING_BUMPER, dir = 0)
            g[4][4] = TileCell(TileType.PENDULUM, dir = 1)
            g[4][3] = TileCell(TileType.TARGET, reqColor = BeamColor.CYAN, rotatable = false)
            list.add(LevelMeta("c12", 2, 12, "Harmonic Resonance", 5, "Split North & East, queue the E+1 top mirror, and align the Spring Bumper and Pendulum.", g))
        }

        // Lv 13: Phase Tunnel (5x5, Par 4)
        run {
            val g = buildEmptyGrid(5, 5)
            for (r in 0 until 5) g[r][2] = TileCell(TileType.WALL, rotatable = false)
            g[0][0] = TileCell(TileType.EMITTER, dir = 1, color = BeamColor.CYAN, rotatable = false)
            g[0][1] = TileCell(TileType.MIRROR, dir = 0)
            g[3][1] = TileCell(TileType.PORTAL, portalId = "A", rotatable = false)
            g[1][3] = TileCell(TileType.PORTAL, portalId = "A", rotatable = false)
            g[4][3] = TileCell(TileType.MIRROR, dir = 0)
            g[4][4] = TileCell(TileType.MIRROR, dir = 1)
            g[2][4] = TileCell(TileType.MIRROR, dir = 0)
            g[2][3] = TileCell(TileType.TARGET, reqColor = BeamColor.CYAN, rotatable = false)
            list.add(LevelMeta("c13", 3, 13, "Phase Tunnel", 4, "Portals teleport beams across the solid wall while preserving ray direction.", g))
        }

        // Lv 14: Polarized Spectrum (5x5, Par 4)
        run {
            val g = buildEmptyGrid(5, 5)
            g[0][2] = TileCell(TileType.EMITTER, dir = 2, color = BeamColor.WHITE, rotatable = false)
            g[2][2] = TileCell(TileType.SPLITTER, dir = 1)
            g[3][2] = TileCell(TileType.FILTER, dir = 1, filterColor = BeamColor.AMBER)
            g[4][2] = TileCell(TileType.TARGET, reqColor = BeamColor.AMBER, rotatable = false)
            g[2][1] = TileCell(TileType.FILTER, dir = 0, filterColor = BeamColor.MAGENTA)
            g[2][0] = TileCell(TileType.MIRROR, dir = 0)
            g[0][0] = TileCell(TileType.TARGET, reqColor = BeamColor.MAGENTA, rotatable = false)
            list.add(LevelMeta("c14", 3, 14, "Polarized Spectrum", 4, "Rotate Polarizing Filters so their pass-axis aligns with the incoming beam!", g))
        }

        // Lv 15: Elastic Cascade (5x5, Par 5)
        run {
            val g = buildEmptyGrid(5, 5)
            g[4][0] = TileCell(TileType.EMITTER, dir = 1, color = BeamColor.AMBER, rotatable = false)
            g[3][2] = TileCell(TileType.SLIDER, dir = 0, rotatable = false, slidable = true)
            g[2][2] = TileCell(TileType.DROP_WEIGHT, dir = 1, dropped = false)
            g[2][0] = TileCell(TileType.PORTAL, portalId = "A", rotatable = false)
            g[0][4] = TileCell(TileType.PORTAL, portalId = "A", rotatable = false)
            g[0][3] = TileCell(TileType.SPRING_BUMPER, dir = 1)
            g[3][3] = TileCell(TileType.MIRROR, dir = 0)
            g[3][4] = TileCell(TileType.MIRROR, dir = 0)
            g[4][4] = TileCell(TileType.TARGET, reqColor = BeamColor.AMBER, rotatable = false)
            g[4][3] = TileCell(TileType.WALL, rotatable = false)
            g[1][2] = TileCell(TileType.WALL, rotatable = false)
            list.add(LevelMeta("c15", 3, 15, "Elastic Cascade", 5, "Push the Slider South, drop the Weight, and let the Portal carry the beam across!", g))
        }

        // Lv 16: Tri-Color Prism (5x5, Par 6)
        run {
            val g = buildEmptyGrid(5, 5)
            g[0][0] = TileCell(TileType.EMITTER, dir = 1, color = BeamColor.WHITE, rotatable = false)
            g[0][2] = TileCell(TileType.SPLITTER, dir = 0)
            g[0][3] = TileCell(TileType.FILTER, dir = 0, filterColor = BeamColor.CYAN)
            g[0][4] = TileCell(TileType.MIRROR, dir = 0)
            g[2][4] = TileCell(TileType.TARGET, reqColor = BeamColor.CYAN, rotatable = false)
            g[2][2] = TileCell(TileType.SPLITTER, dir = 1)
            g[3][2] = TileCell(TileType.FILTER, dir = 0, filterColor = BeamColor.AMBER)
            g[4][2] = TileCell(TileType.MIRROR, dir = 0)
            g[2][1] = TileCell(TileType.FILTER, dir = 1, filterColor = BeamColor.MAGENTA)
            g[2][0] = TileCell(TileType.MIRROR, dir = 1)
            g[1][0] = TileCell(TileType.MIRROR, dir = 0)
            g[1][3] = TileCell(TileType.MIRROR, dir = 0)
            g[4][3] = TileCell(TileType.TARGET, reqColor = BeamColor.WHITE, rotatable = false)
            list.add(LevelMeta("c16", 3, 16, "Tri-Color Prism", 6, "Split White into Cyan, Amber, and Magenta, then recombine Amber + Magenta into White!", g))
        }

        // Lv 17: Temporal Labyrinth (5x5, Par 6)
        run {
            val g = buildEmptyGrid(5, 5)
            g[4][0] = TileCell(TileType.EMITTER, dir = 0, color = BeamColor.CYAN, rotatable = false)
            g[2][0] = TileCell(TileType.PENDULUM, dir = 1, echoDelay = 1)
            g[2][2] = TileCell(TileType.PORTAL, portalId = "A", rotatable = false)
            g[0][3] = TileCell(TileType.PORTAL, portalId = "A", rotatable = false)
            g[0][4] = TileCell(TileType.MIRROR, dir = 0, echoDelay = 2)
            g[2][4] = TileCell(TileType.FILTER, dir = 1, filterColor = BeamColor.MAGENTA)
            g[4][4] = TileCell(TileType.MIRROR, dir = 1)
            g[4][1] = TileCell(TileType.MIRROR, dir = 0)
            g[3][1] = TileCell(TileType.TARGET, reqColor = BeamColor.MAGENTA, rotatable = false)
            g[1][1] = TileCell(TileType.ECHO_ANCHOR, dir = 0, rotatable = false)
            g[1][2] = TileCell(TileType.WALL, rotatable = false)
            g[3][2] = TileCell(TileType.WALL, rotatable = false)
            list.add(LevelMeta("c17", 3, 17, "Temporal Labyrinth", 6, "Queue the E+2 mirror first, then the E+1 Pendulum, then align the Filter and Mirrors.", g))
        }

        // Lv 18: Chrono-Prism Finale (5x5, Par 7)
        run {
            val g = buildEmptyGrid(5, 5)
            g[0][0] = TileCell(TileType.EMITTER, dir = 1, color = BeamColor.WHITE, rotatable = false)
            g[0][2] = TileCell(TileType.SPLITTER, dir = 0)
            g[0][3] = TileCell(TileType.FILTER, dir = 0, filterColor = BeamColor.CYAN)
            g[0][4] = TileCell(TileType.PORTAL, portalId = "A", rotatable = false)
            g[3][0] = TileCell(TileType.PORTAL, portalId = "A", rotatable = false)
            g[2][1] = TileCell(TileType.SLIDER, dir = 1, rotatable = false, slidable = true)
            g[4][1] = TileCell(TileType.MIRROR, dir = 0)
            g[4][4] = TileCell(TileType.TARGET, reqColor = BeamColor.CYAN, rotatable = false)
            g[1][2] = TileCell(TileType.FILTER, dir = 1, filterColor = BeamColor.AMBER)
            g[2][2] = TileCell(TileType.DROP_WEIGHT, dir = 0, dropped = false)
            g[2][0] = TileCell(TileType.PENDULUM, dir = 0, echoDelay = 1)
            g[1][0] = TileCell(TileType.TARGET, reqColor = BeamColor.AMBER, rotatable = false)
            list.add(LevelMeta("c18", 3, 18, "Chrono-Prism Finale", 7, "Unite every physics & optical discipline: Portal, Slider, Drop-Weight, Filter, and E+1 Pendulum!", g))
        }

        return list
    }

    private class Mulberry32(seed: UInt) {
        private var a: UInt = seed
        fun next(): Double {
            a += 0x6D2B79F5u
            var t = (a xor (a shr 15)) * (1u or a)
            t = (t + (t xor (t shr 7)) * (61u or t)) xor t
            return (t xor (t shr 14)).toDouble() / 4294967296.0
        }
        fun nextInt(bound: Int): Int = (next() * bound).toInt().coerceIn(0, bound - 1)
    }

    fun hashString(str: String): UInt {
        var h = 2166136261u
        for (ch in str) {
            h = h xor ch.code.toUInt()
            h *= 16777619u
        }
        return h
    }

    fun generateProceduralLevel(
        seed: UInt,
        size: Int,
        difficulty: String,
        label: String? = null,
        isDaily: Boolean = false,
        isSeeded: Boolean = false,
        numOverride: Int? = null
    ): LevelMeta {
        val rng = Mulberry32(seed)
        val n = if (size == 5) 5 else 4
        val colors = listOf(BeamColor.CYAN, BeamColor.AMBER, BeamColor.MAGENTA)

        for (attempt in 0 until 60) {
            val g = buildEmptyGrid(n, n)
            val mainColor = colors[rng.nextInt(colors.size)]

            val edge = rng.nextInt(4)
            var er = 0; var ec = 0; var ed = 1
            when (edge) {
                0 -> { er = 0; ec = rng.nextInt(n); ed = 2 }
                1 -> { er = rng.nextInt(n); ec = n - 1; ed = 3 }
                2 -> { er = n - 1; ec = rng.nextInt(n); ed = 0 }
                else -> { er = rng.nextInt(n); ec = 0; ed = 1 }
            }
            g[er][ec] = TileCell(TileType.EMITTER, dir = ed, color = mainColor, rotatable = false)

            var cr = er; var cc = ec; var cd = ed
            val targetTurns = when (difficulty) {
                "Apprentice" -> 2
                "Adept" -> 3
                else -> 4
            }
            val pathCells = mutableSetOf("$er,$ec")
            data class PlacedTile(val r: Int, val c: Int, val solvedDir: Int)
            val placedTiles = mutableListOf<PlacedTile>()
            var ok = true

            for (t in 0 until targetTurns) {
                val candidates = mutableListOf<Pair<Int, Int>>()
                var sr = cr + OpticRaytracer.DIR_DR[cd]
                var sc = cc + OpticRaytracer.DIR_DC[cd]
                while (sr in 0 until n && sc in 0 until n) {
                    if (g[sr][sc].type != TileType.EMPTY) break
                    candidates.add(sr to sc)
                    sr += OpticRaytracer.DIR_DR[cd]
                    sc += OpticRaytracer.DIR_DC[cd]
                }
                if (candidates.isEmpty()) { ok = false; break }
                val pick = candidates[rng.nextInt(candidates.size)]
                val mr = pick.first; val mc = pick.second

                var tr = cr + OpticRaytracer.DIR_DR[cd]
                var tc = cc + OpticRaytracer.DIR_DC[cd]
                while (tr != mr || tc != mc) {
                    pathCells.add("$tr,$tc")
                    tr += OpticRaytracer.DIR_DR[cd]
                    tc += OpticRaytracer.DIR_DC[cd]
                }
                pathCells.add("$mr,$mc")

                val optDirs = listOf((cd + 1) % 4, (cd + 3) % 4).filter { nd ->
                    val nr = mr + OpticRaytracer.DIR_DR[nd]
                    val nc = mc + OpticRaytracer.DIR_DC[nd]
                    nr in 0 until n && nc in 0 until n && g[nr][nc].type == TileType.EMPTY
                }
                if (optDirs.isEmpty()) { ok = false; break }
                val nd = optDirs[rng.nextInt(optDirs.size)]
                val ori = if ((cd xor 1) == nd) 0 else 1

                val roll = rng.next()
                val tileType = when {
                    difficulty != "Apprentice" && roll < 0.25 -> TileType.SPRING_BUMPER
                    difficulty == "Architect" && roll < 0.45 -> TileType.PENDULUM
                    else -> TileType.MIRROR
                }
                val echoD = if (difficulty == "Architect" && t == 0 && rng.next() < 0.6) 1 else 0
                g[mr][mc] = TileCell(tileType, dir = ori, echoDelay = echoD)
                placedTiles.add(PlacedTile(mr, mc, ori))
                cr = mr; cc = mc; cd = nd
            }

            if (!ok || placedTiles.size < 2) continue

            val tCands = mutableListOf<Pair<Int, Int>>()
            var fr = cr + OpticRaytracer.DIR_DR[cd]
            var fc = cc + OpticRaytracer.DIR_DC[cd]
            while (fr in 0 until n && fc in 0 until n) {
                if (g[fr][fc].type != TileType.EMPTY) break
                tCands.add(fr to fc)
                fr += OpticRaytracer.DIR_DR[cd]
                fc += OpticRaytracer.DIR_DC[cd]
            }
            if (tCands.isEmpty()) continue
            val tPos = tCands.last()
            g[tPos.first][tPos.second] = TileCell(TileType.TARGET, reqColor = mainColor, rotatable = false)

            var xr = cr + OpticRaytracer.DIR_DR[cd]
            var xc = cc + OpticRaytracer.DIR_DC[cd]
            while (xr != tPos.first || xc != tPos.second) {
                pathCells.add("$xr,$xc")
                xr += OpticRaytracer.DIR_DR[cd]
                xc += OpticRaytracer.DIR_DC[cd]
            }
            pathCells.add("${tPos.first},${tPos.second}")

            for (r in 0 until n) {
                for (c in 0 until n) {
                    if (g[r][c].type == TileType.EMPTY && !pathCells.contains("$r,$c") && rng.next() < 0.28) {
                        g[r][c] = TileCell(TileType.WALL, rotatable = false)
                    }
                }
            }

            val solvedTrace = OpticRaytracer.simulate(g)
            if (!solvedTrace.won) continue

            val solvedGrid = cloneGrid(g)
            var scrambleCount = 0
            for (i in placedTiles.indices) {
                val p = placedTiles[i]
                if (i == placedTiles.lastIndex || rng.next() < 0.85) {
                    val cur = g[p.r][p.c]
                    g[p.r][p.c] = cur.copy(dir = (cur.dir + 1) % 2)
                    scrambleCount++
                }
            }

            val startTrace = OpticRaytracer.simulate(g)
            if (startTrace.won || scrambleCount == 0) continue

            return LevelMeta(
                id = "proc_$seed",
                chapter = 0,
                num = numOverride ?: seed.toInt(),
                name = label ?: "Seed #$seed ($difficulty)",
                par = max(2, scrambleCount),
                hint = "Trace back from the Target to the Emitter. Queue any E+1 Echo tiles first!",
                grid = g,
                solvedGrid = solvedGrid,
                isDaily = isDaily,
                isSeeded = isSeeded
            )
        }

        val fb = CAMPAIGN_LEVELS.first()
        return fb.copy(
            id = "proc_fb_$seed",
            chapter = 0,
            num = numOverride ?: seed.toInt(),
            name = label ?: "Seed #$seed",
            grid = cloneGrid(fb.grid),
            isDaily = isDaily,
            isSeeded = isSeeded
        )
    }
}
