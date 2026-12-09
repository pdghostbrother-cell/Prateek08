package com.example.engine

import com.example.model.BeamColor
import com.example.model.BeamSegment
import com.example.model.OpticSimulationResult
import com.example.model.TargetState
import com.example.model.TileCell
import com.example.model.TileType

object OpticRaytracer {
    val DIR_DR = intArrayOf(-1, 0, 1, 0) // 0:N, 1:E, 2:S, 3:W
    val DIR_DC = intArrayOf(0, 1, 0, -1)

    private const val MAX_STEPS = 300
    private const val MAX_BOUNCES = 64

    fun mixColorSet(set: Set<BeamColor>?): BeamColor? {
        if (set == null || set.isEmpty()) return null
        if (set.contains(BeamColor.WHITE) || set.size >= 2) return BeamColor.WHITE
        return set.first()
    }

    fun simulate(grid: List<List<TileCell>>): OpticSimulationResult {
        if (grid.isEmpty() || grid[0].isEmpty()) {
            return OpticSimulationResult(emptyList(), emptyMap(), 0, 0, false)
        }

        val rows = grid.size
        val cols = grid[0].size
        val segments = mutableListOf<BeamSegment>()
        val targetHits = mutableMapOf<String, MutableSet<BeamColor>>()
        val portals = mutableMapOf<String, MutableList<Pair<Int, Int>>>()

        data class RayNode(
            val r: Int,
            val c: Int,
            val dir: Int,
            val color: BeamColor,
            val bounces: Int
        )

        val queue = ArrayDeque<RayNode>()

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cell = grid[r][c]
                when (cell.type) {
                    TileType.PORTAL -> {
                        portals.getOrPut(cell.portalId) { mutableListOf() }.add(r to c)
                    }
                    TileType.EMITTER -> {
                        queue.addLast(RayNode(r, c, cell.dir, cell.color, 0))
                    }
                    TileType.TARGET -> {
                        targetHits["$r,$c"] = mutableSetOf()
                    }
                    else -> Unit
                }
            }
        }

        val visited = mutableSetOf<String>()
        var steps = 0

        while (queue.isNotEmpty() && steps < MAX_STEPS) {
            steps++
            val ray = queue.removeFirst()
            if (ray.bounces > MAX_BOUNCES) continue

            val key = "${ray.r},${ray.c},${ray.dir},${ray.color.name}"
            if (!visited.add(key)) continue

            var cr = ray.r
            var cc = ray.c
            val cd = ray.dir
            val cColor = ray.color
            val segStartR = cr.toFloat()
            val segStartC = cc.toFloat()

            var safety = 0
            while (safety++ < 40) {
                val nr = cr + DIR_DR[cd]
                val nc = cc + DIR_DC[cd]

                if (nr !in 0 until rows || nc !in 0 until cols) {
                    segments.add(
                        BeamSegment(
                            segStartR,
                            segStartC,
                            cr + DIR_DR[cd] * 0.48f,
                            cc + DIR_DC[cd] * 0.48f,
                            cColor,
                            cd
                        )
                    )
                    break
                }

                val cell = grid[nr][nc]
                when (cell.type) {
                    TileType.WALL, TileType.EMITTER, TileType.ECHO_ANCHOR -> {
                        segments.add(
                            BeamSegment(
                                segStartR,
                                segStartC,
                                nr - DIR_DR[cd] * 0.35f,
                                nc - DIR_DC[cd] * 0.35f,
                                cColor,
                                cd
                            )
                        )
                        break
                    }
                    TileType.TARGET -> {
                        segments.add(BeamSegment(segStartR, segStartC, nr.toFloat(), nc.toFloat(), cColor, cd))
                        targetHits["$nr,$nc"]?.add(cColor)
                        break
                    }
                    TileType.MIRROR, TileType.SLIDER, TileType.SPRING_BUMPER, TileType.PENDULUM -> {
                        segments.add(BeamSegment(segStartR, segStartC, nr.toFloat(), nc.toFloat(), cColor, cd))
                        val nd = if (cell.dir % 2 == 0) (cd xor 1) else (3 - cd)
                        queue.addLast(RayNode(nr, nc, nd, cColor, ray.bounces + 1))
                        break
                    }
                    TileType.DROP_WEIGHT -> {
                        if (cell.dropped) {
                            segments.add(BeamSegment(segStartR, segStartC, nr.toFloat(), nc.toFloat(), cColor, cd))
                            val nd = if (cell.dir % 2 == 0) (cd xor 1) else (3 - cd)
                            queue.addLast(RayNode(nr, nc, nd, cColor, ray.bounces + 1))
                            break
                        } else {
                            cr = nr
                            cc = nc
                        }
                    }
                    TileType.SPLITTER -> {
                        segments.add(BeamSegment(segStartR, segStartC, nr.toFloat(), nc.toFloat(), cColor, cd))
                        val nd = if (cell.dir % 2 == 0) (cd xor 1) else (3 - cd)
                        queue.addLast(RayNode(nr, nc, nd, cColor, ray.bounces + 1))
                        queue.addLast(RayNode(nr, nc, cd, cColor, ray.bounces + 1))
                        break
                    }
                    TileType.FILTER -> {
                        val allowNS = (cell.dir % 2 == 0) && (cd == 0 || cd == 2)
                        val allowEW = (cell.dir % 2 == 1) && (cd == 1 || cd == 3)
                        if (!allowNS && !allowEW) {
                            segments.add(
                                BeamSegment(
                                    segStartR,
                                    segStartC,
                                    nr - DIR_DR[cd] * 0.30f,
                                    nc - DIR_DC[cd] * 0.30f,
                                    cColor,
                                    cd
                                )
                            )
                            break
                        }
                        val nextColor = cell.filterColor
                        if (nextColor != cColor) {
                            segments.add(BeamSegment(segStartR, segStartC, nr.toFloat(), nc.toFloat(), cColor, cd))
                            queue.addLast(RayNode(nr, nc, cd, nextColor, ray.bounces + 1))
                            break
                        } else {
                            cr = nr
                            cc = nc
                        }
                    }
                    TileType.PORTAL -> {
                        segments.add(BeamSegment(segStartR, segStartC, nr.toFloat(), nc.toFloat(), cColor, cd))
                        val pair = portals[cell.portalId].orEmpty()
                        val dest = pair.firstOrNull { it.first != nr || it.second != nc }
                        if (dest != null) {
                            queue.addLast(RayNode(dest.first, dest.second, cd, cColor, ray.bounces + 1))
                        }
                        break
                    }
                    TileType.EMPTY -> {
                        cr = nr
                        cc = nc
                    }
                }
            }
        }

        var satisfiedCount = 0
        var totalTargets = 0
        val targetStates = mutableMapOf<String, TargetState>()

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cell = grid[r][c]
                if (cell.type == TileType.TARGET) {
                    totalTargets++
                    val hits = targetHits["$r,$c"]
                    val mixed = mixColorSet(hits)
                    val ok = if (cell.reqColor == BeamColor.ANY) mixed != null else mixed == cell.reqColor
                    if (ok) satisfiedCount++
                    targetStates["$r,$c"] = TargetState(ok, mixed)
                }
            }
        }

        return OpticSimulationResult(
            segments = segments,
            targetStates = targetStates,
            satisfiedCount = satisfiedCount,
            totalTargets = totalTargets,
            won = totalTargets > 0 && satisfiedCount == totalTargets
        )
    }
}
