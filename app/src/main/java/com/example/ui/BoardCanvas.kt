package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.OpticRaytracer
import com.example.engine.PhysicsEngine
import com.example.model.DeviceTier
import com.example.model.PrismSkinId
import com.example.model.TileCell
import com.example.model.TileType
import com.example.ui.theme.ChronoPalette
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalChronoPalette
import com.example.viewmodel.GameUiState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun BoardStageCanvas(
    uiState: GameUiState,
    physics: PhysicsEngine,
    tier: DeviceTier,
    onTileTap: (Int, Int) -> Unit,
    onOrbit: (Float, Float) -> Unit,
    onZoom: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalChronoPalette.current
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val tapThresholdPx = with(density) { 8.dp.toPx() }

    val tick = uiState.frameTick

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(uiState.grid.size, uiState.camAzimuth, uiState.camElevation, uiState.camDistance) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var lastPos = Offset.Zero
                    var hasLast = false
                    var totalDrag = 0f

                    while (true) {
                        val event = awaitPointerEvent()
                        val changes = event.changes
                        if (changes.size >= 2) {
                            val zoom = event.calculateZoom()
                            if (zoom != 1f) {
                                onZoom(1f / zoom)
                            }
                            totalDrag += tapThresholdPx * 2f
                            changes.forEach { it.consume() }
                            hasLast = false
                        } else {
                            val ch = changes.firstOrNull() ?: break
                            if (!hasLast) {
                                lastPos = ch.previousPosition
                                hasLast = true
                            }
                            if (!ch.pressed) {
                                if (totalDrag < tapThresholdPx) {
                                    handleStageTap3D(
                                        tapOffset = ch.position,
                                        canvasSize = Size(size.width.toFloat(), size.height.toFloat()),
                                        uiState = uiState,
                                        onTileTap = onTileTap
                                    )
                                }
                                break
                            }
                            val delta = ch.position - lastPos
                            totalDrag += hypot(delta.x, delta.y)
                            lastPos = ch.position
                            if (totalDrag >= tapThresholdPx) {
                                onOrbit(-delta.x * 0.008f, delta.y * 0.008f)
                            }
                            ch.consume()
                        }
                    }
                }
            }
    ) {
        @Suppress("UNUSED_VARIABLE")
        val frameRef = tick
        draw3DStage(uiState, physics, tier, palette, textMeasurer)
    }
}

private fun handleStageTap3D(
    tapOffset: Offset,
    canvasSize: Size,
    uiState: GameUiState,
    onTileTap: (Int, Int) -> Unit
) {
    val g = uiState.grid
    if (g.isEmpty() || g[0].isEmpty()) return
    val rows = g.size
    val cols = g[0].size

    val proj = Camera3D(
        width = canvasSize.width,
        height = canvasSize.height,
        azimuth = uiState.camAzimuth,
        elevation = uiState.camElevation,
        distance = uiState.camDistance,
        shake = Offset.Zero
    )
    val worldPt = proj.screenToBoardPlane(tapOffset, planeY = 0.20f) ?: return
    val c = (worldPt.first + (cols - 1) * 0.5f).roundToInt()
    val r = (worldPt.second + (rows - 1) * 0.5f).roundToInt()
    if (r in 0 until rows && c in 0 until cols) {
        onTileTap(r, c)
    }
}

/* ============================================================================
   3D PERSPECTIVE CAMERA & PROJECTION
   ============================================================================ */
