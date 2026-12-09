package com.example.engine

import androidx.compose.ui.graphics.Color
import com.example.model.BeamColor
import com.example.model.BeamSegment
import com.example.model.DeviceTier
import com.example.model.TileCell
import com.example.model.TileType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class PhysicsBodyState(
    var r: Int,
    var c: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var restX: Float,
    var restY: Float,
    var restZ: Float,
    var mass: Float,
    var invMass: Float,
    var theta: Float,
    var omega: Float = 0f,
    var targetTheta: Float,
    var springScale: Float = 1f,
    var springScaleV: Float = 0f,
    var pendulumAngle: Float,
    var pendulumOmega: Float = 0f,
    var dropped: Boolean,
    var type: TileType
)

class PhysicsParticle(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 1f,
    var color: Color = Color(0xFF0891B2)
)

class PhysicsEngine {
    companion object {
        const val FIXED_DT = 1f / 60f
        const val MAX_DT = 0.05f
        const val MAX_SUBSTEPS = 4
        const val MAX_POOL = 900
    }

    var rows: Int = 4
        private set
    var cols: Int = 4
        private set
    val bodyMap = mutableMapOf<String, PhysicsBodyState>()
    val particles = Array(MAX_POOL) { PhysicsParticle() }
    private var poolCursor = 0

    var waveTime: Float = 0f
        private set
    var shakeAmp: Float = 0f
        private set
    var fieldTelemetryRate: String = "1.00B"
        private set

    var onDeckBounceAudio: ((Float) -> Unit)? = null

