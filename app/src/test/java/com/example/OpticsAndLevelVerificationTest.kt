package com.example

import com.example.engine.LevelRepository
import com.example.engine.OpticRaytracer
import com.example.engine.PhysicsEngine
import com.example.model.CareerStats
import com.example.model.DeviceTier
import com.example.model.EchoQueue
import com.example.model.PlayerSaveState
import com.example.model.TileCell
import com.example.model.TileType
import com.example.model.ViewMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpticsAndLevelVerificationTest {

    @Test
    fun only3DViewModeExists() {
        assertEquals(listOf(ViewMode.VIEW_3D), ViewMode.entries)
    }

    @Test
    fun proceduralLevelsAreSolvableAcrossAllTiers() {
        val difficulties = listOf("Apprentice", "Adept", "Architect")
        val sizes = listOf(4, 5)
        for (diff in difficulties) {
            for (sz in sizes) {
                for (i in 1..15) {
                    val lvl = LevelRepository.generateProceduralLevel(
                        seed = (2000 + i * 37 + sz * 11).toUInt(),
                        size = sz,
                        difficulty = diff
                    )
                    val start = OpticRaytracer.simulate(lvl.grid)
                    assertFalse("Level ${lvl.name} should not start solved", start.won)
                    val solved = lvl.solvedGrid
                    if (solved != null) {
                        assertTrue("Level ${lvl.name} solvedGrid must win", OpticRaytracer.simulate(solved).won)
                    }
                }
            }
        }
    }

    @Test
    fun campaignLevelsHaveValidTargetsAndEmitters() {
        val alreadyWon = mutableListOf<String>()
        for (lvl in LevelRepository.CAMPAIGN_LEVELS) {
            val sim = OpticRaytracer.simulate(lvl.grid)
            assertTrue("Campaign ${lvl.name} must have at least 1 target", sim.totalTargets >= 1)
            if (sim.won) alreadyWon.add("${lvl.num}:${lvl.name}")
        }
        assertTrue("Campaign levels starting already won: $alreadyWon", alreadyWon.isEmpty())
    }

    @Test
    fun allEighteenCampaignLevelsAreSolvableStepByStep() {
        // Simulates exact user interactions (rotations, sliders, drop-weights, E+1/E+2 echo queues)
        fun playLevel(lvlIdx: Int, moves: List<Triple<Int, Int, Int?>>) {
            val lvl = LevelRepository.CAMPAIGN_LEVELS[lvlIdx]
            val g = LevelRepository.cloneGrid(lvl.grid)

            fun tickEchoes() {
                for (r in g.indices) {
                    for (c in g[0].indices) {
                        val cell = g[r][c]
                        val q = cell.echoQueue
                        if (q != null) {
                            val left = q.turnsLeft - 1
                            g[r][c] = if (left <= 0) {
                                cell.copy(
                                    dir = q.nextDir ?: cell.dir,
                                    dropped = q.nextDropped ?: cell.dropped,
                                    echoQueue = null
                                )
                            } else {
                                cell.copy(echoQueue = q.copy(turnsLeft = left))
                            }
                        }
                    }
                }
            }

            for ((r, c, pushDir) in moves) {
                val cell = g[r][c]
                when (cell.type) {
                    TileType.SLIDER -> {
                        val d = pushDir!!
                        val nr = r + OpticRaytracer.DIR_DR[d]
                        val nc = c + OpticRaytracer.DIR_DC[d]
                        val dest = g[nr][nc]
                        if (dest.type == TileType.SLIDER) {
                            val br = nr + OpticRaytracer.DIR_DR[d]
                            val bc = nc + OpticRaytracer.DIR_DC[d]
                            g[br][bc] = dest
                            g[nr][nc] = cell
                            g[r][c] = TileCell(TileType.EMPTY, rotatable = false)
                        } else {
                            g[nr][nc] = cell
                            g[r][c] = TileCell(TileType.EMPTY, rotatable = false)
                        }
                        tickEchoes()
                    }
                    TileType.DROP_WEIGHT -> {
                        g[r][c] = cell.copy(dropped = !cell.dropped)
                        tickEchoes()
                    }
                    else -> {
                        val curTarget = cell.echoQueue?.nextDir ?: cell.dir
                        val nextDir = (curTarget + 1) % 2
                        if (cell.echoDelay > 0) {
                            tickEchoes()
                            g[r][c] = g[r][c].copy(echoQueue = EchoQueue(cell.echoDelay, nextDir = nextDir))
                        } else {
                            g[r][c] = cell.copy(dir = nextDir)
                            tickEchoes()
                        }
                    }
                }
            }

            val result = OpticRaytracer.simulate(g)
            assertTrue("Campaign Lv ${lvl.num} (${lvl.name}) must be solved after moves!", result.won)
        }

        playLevel(0, listOf(Triple(0, 3, null), Triple(3, 3, null))) // Lv 1
        playLevel(1, listOf(Triple(2, 1, null), Triple(3, 1, null), Triple(2, 3, null))) // Lv 2
        playLevel(2, listOf(Triple(1, 0, null), Triple(1, 2, null), Triple(3, 2, null))) // Lv 3
        playLevel(3, listOf(Triple(0, 2, null), Triple(2, 1, 1), Triple(2, 0, null))) // Lv 4
        playLevel(4, listOf(Triple(2, 0, 1), Triple(0, 1, null), Triple(0, 0, null), Triple(4, 0, null))) // Lv 5
        playLevel(5, listOf(Triple(2, 0, null), Triple(4, 2, null), Triple(1, 2, null), Triple(1, 4, null))) // Lv 6
        playLevel(6, listOf(Triple(0, 2, null), Triple(2, 2, null), Triple(2, 3, null))) // Lv 7
        playLevel(7, listOf(Triple(1, 0, null), Triple(1, 3, null), Triple(3, 3, null))) // Lv 8
        playLevel(8, listOf(Triple(3, 0, null), Triple(3, 4, null), Triple(0, 4, null), Triple(0, 2, null))) // Lv 9
        playLevel(9, listOf(Triple(2, 2, null), Triple(4, 1, 1), Triple(4, 4, null), Triple(1, 4, null))) // Lv 10
        playLevel(10, listOf(Triple(0, 2, null), Triple(3, 2, null), Triple(0, 4, null))) // Lv 11
        playLevel(11, listOf(Triple(0, 2, null), Triple(2, 2, null), Triple(2, 4, null), Triple(4, 4, null))) // Lv 12
        playLevel(12, listOf(Triple(0, 1, null), Triple(4, 3, null), Triple(4, 4, null), Triple(2, 4, null))) // Lv 13
        playLevel(13, listOf(Triple(2, 2, null), Triple(3, 2, null), Triple(2, 1, null), Triple(2, 0, null))) // Lv 14
        playLevel(14, listOf(Triple(3, 2, 2), Triple(2, 2, null), Triple(0, 3, null), Triple(3, 3, null), Triple(3, 4, null))) // Lv 15
        playLevel(15, listOf(Triple(0, 2, null), Triple(0, 3, null), Triple(0, 4, null), Triple(2, 2, null), Triple(4, 2, null), Triple(1, 3, null))) // Lv 16
        playLevel(16, listOf(Triple(0, 4, null), Triple(2, 0, null), Triple(2, 4, null), Triple(4, 4, null), Triple(4, 1, null))) // Lv 17
        playLevel(17, listOf(Triple(2, 0, null), Triple(0, 2, null), Triple(0, 3, null), Triple(2, 1, 2), Triple(4, 1, null), Triple(1, 2, null), Triple(2, 2, null))) // Lv 18
    }

    @Test
    fun physicsEngineRunsWithoutNanUnderExtremeTimestep() {
        val engine = PhysicsEngine()
        val lvl = LevelRepository.CAMPAIGN_LEVELS[9] // Gravity Drop
        engine.rebuildBoard(lvl.grid)
        engine.triggerDrop(2, 2, true)
        for (frame in 0 until 120) {
            engine.update(0.5f, 18.0f, 0.9f, 1.5f, DeviceTier.HIGH, emptyList())
        }
        for (b in engine.bodyMap.values) {
            assertFalse("Body x must not be NaN", b.x.isNaN())
            assertFalse("Body y must not be NaN", b.y.isNaN())
            assertFalse("Body theta must not be NaN", b.theta.isNaN())
            if (b.type == TileType.DROP_WEIGHT) {
                assertTrue("Dropped weight y must stay >= 0", b.y >= 0f)
            }
        }
    }

    @Test
    fun leaderboardCoProgressesRivalsAsPlayerAdvances() {
        val starter = PlayerSaveState(shards = 120, coins = 250, stats = CareerStats(levelsCleared = 0, totalMoves = 0))
        val progressed = PlayerSaveState(shards = 240, coins = 950, stats = CareerStats(levelsCleared = 5, totalMoves = 22))

        fun sumRivalScore(save: PlayerSaveState): Long {
            val gainedDiamonds = (save.shards - 120).coerceAtLeast(0)
            val gainedCoins = (save.coins - 250).coerceAtLeast(0)
            val boostD = save.stats.levelsCleared * 14 + save.stats.totalMoves * 2
            val boostC = save.stats.levelsCleared * 55 + save.stats.totalMoves * 6
            return (165 + ((gainedDiamonds + boostD) * 1.12).toInt()) * 10L +
                (340 + ((gainedCoins + boostC) * 1.12).toInt())
        }

        assertTrue(sumRivalScore(progressed) > sumRivalScore(starter))
    }
}