private class Camera3D(
    val width: Float,
    val height: Float,
    azimuth: Float,
    elevation: Float,
    distance: Float,
    shake: Offset
) {
    private val camX: Float
    private val camY: Float
    private val camZ: Float

    private val fwdX: Float
    private val fwdY: Float
    private val fwdZ: Float

    private val rightX: Float
    private val rightY: Float
    private val rightZ: Float

    private val upX: Float
    private val upY: Float
    private val upZ: Float

    private val focal: Float

    init {
        val ce = cos(elevation)
        val se = sin(elevation)
        val sa = sin(azimuth)
        val ca = cos(azimuth)

        camX = distance * ce * sa + shake.x
        camY = distance * se + shake.y
        camZ = distance * ce * ca

        // Look at (0, 0.15, 0)
        val lx = -camX
        val ly = 0.15f - camY
        val lz = -camZ
        val lLen = hypot(lx, hypot(ly, lz)).coerceAtLeast(0.001f)
        fwdX = lx / lLen; fwdY = ly / lLen; fwdZ = lz / lLen

        // Right = normalize(fwd x (0, 1, 0))
        val rx = -fwdZ
        val rz = fwdX
        val rLen = hypot(rx, rz).coerceAtLeast(0.001f)
        rightX = rx / rLen; rightY = 0f; rightZ = rz / rLen

        // Up = right x fwd
        upX = rightY * fwdZ - rightZ * fwdY
        upY = rightZ * fwdX - rightX * fwdZ
        upZ = rightX * fwdY - rightY * fwdX

        focal = min(width, height) * 1.18f
    }

    fun distanceSq(wx: Float, wy: Float, wz: Float): Float {
        val dx = wx - camX
        val dy = wy - camY
        val dz = wz - camZ
        return dx * dx + dy * dy + dz * dz
    }

    fun project(wx: Float, wy: Float, wz: Float): Offset? {
        val dx = wx - camX
        val dy = wy - camY
        val dz = wz - camZ
        val depth = dx * fwdX + dy * fwdY + dz * fwdZ
        if (depth <= 0.2f) return null
        val px = dx * rightX + dy * rightY + dz * rightZ
        val py = dx * upX + dy * upY + dz * upZ
        return Offset(
            x = width * 0.5f + (px / depth) * focal,
            y = height * 0.52f - (py / depth) * focal
        )
    }

    fun screenToBoardPlane(screen: Offset, planeY: Float): Pair<Float, Float>? {
        if (focal <= 0.001f) return null
        val ndcX = (screen.x - width * 0.5f) / focal
        val ndcY = -(screen.y - height * 0.52f) / focal
        val rayX = fwdX + rightX * ndcX + upX * ndcY
        val rayY = fwdY + rightY * ndcX + upY * ndcY
        val rayZ = fwdZ + rightZ * ndcX + upZ * ndcY
        if (abs(rayY) < 0.001f) return null
        val t = (planeY - camY) / rayY
        if (t <= 0f) return null
        return (camX + rayX * t) to (camZ + rayZ * t)
    }
}