    fun rebuildBoard(grid: List<List<TileCell>>) {
        if (grid.isEmpty() || grid[0].isEmpty()) return
        rows = grid.size
        cols = grid[0].size
        bodyMap.clear()
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                bodyMap["$r,$c"] = createBody(r, c, grid[r][c])
            }
        }
    }

    private fun createBody(r: Int, c: Int, cell: TileCell): PhysicsBodyState {
        val angleTarget = if (cell.dir % 2 == 0) (PI * 0.25).toFloat() else (-PI * 0.25).toFloat()
        val yRest = if (cell.type == TileType.DROP_WEIGHT) (if (cell.dropped) 0f else 1.15f) else 0f
        val mass = if (cell.type == TileType.SLIDER) 2.0f else 1.0f
        val invMass = when (cell.type) {
            TileType.WALL -> 0f
            TileType.SLIDER -> 0.5f
            else -> 1.0f
        }
        return PhysicsBodyState(
            r = r, c = c,
            x = c.toFloat(), y = yRest, z = r.toFloat(),
            restX = c.toFloat(), restY = yRest, restZ = r.toFloat(),
            mass = mass, invMass = invMass,
            theta = angleTarget, targetTheta = angleTarget,
            pendulumAngle = angleTarget, dropped = cell.dropped,
            type = cell.type
        )
    }

    fun syncFromGrid(grid: List<List<TileCell>>, instant: Boolean) {
        if (grid.size != rows || grid[0].size != cols) {
            rebuildBoard(grid)
            return
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cell = grid[r][c]
                var b = bodyMap["$r,$c"]
                if (b == null || b.type != cell.type) {
                    b = createBody(r, c, cell)
                    bodyMap["$r,$c"] = b
                }
                val ang = if (cell.dir % 2 == 0) (PI * 0.25).toFloat() else (-PI * 0.25).toFloat()
                b.targetTheta = ang
                b.restX = c.toFloat()
                b.restZ = r.toFloat()
                b.dropped = cell.dropped
                b.restY = if (cell.type == TileType.DROP_WEIGHT) (if (cell.dropped) 0f else 1.15f) else 0f
                if (instant) {
                    b.x = c.toFloat()
                    b.z = r.toFloat()
                    b.y = b.restY
                    b.theta = ang
                    b.pendulumAngle = ang
                    b.vx = 0f; b.vy = 0f; b.vz = 0f; b.omega = 0f; b.pendulumOmega = 0f
                }
            }
        }
    }

    fun pushSlider(r1: Int, c1: Int, r2: Int, c2: Int, dir: Int) {
        val b1 = bodyMap["$r1,$c1"]
        val b2 = bodyMap["$r2,$c2"]
        if (b1 != null && b2 != null) {
            b2.type = b1.type
            b2.targetTheta = b1.targetTheta
            b2.theta = b1.theta
            b2.x = c1.toFloat()
            b2.z = r1.toFloat()
            b2.restX = c2.toFloat()
            b2.restZ = r2.toFloat()
            b2.vx = OpticRaytracer.DIR_DC[dir] * 5.2f
            b2.vz = OpticRaytracer.DIR_DR[dir] * 5.2f
            b1.type = TileType.EMPTY
        }
        emitBurst(r2, c2, Color(0xFFC47C38), 12, 2.0f)
    }

    fun transferImpulse(r1: Int, c1: Int, r2: Int, c2: Int, r3: Int, c3: Int, dir: Int, restitution: Float) {
        val e = restitution.coerceIn(0f, 0.9f)
        val invA = 0.5f
        val invB = 0.5f
        val vRel = -6.0f
        val j = -(1f + e) * vRel / (invA + invB)
        val vB = j * invB

        val b1 = bodyMap["$r1,$c1"]
        val b2 = bodyMap["$r2,$c2"]
        val b3 = bodyMap["$r3,$c3"]
        if (b1 != null && b2 != null && b3 != null) {
            b3.type = b2.type; b3.targetTheta = b2.targetTheta; b3.theta = b2.theta
            b3.x = c2.toFloat(); b3.z = r2.toFloat(); b3.restX = c3.toFloat(); b3.restZ = r3.toFloat()
            b3.vx = OpticRaytracer.DIR_DC[dir] * vB * 1.1f
            b3.vz = OpticRaytracer.DIR_DR[dir] * vB * 1.1f

            b2.type = b1.type; b2.targetTheta = b1.targetTheta; b2.theta = b1.theta
            b2.x = c1.toFloat(); b2.z = r1.toFloat(); b2.restX = c2.toFloat(); b2.restZ = r2.toFloat()
            b2.vx = OpticRaytracer.DIR_DC[dir] * 3.8f
            b2.vz = OpticRaytracer.DIR_DR[dir] * 3.8f

            b1.type = TileType.EMPTY
        }
        shakeAmp = (shakeAmp + 0.09f).coerceAtMost(0.18f)
        emitBurst(r2, c2, Color(0xFFF59E0B), 22, 3.4f)
    }

    fun impulseBounceWall(r: Int, c: Int, dir: Int, restitution: Float) {
        val b = bodyMap["$r,$c"]
        if (b != null) {
            val e = restitution.coerceIn(0.1f, 0.9f)
            b.vx = -OpticRaytracer.DIR_DC[dir] * (2.6f + e * 3.2f)
            b.vz = -OpticRaytracer.DIR_DR[dir] * (2.6f + e * 3.2f)
            b.springScaleV = -4.5f
        }
        shakeAmp = (shakeAmp + 0.06f).coerceAtMost(0.14f)
        emitBurst(r, c, Color(0xFFEF4444), 14, 2.4f)
    }

    fun pulseSpring(r: Int, c: Int, strength: Float = 1f) {
        val b = bodyMap["$r,$c"]
        if (b != null) {
            b.springScaleV = -6.0f * strength
            b.omega += 4.5f * strength
        }
        emitBurst(r, c, Color(0xFF0891B2), 14, 2.4f)
    }

    fun triggerDrop(r: Int, c: Int, dropped: Boolean) {
        val b = bodyMap["$r,$c"]
        if (b != null) {
            b.dropped = dropped
            b.restY = if (dropped) 0f else 1.15f
            b.vy = if (dropped) -1.2f else 4.2f
        }
        emitBurst(r, c, Color(0xFF3D7A6E), 14, 2.2f)
    }

    fun triggerEchoBurst(r: Int, c: Int) {
        emitBurst(r, c, Color(0xFFC026D3), 20, 2.9f)
    }

    fun emitBurst(r: Int, c: Int, color: Color, count: Int, speed: Float, limit: Int = 450) {
        val wx = c - (cols - 1) * 0.5f
        val wz = r - (rows - 1) * 0.5f
        for (i in 0 until count) {
            val ang = (2.0 * PI * i) / count + Random.nextFloat() * 0.4
            val sp = speed * (0.5f + Random.nextFloat() * 0.8f)
            spawnParticle(
                wx, 0.25f, wz,
                (cos(ang) * sp).toFloat(),
                1.2f + Random.nextFloat() * 2.1f,
                (sin(ang) * sp).toFloat(),
                color,
                0.45f + Random.nextFloat() * 0.4f,
                limit
            )
        }
    }

    private fun spawnParticle(
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        color: Color, life: Float, limit: Int
    ) {
        val safeLimit = limit.coerceIn(30, MAX_POOL)
        for (attempt in 0 until 8) {
            val idx = (poolCursor + attempt) % safeLimit
            val p = particles[idx]
            if (!p.active || attempt == 7) {
                p.active = true
                p.x = x; p.y = y; p.z = z
                p.vx = vx; p.vy = vy; p.vz = vz
                p.life = life; p.maxLife = life
                p.color = color
                poolCursor = (idx + 1) % safeLimit
                return
            }
        }
    }

    fun sampleWaveField(r: Int, c: Int): Float {
        val dist = hypot((r - (rows - 1) * 0.5f), (c - (cols - 1) * 0.5f))
        return sin(2.4f * dist - 4.2f * waveTime)
    }

    fun update(
        rawDt: Float,
        gravity: Float,
        restitution: Float,
        timeScale: Float,
        tier: DeviceTier,
        segments: List<BeamSegment>
    ) {
        val scaledDt = rawDt.coerceIn(0f, MAX_DT) * timeScale.coerceIn(0.25f, 1.5f)
        var acc = scaledDt
        var sub = 0
        while (acc >= FIXED_DT && sub < MAX_SUBSTEPS) {
            stepSub(FIXED_DT, gravity, restitution, tier.maxParticles, segments)
            acc -= FIXED_DT
            sub++
        }
        if (acc > 0.0001f && sub < MAX_SUBSTEPS) {
            stepSub(acc, gravity, restitution, tier.maxParticles, segments)
        }
        val activeRays = segments.size
        val rate = 1.0f + 0.04f * sin(waveTime * 2.1f) + activeRays * 0.02f
        fieldTelemetryRate = String.format("%.2fB", rate)
    }

    private fun stepSub(
        dt: Float,
        gravityIn: Float,
        restitutionIn: Float,
        particleLimit: Int,
        segments: List<BeamSegment>
    ) {
        val g = gravityIn.coerceIn(1.0f, 25.0f)
        val e = restitutionIn.coerceIn(0.0f, 0.92f)
        waveTime += dt
        shakeAmp *= exp(-8f * dt)

        for (b in bodyMap.values) {
            // 1. Hooke's Law Translational Spring-Damper
            val kPos = 95f
            val cPos = 2f * 0.78f * sqrt(kPos * b.mass)
            val ax = -kPos * (b.x - b.restX) - cPos * b.vx
            val az = -kPos * (b.z - b.restZ) - cPos * b.vz
            b.vx += ax * dt
            b.vz += az * dt
            b.x += b.vx * dt
            b.z += b.vz * dt

            // 2. Rotational Spring-Damper
            val kRot = 130f
            val cRot = 2f * 0.75f * sqrt(kRot)
            val alpha = -kRot * (b.theta - b.targetTheta) - cRot * b.omega
            b.omega += alpha * dt
            b.theta += b.omega * dt

            // 3. Harmonic Spring Bumper compression
            val ks = 180f
            val cs = 14f
            val aScale = -ks * (b.springScale - 1f) - cs * b.springScaleV
            b.springScaleV += aScale * dt
            b.springScale = (b.springScale + b.springScaleV * dt).coerceIn(0.65f, 1.35f)

            // 4. Damped Pendulum Physics
            if (b.type == TileType.PENDULUM) {
                val length = 0.75f
                val diff = b.pendulumAngle - b.targetTheta
                val pAlpha = -(g / length) * sin(diff) * 2.2f - 3.6f * b.pendulumOmega
                b.pendulumOmega += pAlpha * dt
                b.pendulumAngle += b.pendulumOmega * dt
            }

            // 5. Gravity Elevation Drop & Deck Bounce
            if (b.type == TileType.DROP_WEIGHT) {
                if (b.dropped) {
                    b.vy -= g * dt
                    b.y += b.vy * dt
                    if (b.y <= 0f) {
                        b.y = 0f
                        if (kotlin.math.abs(b.vy) > 0.65f) {
                            b.vy = -b.vy * e
                            onDeckBounceAudio?.invoke(kotlin.math.abs(b.vy) * 0.5f)
                            emitBurst(b.r, b.c, Color(0xFF3D7A6E), 8, 1.6f, particleLimit)
                        } else {
                            b.vy = 0f
                        }
                    }
                } else {
                    val ay = 110f * (b.restY - b.y) - 16f * b.vy
                    b.vy += ay * dt
                    b.y += b.vy * dt
                }
            }
        }

        // 6. Photon & Spark Particle Pool Update
        for (i in 0 until particleLimit.coerceAtMost(MAX_POOL)) {
            val p = particles[i]
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            p.vy -= g * 0.35f * dt
            val damp = (1f - 1.8f * dt).coerceAtLeast(0f)
            p.vx *= damp
            p.vz *= damp
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            if (p.y < 0.03f) {
                p.y = 0.03f
                p.vy = -p.vy * e * 0.7f
            }
        }

        // Ambient photon drift along active rays
        if (segments.isNotEmpty() && Random.nextFloat() < 0.45f) {
            val seg = segments[Random.nextInt(segments.size)]
            val t = Random.nextFloat()
            val pr = seg.r1 + (seg.r2 - seg.r1) * t
            val pc = seg.c1 + (seg.c2 - seg.c1) * t
            val wx = pc - (cols - 1) * 0.5f
            val wz = pr - (rows - 1) * 0.5f
            spawnParticle(
                wx, 0.36f, wz,
                (Random.nextFloat() - 0.5f) * 0.4f,
                0.45f + Random.nextFloat() * 0.4f,
                (Random.nextFloat() - 0.5f) * 0.4f,
                seg.color.hexColor,
                0.55f,
                particleLimit
            )
        }
    }
}