private fun DrawScope.draw3DStage(
    uiState: GameUiState,
    physics: PhysicsEngine,
    tier: DeviceTier,
    palette: ChronoPalette,
    textMeasurer: TextMeasurer
) {
    val g = uiState.grid
    if (g.isEmpty() || g[0].isEmpty()) return
    val rows = g.size
    val cols = g[0].size
    val shakeAmp = physics.shakeAmp
    val shake = if (shakeAmp > 0.002f) {
        Offset((Random.nextFloat() - 0.5f) * shakeAmp, (Random.nextFloat() - 0.5f) * shakeAmp)
    } else Offset.Zero

    val cam = Camera3D(size.width, size.height, uiState.camAzimuth, uiState.camElevation, uiState.camDistance, shake)
    val tNow = physics.waveTime
    val skinAccent = when (uiState.save.skin) {
        PrismSkinId.ARCANE -> Color(0xFF8B5CF6)
        PrismSkinId.GILDED -> Color(0xFFD4AF37)
        PrismSkinId.CRYSTAL -> Color(0xFF64748B)
    }

    // 1. Draw Beveled 3D Deck Slab
    val hx = cols * 0.5f + 0.22f
    val hz = rows * 0.5f + 0.22f
    draw3DBox(cam, -hx, -0.22f, -hz, hx, 0f, hz, palette.border, palette.surface2, palette.textMuted.copy(alpha = 0.35f))

    // 2. Draw Grid Floor Tiles + Wave Field Shimmer
    val nowMs = System.currentTimeMillis()
    val showHint = uiState.hintCell != null && nowMs < uiState.hintExpiresAtMs

    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val wx = c - (cols - 1) * 0.5f
            val wz = r - (rows - 1) * 0.5f
            val wave = physics.sampleWaveField(r, c)
            val baseCol = if ((r + c) % 2 == 0) palette.surface else palette.surface2
            val waveTint = Color(0xFF0891B2).copy(alpha = (0.04f + wave.coerceAtLeast(0f) * 0.06f))
            draw3DQuad(cam, wx - 0.47f, 0.005f, wz - 0.47f, wx + 0.47f, 0.005f, wz + 0.47f, baseCol, palette.border)
            draw3DQuad(cam, wx - 0.44f, 0.008f, wz - 0.44f, wx + 0.44f, 0.008f, wz + 0.44f, waveTint, null)

            if (showHint && uiState.hintCell == (r to c)) {
                draw3DQuadOutline(cam, wx - 0.46f, 0.02f, wz - 0.46f, wx + 0.46f, 0.02f, wz + 0.46f, Color(0xFFF59E0B), 4.5f)
            }
            if (uiState.selectedSlider == (r to c)) {
                draw3DQuadOutline(cam, wx - 0.46f, 0.02f, wz - 0.46f, wx + 0.46f, 0.02f, wz + 0.46f, palette.accent2, 4f)
            }
        }
    }

    // 3. Draw Optical Laser Beams in 3D space (y = 0.34)
    for (seg in uiState.optics.segments) {
        val x1 = seg.c1 - (cols - 1) * 0.5f
        val z1 = seg.r1 - (rows - 1) * 0.5f
        val x2 = seg.c2 - (cols - 1) * 0.5f
        val z2 = seg.r2 - (rows - 1) * 0.5f
        val p1 = cam.project(x1, 0.34f, z1) ?: continue
        val p2 = cam.project(x2, 0.34f, z2) ?: continue
        val beamCol = seg.color.hexColor
        val pulseW = 7f + 2f * sin(tNow * 8f)
        drawLine(beamCol.copy(alpha = 0.32f), p1, p2, strokeWidth = pulseW * 2.1f, cap = StrokeCap.Round)
        drawLine(beamCol, p1, p2, strokeWidth = pulseW, cap = StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.85f), p1, p2, strokeWidth = 2.2f, cap = StrokeCap.Round)
    }

    // 4. Exact Camera Depth-Sort & Draw 3D Tile Meshes
    data class RenderTile(val r: Int, val c: Int, val cell: TileCell, val depthScore: Float)
    val sorted = mutableListOf<RenderTile>()
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val cell = g[r][c]
            if (cell.type == TileType.EMPTY) continue
            val b = physics.bodyMap["$r,$c"]
            val wx = (b?.x ?: c.toFloat()) - (cols - 1) * 0.5f
            val wz = (b?.z ?: r.toFloat()) - (rows - 1) * 0.5f
            val wy = b?.y ?: 0f
            sorted.add(RenderTile(r, c, cell, cam.distanceSq(wx, wy + 0.25f, wz)))
        }
    }
    sorted.sortByDescending { it.depthScore }

    for (item in sorted) {
        val r = item.r; val c = item.c; val cell = item.cell
        val b = physics.bodyMap["$r,$c"]
        val wx = (b?.x ?: c.toFloat()) - (cols - 1) * 0.5f
        val wz = (b?.z ?: r.toFloat()) - (rows - 1) * 0.5f
        val wy = b?.y ?: 0f
        val scaleY = b?.springScale ?: 1f

        when (cell.type) {
            TileType.WALL -> {
                draw3DBox(cam, wx - 0.40f, 0f, wz - 0.40f, wx + 0.40f, 0.56f, wz + 0.40f, Color(0xFF475569), Color(0xFF64748B), Color(0xFF334155))
            }
            TileType.EMITTER -> {
                draw3DBox(cam, wx - 0.30f, 0f, wz - 0.30f, wx + 0.30f, 0.28f, wz + 0.30f, skinAccent, skinAccent.copy(alpha = 0.7f), palette.border)
                val corePt = cam.project(wx, 0.42f, wz)
                val tipPt = cam.project(wx + OpticRaytracer.DIR_DC[cell.dir] * 0.42f, 0.38f, wz + OpticRaytracer.DIR_DR[cell.dir] * 0.42f)
                if (corePt != null) {
                    drawCircle(cell.color.hexColor.copy(alpha = 0.35f), 22f, corePt)
                    drawCircle(cell.color.hexColor, 13f, corePt)
                    drawCircle(Color.White, 5f, corePt)
                    if (tipPt != null) drawLine(cell.color.hexColor, corePt, tipPt, strokeWidth = 4f, cap = StrokeCap.Round)
                }
            }
            TileType.TARGET -> {
                val st = uiState.optics.targetStates["$r,$c"]
                val lit = st?.satisfied == true
                val col = cell.reqColor.hexColor
                val center = cam.project(wx, 0.32f, wz)
                if (center != null) {
                    val pulseR = if (lit) 22f + 4f * sin(tNow * 8f) else 18f
                    drawCircle(col.copy(alpha = if (lit) 0.42f else 0.16f), pulseR * 1.45f, center)
                    drawCircle(col, pulseR, center, style = Stroke(width = if (lit) 5f else 3.2f))
                    if (lit) drawCircle(col, 9f, center)
                }
            }
            TileType.PORTAL -> {
                val center = cam.project(wx, 0.40f, wz)
                if (center != null) {
                    val spin = tNow * 2.1f
                    drawCircle(Color(0xFF8B5CF6).copy(alpha = 0.28f), 24f, center)
                    drawCircle(Color(0xFF8B5CF6), 17f, center, style = Stroke(width = 4f))
                    val pOrb = Offset(center.x + cos(spin) * 16f, center.y + sin(spin) * 16f)
                    drawCircle(Color.White, 4.5f, pOrb)
                    drawTag(textMeasurer, "P-${cell.portalId}", center + Offset(-12f, -28f), palette.text)
                }
            }
            TileType.ECHO_ANCHOR -> {
                val col = if (uiState.anchorLocked) Color(0xFFC026D3) else palette.accent
                draw3DBox(cam, wx - 0.24f, 0f, wz - 0.24f, wx + 0.24f, 0.62f * scaleY, wz + 0.24f, col, col.copy(alpha = 0.8f), Color.White)
                cam.project(wx, 0.72f, wz)?.let {
                    drawTag(textMeasurer, if (uiState.anchorLocked) "LOCK" else "ANC", it + Offset(-16f, -18f), col)
                }
            }
            TileType.FILTER -> {
                val col = cell.filterColor.hexColor
                val dx = if (cell.dir % 2 == 0) 0.38f else 0.07f
                val dz = if (cell.dir % 2 == 0) 0.07f else 0.38f
                draw3DBox(cam, wx - dx, 0.06f, wz - dz, wx + dx, 0.50f, wz + dz, col.copy(alpha = 0.75f), col.copy(alpha = 0.9f), Color.White)
            }
            else -> {
                if (cell.type == TileType.SLIDER) {
                    draw3DBox(cam, wx - 0.38f, 0.01f, wz - 0.38f, wx + 0.38f, 0.14f, wz + 0.38f, Color(0xFF78350F), Color(0xFFC47C38), Color(0xFF451A03))
                }
                if (cell.type == TileType.SPRING_BUMPER) {
                    cam.project(wx, 0.14f, wz)?.let {
                        drawCircle(Color(0xFF14B8A6), 16f * scaleY, it, style = Stroke(width = 3.5f))
                    }
                }
                if (cell.type == TileType.DROP_WEIGHT) {
                    val padCol = if (cell.dropped) Color(0xFF3C8256) else Color(0xFF94A3B8)
                    draw3DQuadOutline(cam, wx - 0.34f, 0.02f, wz - 0.34f, wx + 0.34f, 0.02f, wz + 0.34f, padCol, 3.0f)
                }
                if (cell.type == TileType.PENDULUM) {
                    val topA = cam.project(wx - 0.32f, 0.72f, wz)
                    val topB = cam.project(wx + 0.32f, 0.72f, wz)
                    val bob = cam.project(wx, 0.42f, wz)
                    if (topA != null && topB != null && bob != null) {
                        drawLine(Color(0xFF475569), topA, bob, strokeWidth = 2.5f)
                        drawLine(Color(0xFF475569), topB, bob, strokeWidth = 2.5f)
                    }
                }
                val ang = if (cell.type == TileType.PENDULUM) (b?.pendulumAngle ?: 0.78f) else (b?.theta ?: 0.78f)
                val slabColor = when (cell.type) {
                    TileType.SLIDER -> Color(0xFFC47C38)
                    TileType.SPRING_BUMPER -> Color(0xFF0EA5A4)
                    TileType.PENDULUM -> Color(0xFFC026D3)
                    TileType.DROP_WEIGHT -> Color(0xFF3D7A6E)
                    TileType.SPLITTER -> Color(0xFF38BDF8).copy(alpha = 0.72f)
                    else -> Color(0xFFE2E8F0)
                }
                draw3DRotatedSlab(
                    cam = cam,
                    cx = wx,
                    cy = wy + 0.12f,
                    cz = wz,
                    angleY = ang,
                    halfLen = 0.38f,
                    height = 0.40f * scaleY,
                    color = slabColor,
                    outline = if (cell.type == TileType.SPLITTER) Color(0xFF0284C7) else palette.text
                )

                val q = cell.echoQueue
                if (q != null && q.nextDir != null) {
                    val ghostAng = if (q.nextDir % 2 == 0) (PI * 0.25).toFloat() else (-PI * 0.25).toFloat()
                    draw3DRotatedSlab(
                        cam = cam,
                        cx = wx,
                        cy = wy + 0.16f,
                        cz = wz,
                        angleY = ghostAng,
                        halfLen = 0.39f,
                        height = 0.40f,
                        color = Color(0xFFC026D3).copy(alpha = 0.28f),
                        outline = Color(0xFFC026D3)
                    )
                }
            }
        }

        if (uiState.save.showVectors && b != null && (abs(b.vx) > 0.05f || abs(b.vz) > 0.05f)) {
            val vStart = cam.project(wx, wy + 0.30f, wz)
            val vEnd = cam.project(wx + b.vx * 0.28f, wy + 0.30f, wz + b.vz * 0.28f)
            if (vStart != null && vEnd != null) {
                drawLine(Color(0xFFEF4444), vStart, vEnd, strokeWidth = 3.5f, cap = StrokeCap.Round)
            }
        }

        if (cell.echoDelay > 0) {
            cam.project(wx, wy + 0.62f, wz)?.let { pt ->
                val lbl = cell.echoQueue?.let { "Q:${it.turnsLeft}T" } ?: "E+${cell.echoDelay}"
                drawTag(textMeasurer, lbl, pt + Offset(-14f, -14f), Color(0xFFC026D3))
            }
        }
    }

    // 5. Draw Live 3D Particle Pool
    val limit = tier.maxParticles.coerceAtMost(PhysicsEngine.MAX_POOL)
    for (i in 0 until limit) {
        val p = physics.particles[i]
        if (!p.active) continue
        val pt = cam.project(p.x, p.y, p.z) ?: continue
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        drawCircle(p.color.copy(alpha = alpha), radius = 3.5f * alpha + 1.2f, center = pt)
    }
}

/* ============================================================================
   3D GEOMETRY HELPERS (WITH DEPTH-SORTED FACES)
   ============================================================================ */
private fun DrawScope.draw3DQuad(
    cam: Camera3D,
    x1: Float, y1: Float, z1: Float,
    x2: Float, y2: Float, z2: Float,
    fill: Color,
    stroke: Color?
) {
    val p0 = cam.project(x1, y1, z1) ?: return
    val p1 = cam.project(x2, y1, z1) ?: return
    val p2 = cam.project(x2, y2, z2) ?: return
    val p3 = cam.project(x1, y2, z2) ?: return
    val path = Path().apply {
        moveTo(p0.x, p0.y); lineTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); close()
    }
    drawPath(path, fill)
    if (stroke != null) drawPath(path, stroke, style = Stroke(width = 1.2f))
}

private fun DrawScope.draw3DQuadOutline(
    cam: Camera3D,
    x1: Float, y: Float, z1: Float,
    x2: Float, y2: Float, z2: Float,
    stroke: Color,
    width: Float
) {
    val p0 = cam.project(x1, y, z1) ?: return
    val p1 = cam.project(x2, y, z1) ?: return
    val p2 = cam.project(x2, y2, z2) ?: return
    val p3 = cam.project(x1, y2, z2) ?: return
    val path = Path().apply {
        moveTo(p0.x, p0.y); lineTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); close()
    }
    drawPath(path, stroke, style = Stroke(width = width))
}

private fun DrawScope.draw3DBox(
    cam: Camera3D,
    x1: Float, y1: Float, z1: Float,
    x2: Float, y2: Float, z2: Float,
    sideColor: Color,
    topColor: Color,
    outline: Color
) {
    val b0 = cam.project(x1, y1, z1) ?: return
    val b1 = cam.project(x2, y1, z1) ?: return
    val b2 = cam.project(x2, y1, z2) ?: return
    val b3 = cam.project(x1, y1, z2) ?: return

    val t0 = cam.project(x1, y2, z1) ?: return
    val t1 = cam.project(x2, y2, z1) ?: return
    val t2 = cam.project(x2, y2, z2) ?: return
    val t3 = cam.project(x1, y2, z2) ?: return

    val ym = (y1 + y2) * 0.5f
    val xm = (x1 + x2) * 0.5f
    val zm = (z1 + z2) * 0.5f

    data class BoxFace(val a: Offset, val b: Offset, val c: Offset, val d: Offset, val depth: Float)
    val faces = listOf(
        BoxFace(b0, b1, t1, t0, cam.distanceSq(xm, ym, z1)),
        BoxFace(b1, b2, t2, t1, cam.distanceSq(x2, ym, zm)),
        BoxFace(b2, b3, t3, t2, cam.distanceSq(xm, ym, z2)),
        BoxFace(b3, b0, t0, t3, cam.distanceSq(x1, ym, zm))
    ).sortedByDescending { it.depth }

    for (f in faces) {
        val path = Path().apply {
            moveTo(f.a.x, f.a.y)
            lineTo(f.b.x, f.b.y)
            lineTo(f.c.x, f.c.y)
            lineTo(f.d.x, f.d.y)
            close()
        }
        drawPath(path, sideColor)
        drawPath(path, outline, style = Stroke(width = 1.2f))
    }

    val topPath = Path().apply {
        moveTo(t0.x, t0.y); lineTo(t1.x, t1.y); lineTo(t2.x, t2.y); lineTo(t3.x, t3.y); close()
    }
    drawPath(topPath, topColor)
    drawPath(topPath, outline, style = Stroke(width = 1.4f))
}

private fun DrawScope.draw3DRotatedSlab(
    cam: Camera3D,
    cx: Float,
    cy: Float,
    cz: Float,
    angleY: Float,
    halfLen: Float,
    height: Float,
    color: Color,
    outline: Color
) {
    val dx = cos(-angleY) * halfLen
    val dz = sin(-angleY) * halfLen
    val nx = -sin(-angleY) * 0.055f
    val nz = cos(-angleY) * 0.055f

    val p0 = cam.project(cx - dx - nx, cy, cz - dz - nz) ?: return
    val p1 = cam.project(cx + dx - nx, cy, cz + dz - nz) ?: return
    val p2 = cam.project(cx + dx + nx, cy, cz + dz + nz) ?: return
    val p3 = cam.project(cx - dx + nx, cy, cz - dz + nz) ?: return

    val q0 = cam.project(cx - dx - nx, cy + height, cz - dz - nz) ?: return
    val q1 = cam.project(cx + dx - nx, cy + height, cz + dz - nz) ?: return
    val q2 = cam.project(cx + dx + nx, cy + height, cz + dz + nz) ?: return
    val q3 = cam.project(cx - dx + nx, cy + height, cz - dz + nz) ?: return

    val sideA = Path().apply { moveTo(p0.x, p0.y); lineTo(p1.x, p1.y); lineTo(q1.x, q1.y); lineTo(q0.x, q0.y); close() }
    val sideB = Path().apply { moveTo(p2.x, p2.y); lineTo(p3.x, p3.y); lineTo(q3.x, q3.y); lineTo(q2.x, q2.y); close() }
    val top = Path().apply { moveTo(q0.x, q0.y); lineTo(q1.x, q1.y); lineTo(q2.x, q2.y); lineTo(q3.x, q3.y); close() }

    val dA = cam.distanceSq(cx - nx, cy + height * 0.5f, cz - nz)
    val dB = cam.distanceSq(cx + nx, cy + height * 0.5f, cz + nz)
    if (dA >= dB) {
        drawPath(sideA, color); drawPath(sideA, outline, style = Stroke(width = 1.4f))
        drawPath(sideB, color); drawPath(sideB, outline, style = Stroke(width = 1.4f))
    } else {
        drawPath(sideB, color); drawPath(sideB, outline, style = Stroke(width = 1.4f))
        drawPath(sideA, color); drawPath(sideA, outline, style = Stroke(width = 1.4f))
    }
    drawPath(top, color)
    drawPath(top, outline, style = Stroke(width = 1.6f))
}

private fun DrawScope.drawTag(
    textMeasurer: TextMeasurer,
    text: String,
    topLeft: Offset,
    color: Color
) {
    drawText(
        textMeasurer = textMeasurer,
        text = text,
        topLeft = topLeft,
        style = TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = color
        )
    )
}
