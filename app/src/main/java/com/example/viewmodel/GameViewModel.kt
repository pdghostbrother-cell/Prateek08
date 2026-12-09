package com.example.viewmodel

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.SaveRepository
import com.example.engine.LevelRepository
import com.example.engine.OpticRaytracer
import com.example.engine.PhysicsEngine
import com.example.model.CareerStats
import com.example.model.CountryOption
import com.example.model.DeviceTier
import com.example.model.EchoQueue
import com.example.model.GameSnapshot
import com.example.model.GravityPreset
import com.example.model.LeaderboardEntry
import com.example.model.LevelMeta
import com.example.model.OpticSimulationResult
import com.example.model.PlayerSaveState
import com.example.model.PrismSkinId
import com.example.model.SoundPackId
import com.example.model.TileCell
import com.example.model.TileType
import com.example.model.ViewMode
import com.example.model.VisualThemeId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface ActiveModal {
    data object None : ActiveModal
    data class LevelBrowser(val initialTab: Int = 0) : ActiveModal
    data object EndlessGenerator : ActiveModal
    data object Shop : ActiveModal
    data object PhysicsLab : ActiveModal
    data object Achievements : ActiveModal
    data object Leaderboard : ActiveModal
    data object Help : ActiveModal
    data object BundleBuilder : ActiveModal
    data class Victory(
        val level: LevelMeta,
        val moves: Int,
        val stars: Int,
        val shardsEarned: Int,
        val coinsEarned: Int
    ) : ActiveModal
}

data class GameUiState(
    val inHub: Boolean = true,
    val levelMeta: LevelMeta = LevelRepository.CAMPAIGN_LEVELS.first(),
    val grid: List<List<TileCell>> = LevelRepository.cloneGrid(LevelRepository.CAMPAIGN_LEVELS.first().grid),
    val moves: Int = 0,
    val anchorLocked: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val pendingEchoes: Int = 0,
    val optics: OpticSimulationResult = OpticRaytracer.simulate(LevelRepository.CAMPAIGN_LEVELS.first().grid),
    val won: Boolean = false,
    val selectedSlider: Pair<Int, Int>? = null,
    val hintCell: Pair<Int, Int>? = null,
    val hintExpiresAtMs: Long = 0L,
    val viewMode: ViewMode = ViewMode.VIEW_3D,
    val save: PlayerSaveState = PlayerSaveState(),
    val activeModal: ActiveModal = ActiveModal.None,
    val toastMessage: String? = null,
    val detectedTier: DeviceTier = DeviceTier.MEDIUM,
    val bundleBuilding: Boolean = false,
    val bundleProgress: Float = 0f,
    val bundleStatus: String = "Ready • Target: 53,477,376 bytes (51.00 MB)",
    val camAzimuth: Float = 0.52f,
    val camElevation: Float = 0.88f,
    val camDistance: Float = 7.4f,
    val frameTick: Long = 0L
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val saveRepo = SaveRepository(application)
    val soundEngine = SoundEngine(application)
    val physics = PhysicsEngine()

    private val undoStack = mutableListOf<GameSnapshot>()
    private val redoStack = mutableListOf<GameSnapshot>()

    private val _uiState = MutableStateFlow(
        GameUiState(detectedTier = detectHardwareTier(application))
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        physics.rebuildBoard(_uiState.value.grid)
        physics.onDeckBounceAudio = { imp ->
            soundEngine.playCollision(imp, _uiState.value.save.muted)
        }
        viewModelScope.launch {
            val loaded = saveRepo.loadSave()
            _uiState.update { it.copy(save = loaded) }
        }
    }

    private fun detectHardwareTier(context: Context): DeviceTier {
        return try {
            val cores = Runtime.getRuntime().availableProcessors()
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(mi)
            val totalGb = mi.totalMem / (1024.0 * 1024.0 * 1024.0)
            when {
                cores <= 2 || totalGb <= 2.2 -> DeviceTier.LOW
                cores <= 4 || totalGb <= 4.2 -> DeviceTier.MEDIUM
                else -> DeviceTier.HIGH
            }
        } catch (_: Exception) {
            DeviceTier.MEDIUM
        }
    }

    fun getActiveTier(): DeviceTier {
        val ov = _uiState.value.save.tierOverride
        return when (ov) {
            "LOW" -> DeviceTier.LOW
            "MEDIUM" -> DeviceTier.MEDIUM
            "HIGH" -> DeviceTier.HIGH
            else -> _uiState.value.detectedTier
        }
    }

    fun stepPhysics(dtSec: Float) {
        val st = _uiState.value
        physics.update(
            rawDt = dtSec,
            gravity = st.save.gravity,
            restitution = st.save.restitution,
            timeScale = st.save.timeScale,
            tier = getActiveTier(),
            segments = st.optics.segments
        )
        _uiState.update { it.copy(frameTick = it.frameTick + 1L) }
    }

    fun orbitCamera(dAzimuth: Float, dElevation: Float) {
        _uiState.update {
            it.copy(
                camAzimuth = it.camAzimuth + dAzimuth,
                camElevation = (it.camElevation + dElevation).coerceIn(0.35f, 1.48f)
            )
        }
    }

    fun zoomCamera(factor: Float) {
        _uiState.update {
            it.copy(camDistance = (it.camDistance * factor).coerceIn(4.2f, 12.5f))
        }
    }

    fun resetCamera() {
        _uiState.update { it.copy(camAzimuth = 0.52f, camElevation = 0.88f, camDistance = 7.4f) }
    }

    fun topCamera() {
        _uiState.update { it.copy(camAzimuth = 0.0f, camElevation = 1.48f, camDistance = 7.2f) }
    }

    fun openHub() {
        _uiState.update { it.copy(inHub = true, selectedSlider = null, activeModal = ActiveModal.None) }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun openModal(modal: ActiveModal) {
        _uiState.update { it.copy(activeModal = modal) }
    }

    fun closeModal() {
        _uiState.update { it.copy(activeModal = ActiveModal.None) }
    }

    fun loadLevel(meta: LevelMeta) {
        val freshGrid = LevelRepository.cloneGrid(meta.grid)
        undoStack.clear()
        redoStack.clear()
        physics.rebuildBoard(freshGrid)
        val optics = OpticRaytracer.simulate(freshGrid)
        _uiState.update {
            it.copy(
                inHub = false,
                levelMeta = meta,
                grid = freshGrid,
                moves = 0,
                anchorLocked = false,
                canUndo = false,
                canRedo = false,
                pendingEchoes = countPendingEchoes(freshGrid),
                optics = optics,
                won = false,
                selectedSlider = null,
                hintCell = null,
                activeModal = ActiveModal.None
            )
        }
        soundEngine.speak("Level ${meta.name} loaded.", _uiState.value.save.voiceCues)
    }

    fun startCampaignFromHub() {
        val stars = _uiState.value.save.campaignStars
        val nextUnplayed = LevelRepository.CAMPAIGN_LEVELS.firstOrNull { (stars[it.id] ?: 0) == 0 }
            ?: LevelRepository.CAMPAIGN_LEVELS.first()
        loadLevel(nextUnplayed)
    }

    fun startDailyChallenge() {
        val key = todayKey()
        val seed = LevelRepository.hashString("CHRONO_DAILY_$key")
        val lvl = LevelRepository.generateProceduralLevel(
            seed = seed,
            size = 5,
            difficulty = "Adept",
            label = "Daily $key",
            isDaily = true
        )
        loadLevel(lvl)
    }

    fun startSeededLevel(num: Int) {
        val diff = when {
            num <= 40 -> "Apprentice"
            num <= 80 -> "Adept"
            else -> "Architect"
        }
        val size = if (num % 3 == 0) 5 else 4
        val lvl = LevelRepository.generateProceduralLevel(
            seed = (1000 + num).toUInt(),
            size = size,
            difficulty = diff,
            label = "Seed #$num",
            isSeeded = true,
            numOverride = num
        )
        loadLevel(lvl)
    }

    fun startEndlessLevel(size: Int, difficulty: String) {
        val seed = (System.currentTimeMillis() and 0x7FFFFFFFL).toUInt()
        val lvl = LevelRepository.generateProceduralLevel(
            seed = seed,
            size = size,
            difficulty = difficulty,
            label = "Endless $difficulty"
        )
        loadLevel(lvl)
    }

    fun restartLevel() {
        loadLevel(_uiState.value.levelMeta)
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.add(snapshotCurrent())
        restoreSnapshot(undoStack.removeAt(undoStack.lastIndex))
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.add(snapshotCurrent())
        restoreSnapshot(redoStack.removeAt(redoStack.lastIndex))
    }

    private fun snapshotCurrent(): GameSnapshot {
        val st = _uiState.value
        return GameSnapshot(
            grid = LevelRepository.cloneGrid(st.grid),
            moves = st.moves,
            anchorLocked = st.anchorLocked,
            selectedSlider = st.selectedSlider
        )
    }

    private fun restoreSnapshot(snap: GameSnapshot) {
        val restored = LevelRepository.cloneGrid(snap.grid)
        physics.syncFromGrid(restored, instant = true)
        val optics = OpticRaytracer.simulate(restored)
        _uiState.update {
            it.copy(
                grid = restored,
                moves = snap.moves,
                anchorLocked = snap.anchorLocked,
                selectedSlider = snap.selectedSlider,
                won = false,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                pendingEchoes = countPendingEchoes(restored),
                optics = optics
            )
        }
    }

    fun clearSelectedSlider() {
        _uiState.update { it.copy(selectedSlider = null) }
    }

    fun interactTile(r: Int, c: Int, pushDirOverride: Int? = null) {
        val st = _uiState.value
        if (st.won || st.inHub) return
        val g = LevelRepository.cloneGrid(st.grid)
        if (r !in g.indices || c !in g[0].indices) return
        val cell = g[r][c]

        if (cell.type in listOf(TileType.EMPTY, TileType.WALL, TileType.TARGET, TileType.PORTAL, TileType.EMITTER)) {
            _uiState.update { it.copy(selectedSlider = null) }
            return
        }

        if (cell.type == TileType.ECHO_ANCHOR) {
            undoStack.add(snapshotCurrent())
            redoStack.clear()
            val nextLocked = !st.anchorLocked
            soundEngine.playPackMove("anchor", st.save.soundPack, st.save.muted)
            var echoed = 0
            if (!nextLocked) {
                echoed = advanceEchoQueues(g, false)
            }
            physics.pulseSpring(r, c, 1.4f)
            commitMoveState(g, st.moves + 1, nextLocked, null, echoed = echoed, collisions = 0)
            showToast(if (nextLocked) "⏳ Echo Anchor LOCKED" else "⏳ Echo Anchor RELEASED")
            return
        }

        if (cell.type == TileType.SLIDER) {
            val openDirs = mutableListOf<Int>()
            for (d in 0 until 4) {
                val nr = r + OpticRaytracer.DIR_DR[d]
                val nc = c + OpticRaytracer.DIR_DC[d]
                if (nr in g.indices && nc in g[0].indices) {
                    val target = g[nr][nc]
                    if (target.type == TileType.EMPTY) {
                        openDirs.add(d)
                    } else if (target.type == TileType.SLIDER) {
                        val br = nr + OpticRaytracer.DIR_DR[d]
                        val bc = nc + OpticRaytracer.DIR_DC[d]
                        if (br in g.indices && bc in g[0].indices && g[br][bc].type == TileType.EMPTY) {
                            openDirs.add(d)
                        }
                    }
                }
            }

            val chosenDir = pushDirOverride ?: if (openDirs.size == 1) openDirs.first() else null
            if (chosenDir == null) {
                _uiState.update { it.copy(selectedSlider = r to c) }
                showToast("Slider selected! Choose ▲◀▶▼ to impulse.")
                return
            }

            if (chosenDir !in openDirs) {
                physics.impulseBounceWall(r, c, chosenDir, st.save.restitution)
                soundEngine.playCollision(1.8f, st.save.muted)
                incrementStats(collisions = 1)
                _uiState.update { it.copy(selectedSlider = r to c) }
                return
            }

            undoStack.add(snapshotCurrent())
            redoStack.clear()

            val nr = r + OpticRaytracer.DIR_DR[chosenDir]
            val nc = c + OpticRaytracer.DIR_DC[chosenDir]
            val dest = g[nr][nc]
            var colInc = 0
            if (dest.type == TileType.SLIDER) {
                val br = nr + OpticRaytracer.DIR_DR[chosenDir]
                val bc = nc + OpticRaytracer.DIR_DC[chosenDir]
                g[br][bc] = dest
                g[nr][nc] = cell
                g[r][c] = TileCell(type = TileType.EMPTY, rotatable = false)
                physics.transferImpulse(r, c, nr, nc, br, bc, chosenDir, st.save.restitution)
                soundEngine.playCollision(2.6f, st.save.muted)
                colInc = 1
            } else {
                g[nr][nc] = cell
                g[r][c] = TileCell(type = TileType.EMPTY, rotatable = false)
                physics.pushSlider(r, c, nr, nc, chosenDir)
                soundEngine.playPackMove("slide", st.save.soundPack, st.save.muted)
            }

            val echoed = advanceEchoQueues(g, st.anchorLocked)
            commitMoveState(g, st.moves + 1, st.anchorLocked, nr to nc, echoed = echoed, collisions = colInc)
            return
        }

        // Rotatable or Drop-Weight tile
        undoStack.add(snapshotCurrent())
        redoStack.clear()
        var echoed = 0

        if (cell.type == TileType.DROP_WEIGHT) {
            if (cell.echoDelay > 0) {
                val nextDrop = !(cell.echoQueue?.nextDropped ?: cell.dropped)
                echoed = advanceEchoQueues(g, st.anchorLocked)
                g[r][c] = g[r][c].copy(echoQueue = EchoQueue(cell.echoDelay, nextDropped = nextDrop))
                soundEngine.playPackMove("echo", st.save.soundPack, st.save.muted)
            } else {
                val nextDrop = !cell.dropped
                g[r][c] = cell.copy(dropped = nextDrop)
                echoed = advanceEchoQueues(g, st.anchorLocked)
                physics.triggerDrop(r, c, nextDrop)
                soundEngine.playPackMove("drop", st.save.soundPack, st.save.muted)
            }
        } else if (cell.rotatable) {
            val curTarget = cell.echoQueue?.nextDir ?: cell.dir
            val nextDir = (curTarget + 1) % 2
            if (cell.echoDelay > 0) {
                echoed = advanceEchoQueues(g, st.anchorLocked)
                g[r][c] = g[r][c].copy(echoQueue = EchoQueue(cell.echoDelay, nextDir = nextDir))
                soundEngine.playPackMove("echo", st.save.soundPack, st.save.muted)
            } else {
                g[r][c] = cell.copy(dir = nextDir)
                echoed = advanceEchoQueues(g, st.anchorLocked)
                physics.pulseSpring(r, c, if (cell.type == TileType.SPRING_BUMPER) 2.2f else 1.0f)
                soundEngine.playPackMove("rotate", st.save.soundPack, st.save.muted)
            }
        }

        physics.syncFromGrid(g, instant = false)
        commitMoveState(g, st.moves + 1, st.anchorLocked, null, echoed = echoed, collisions = 0)
    }

    fun pulseEchoTurn() {
        val st = _uiState.value
        if (st.won || st.inHub) return
        if (countPendingEchoes(st.grid) == 0) {
            showToast("No pending Echoes right now.")
            return
        }
        undoStack.add(snapshotCurrent())
        redoStack.clear()
        val g = LevelRepository.cloneGrid(st.grid)
        val echoed = advanceEchoQueues(g, anchorLocked = false)
        physics.syncFromGrid(g, instant = false)
        commitMoveState(g, st.moves + 1, false, st.selectedSlider, echoed = echoed, collisions = 0)
    }

    private fun advanceEchoQueues(g: MutableList<MutableList<TileCell>>, anchorLocked: Boolean): Int {
        if (anchorLocked) return 0
        var manifested = 0
        for (r in g.indices) {
            for (c in g[0].indices) {
                val cell = g[r][c]
                val q = cell.echoQueue
                if (q != null) {
                    val left = q.turnsLeft - 1
                    if (left <= 0) {
                        g[r][c] = cell.copy(
                            dir = q.nextDir ?: cell.dir,
                            dropped = q.nextDropped ?: cell.dropped,
                            echoQueue = null
                        )
                        manifested++
                        physics.triggerEchoBurst(r, c)
                    } else {
                        g[r][c] = cell.copy(echoQueue = q.copy(turnsLeft = left))
                    }
                }
            }
        }
        if (manifested > 0) {
            soundEngine.playPackMove("echo", _uiState.value.save.soundPack, _uiState.value.save.muted)
        }
        return manifested
    }

    private fun commitMoveState(
        g: List<List<TileCell>>,
        moves: Int,
        anchorLocked: Boolean,
        selectedSlider: Pair<Int, Int>?,
        echoed: Int,
        collisions: Int
    ) {
        val optics = OpticRaytracer.simulate(g)
        incrementStats(movesInc = 1, echoes = echoed, collisions = collisions)

        _uiState.update {
            it.copy(
                grid = g,
                moves = moves,
                anchorLocked = anchorLocked,
                selectedSlider = selectedSlider,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                pendingEchoes = countPendingEchoes(g),
                optics = optics
            )
        }

        if (optics.won) {
            handleVictory()
        }
    }

    private fun handleVictory() {
        val st = _uiState.value
        val meta = st.levelMeta
        val stars = when {
            st.moves <= meta.par -> 3
            st.moves <= meta.par + 2 -> 2
            else -> 1
        }
        var shardReward = stars * 10
        var coinReward = stars * 45 + if (stars == 3) 30 else 0
        var curSave = st.save

        if (meta.chapter > 0) {
            val prev = curSave.campaignStars[meta.id] ?: 0
            if (stars > prev) {
                val updatedMap = curSave.campaignStars.toMutableMap().apply { put(meta.id, stars) }
                curSave = curSave.copy(campaignStars = updatedMap)
                shardReward += (stars - prev) * 8
                coinReward += (stars - prev) * 25
            }
        } else if (meta.isDaily) {
            val key = todayKey()
            if (!curSave.dailyCompleted.containsKey(key)) {
                val updatedDaily = curSave.dailyCompleted.toMutableMap().apply { put(key, stars) }
                val streak = if (curSave.lastDailyDate == prevDayKey()) curSave.dailyStreak + 1 else 1
                curSave = curSave.copy(
                    dailyCompleted = updatedDaily,
                    dailyStreak = streak,
                    lastDailyDate = key
                )
                shardReward += 35
                coinReward += 120
            }
        } else if (meta.isSeeded) {
            if (!curSave.seededSolved.containsKey(meta.id)) {
                val updatedSeed = curSave.seededSolved.toMutableMap().apply { put(meta.id, stars) }
                curSave = curSave.copy(seededSolved = updatedSeed)
                shardReward += 15
                coinReward += 60
            }
        }

        curSave = curSave.copy(
            shards = curSave.shards + shardReward,
            coins = curSave.coins + coinReward,
            stats = curSave.stats.copy(levelsCleared = curSave.stats.levelsCleared + 1)
        )
        curSave = evaluateAchievements(curSave)

        _uiState.update {
            it.copy(
                won = true,
                save = curSave,
                activeModal = ActiveModal.Victory(meta, st.moves, stars, shardReward, coinReward)
            )
        }
        persistSave(curSave)
        soundEngine.playWin(curSave.muted)
        soundEngine.speak("Optical resonance achieved.", curSave.voiceCues)
    }

    fun useSmartHint() {
        val st = _uiState.value
        if (st.inHub || st.won) return
        val cost = 15
        if (st.save.shards < cost) {
            showToast("Need $cost💎 for a Smart Hint!")
            return
        }
        val g = st.grid
        val baseLit = st.optics.satisfiedCount
        var bestTile: Pair<Int, Int>? = null

        val sg = st.levelMeta.solvedGrid
        if (sg != null) {
            outer@ for (r in g.indices) {
                for (c in g[0].indices) {
                    if (g[r][c].rotatable && g[r][c].dir != sg[r][c].dir) {
                        bestTile = r to c
                        break@outer
                    }
                }
            }
        }

        if (bestTile == null) {
            outer2@ for (r in g.indices) {
                for (c in g[0].indices) {
                    val cell = g[r][c]
                    if (cell.rotatable || cell.type == TileType.DROP_WEIGHT || cell.type == TileType.SLIDER) {
                        val test = LevelRepository.cloneGrid(g)
                        test[r][c] = if (cell.type == TileType.DROP_WEIGHT) {
                            cell.copy(dropped = !cell.dropped)
                        } else {
                            cell.copy(dir = (cell.dir + 1) % 2)
                        }
                        if (OpticRaytracer.simulate(test).satisfiedCount > baseLit) {
                            bestTile = r to c
                            break@outer2
                        }
                    }
                }
            }
        }

        if (bestTile == null) {
            var bestSegGain = st.optics.segments.size
            for (r in g.indices) {
                for (c in g[0].indices) {
                    val cell = g[r][c]
                    if (cell.rotatable || cell.type == TileType.DROP_WEIGHT) {
                        val test = LevelRepository.cloneGrid(g)
                        test[r][c] = if (cell.type == TileType.DROP_WEIGHT) {
                            cell.copy(dropped = !cell.dropped)
                        } else {
                            cell.copy(dir = (cell.dir + 1) % 2)
                        }
                        val sim = OpticRaytracer.simulate(test)
                        if (sim.won || sim.segments.size > bestSegGain) {
                            bestSegGain = sim.segments.size
                            bestTile = r to c
                        }
                    }
                }
            }
        }

        if (bestTile == null) {
            outer3@ for (r in g.indices) {
                for (c in g[0].indices) {
                    val cell = g[r][c]
                    if (cell.rotatable || cell.type == TileType.SLIDER || cell.type == TileType.DROP_WEIGHT) {
                        bestTile = r to c
                        break@outer3
                    }
                }
            }
        }

        if (bestTile != null) {
            physics.pulseSpring(bestTile.first, bestTile.second, 1.5f)
        }

        val updatedSave = st.save.copy(
            shards = st.save.shards - cost,
            stats = st.save.stats.copy(hintsUsed = st.save.stats.hintsUsed + 1)
        )
        _uiState.update {
            it.copy(
                save = updatedSave,
                hintCell = bestTile,
                hintExpiresAtMs = System.currentTimeMillis() + 4500L,
                toastMessage = "💡 ${st.levelMeta.hint}"
            )
        }
        persistSave(updatedSave)
    }

    fun selectOrBuyTheme(theme: VisualThemeId) {
        val st = _uiState.value
        var s = st.save
        if (theme.id in s.unlockedThemes) {
            s = s.copy(theme = theme)
        } else {
            if (s.shards < theme.cost) {
                showToast("Not enough Chrono-Shards!")
                return
            }
            s = s.copy(
                shards = s.shards - theme.cost,
                unlockedThemes = s.unlockedThemes + theme.id,
                theme = theme
            )
            s = unlockAchievementIfNeeded(s, "collector")
        }
        _uiState.update { it.copy(save = s) }
        persistSave(s)
    }

    fun selectOrBuySkin(skin: PrismSkinId) {
        val st = _uiState.value
        var s = st.save
        if (skin.id in s.unlockedSkins) {
            s = s.copy(skin = skin)
        } else {
            if (s.shards < skin.cost) {
                showToast("Not enough Chrono-Shards!")
                return
            }
            s = s.copy(
                shards = s.shards - skin.cost,
                unlockedSkins = s.unlockedSkins + skin.id,
                skin = skin
            )
            s = unlockAchievementIfNeeded(s, "collector")
        }
        _uiState.update { it.copy(save = s) }
        persistSave(s)
    }

    fun selectOrBuySound(pack: SoundPackId) {
        val st = _uiState.value
        var s = st.save
        if (pack.id in s.unlockedSounds) {
            s = s.copy(soundPack = pack)
        } else {
            if (s.shards < pack.cost) {
                showToast("Not enough Chrono-Shards!")
                return
            }
            s = s.copy(
                shards = s.shards - pack.cost,
                unlockedSounds = s.unlockedSounds + pack.id,
                soundPack = pack
            )
            s = unlockAchievementIfNeeded(s, "collector")
        }
        _uiState.update { it.copy(save = s) }
        soundEngine.playPackMove("rotate", pack, s.muted)
        persistSave(s)
    }

    fun updatePhysicsSettings(
        preset: GravityPreset? = null,
        restitution: Float? = null,
        timeScale: Float? = null,
        tierOverride: String? = null,
        muted: Boolean? = null,
        voiceCues: Boolean? = null,
        showVectors: Boolean? = null
    ) {
        val cur = _uiState.value.save
        val next = cur.copy(
            gravityPreset = preset ?: cur.gravityPreset,
            gravity = preset?.gravity ?: cur.gravity,
            restitution = restitution ?: cur.restitution,
            timeScale = timeScale ?: cur.timeScale,
            tierOverride = tierOverride ?: cur.tierOverride,
            muted = muted ?: cur.muted,
            voiceCues = voiceCues ?: cur.voiceCues,
            showVectors = showVectors ?: cur.showVectors
        )
        _uiState.update { it.copy(save = next) }
        persistSave(next)
    }

    fun exportSaveJson(): String = saveRepo.encodeJson(_uiState.value.save)

    fun importSaveJson(raw: String) {
        val decoded = saveRepo.decodeJson(raw)
        if (decoded == null) {
            showToast("Invalid save JSON.")
            return
        }
        _uiState.update { it.copy(save = decoded) }
        persistSave(decoded)
        showToast("✅ Save imported!")
    }

    fun resetSave() {
        val fresh = PlayerSaveState()
        _uiState.update { it.copy(save = fresh) }
        persistSave(fresh)
        showToast("Save reset to defaults.")
    }

    fun startFiftyMbBundleBuild(destinationUri: Uri?) {
        if (_uiState.value.bundleBuilding) return
        _uiState.update {
            it.copy(
                bundleBuilding = true,
                bundleProgress = 0f,
                bundleStatus = "Initializing 51.00 MB (53,477,376 bytes) synthesis..."
            )
        }
        viewModelScope.launch {
            try {
                val totalBytes = saveRepo.buildFiftyMbBundle(destinationUri) { pct, _, status ->
                    _uiState.update {
                        it.copy(bundleProgress = pct, bundleStatus = status)
                    }
                }
                var s = _uiState.value.save
                s = s.copy(stats = s.stats.copy(bundlesBuilt = s.stats.bundlesBuilt + 1))
                s = unlockAchievementIfNeeded(s, "bundle_1")
                _uiState.update {
                    it.copy(
                        bundleBuilding = false,
                        bundleProgress = 1f,
                        save = s,
                        toastMessage = "📦 Bundle ready (${String.format("%,d", totalBytes)} bytes)"
                    )
                }
                persistSave(s)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        bundleBuilding = false,
                        bundleStatus = "Error building bundle: ${e.message ?: "Write failed"}"
                    )
                }
            }
        }
    }

    private fun incrementStats(movesInc: Int = 0, echoes: Int = 0, collisions: Int = 0) {
        var s = _uiState.value.save
        val st = s.stats
        // Award +5 coins per move so player's coins grow live while playing
        val moveCoins = movesInc * 5
        s = s.copy(
            coins = s.coins + moveCoins,
            stats = st.copy(
                totalMoves = st.totalMoves + movesInc,
                echoesTriggered = st.echoesTriggered + echoes,
                physicsCollisions = st.physicsCollisions + collisions
            )
        )
        s = evaluateAchievements(s)
        _uiState.update { it.copy(save = s) }
        persistSave(s)
    }

    fun updatePlayerProfile(name: String, countryCode: String) {
        val cleanName = name.trim().take(18).ifEmpty { "You" }
        val updated = _uiState.value.save.copy(
            playerName = cleanName,
            playerCountryCode = countryCode
        )
        _uiState.update { it.copy(save = updated) }
        persistSave(updated)
        showToast("Profile updated for Rank board!")
    }

    fun buildLeaderboard(save: PlayerSaveState = _uiState.value.save): List<LeaderboardEntry> {
        val playerDiamonds = save.shards
        val playerCoins = save.coins
        val levels = save.stats.levelsCleared
        val moves = save.stats.totalMoves

        data class RivalSeed(
            val code: String,
            val flag: String,
            val name: String,
            val baseDiamonds: Int,
            val baseCoins: Int,
            val growthRate: Double
        )

        val rivals = listOf(
            RivalSeed("JP", "🇯🇵", "Aoi_Optics", 165, 340, 1.12),
            RivalSeed("IN", "🇮🇳", "Aarav_956", 145, 300, 1.05),
            RivalSeed("DE", "🇩🇪", "LukasPrism", 130, 275, 0.98),
            RivalSeed("US", "🇺🇸", "NovaRay_X", 115, 240, 0.92),
            RivalSeed("KR", "🇰🇷", "MinhoChrono", 105, 220, 0.88),
            RivalSeed("GB", "🇬🇧", "AriaVector", 92, 195, 0.82),
            RivalSeed("BR", "🇧🇷", "RafaelLight", 80, 175, 0.76),
            RivalSeed("FR", "🇫🇷", "ChloeEcho", 70, 155, 0.70),
            RivalSeed("CA", "🇨🇦", "LiamQuantum", 58, 130, 0.64),
            RivalSeed("AU", "🇦🇺", "ZaraFlux", 45, 110, 0.58)
        )

        // Player progression above starter values (120 diamonds, 250 coins) + play activity
        val gainedDiamonds = (playerDiamonds - 120).coerceAtLeast(0)
        val gainedCoins = (playerCoins - 250).coerceAtLeast(0)
        val playBoostDiamonds = levels * 14 + moves * 2
        val playBoostCoins = levels * 55 + moves * 6

        val entries = mutableListOf<LeaderboardEntry>()
        for (r in rivals) {
            val d = (r.baseDiamonds + ((gainedDiamonds + playBoostDiamonds) * r.growthRate).toInt()).coerceAtLeast(r.baseDiamonds)
            val c = (r.baseCoins + ((gainedCoins + playBoostCoins) * r.growthRate).toInt()).coerceAtLeast(r.baseCoins)
            entries.add(
                LeaderboardEntry(
                    rank = 0,
                    countryFlag = r.flag,
                    countryCode = r.code,
                    name = r.name,
                    diamonds = d,
                    coins = c,
                    isPlayer = false
                )
            )
        }

        val playerCountry = COUNTRIES.firstOrNull { it.code == save.playerCountryCode } ?: COUNTRIES.first()
        entries.add(
            LeaderboardEntry(
                rank = 0,
                countryFlag = playerCountry.flag,
                countryCode = playerCountry.code,
                name = "${save.playerName} (You)",
                diamonds = playerDiamonds,
                coins = playerCoins,
                isPlayer = true
            )
        )

        val sorted = entries.sortedWith(
            compareByDescending<LeaderboardEntry> { it.diamonds * 10L + it.coins }
                .thenByDescending { it.diamonds }
        )
        return sorted.mapIndexed { idx, item -> item.copy(rank = idx + 1) }
    }

    private fun evaluateAchievements(input: PlayerSaveState): PlayerSaveState {
        var s = input
        val levels = LevelRepository.CAMPAIGN_LEVELS
        if (s.stats.levelsCleared > 0) s = unlockAchievementIfNeeded(s, "first_light")
        if (levels.slice(0..5).all { (s.campaignStars[it.id] ?: 0) > 0 }) s = unlockAchievementIfNeeded(s, "ch1_master")
        if (levels.slice(6..11).all { (s.campaignStars[it.id] ?: 0) > 0 }) s = unlockAchievementIfNeeded(s, "ch2_master")
        if (levels.all { (s.campaignStars[it.id] ?: 0) > 0 }) s = unlockAchievementIfNeeded(s, "ch3_master")
        if (s.campaignStars.values.count { it >= 3 } >= 5) s = unlockAchievementIfNeeded(s, "three_star_5")
        if (s.stats.physicsCollisions >= 25) s = unlockAchievementIfNeeded(s, "collision_25")
        if (s.stats.echoesTriggered >= 15) s = unlockAchievementIfNeeded(s, "echo_15")
        if (s.dailyCompleted.isNotEmpty()) s = unlockAchievementIfNeeded(s, "daily_1")
        if (s.seededSolved.size >= 5) s = unlockAchievementIfNeeded(s, "seeded_5")
        if (s.stats.totalMoves >= 100) s = unlockAchievementIfNeeded(s, "century_moves")
        return s
    }

    private fun unlockAchievementIfNeeded(s: PlayerSaveState, id: String): PlayerSaveState {
        if (s.achievements.containsKey(id)) return s
        val def = LevelRepository.ACHIEVEMENTS.firstOrNull { it.id == id } ?: return s
        val map = s.achievements.toMutableMap().apply { put(id, System.currentTimeMillis()) }
        showToast("🏆 ${def.title} (+${def.reward}💎 +${def.reward * 3}🪙)")
        return s.copy(
            shards = s.shards + def.reward,
            coins = s.coins + def.reward * 3,
            achievements = map
        )
    }

    companion object {
        val COUNTRIES = listOf(
            CountryOption("IN", "🇮🇳", "India"),
            CountryOption("US", "🇺🇸", "USA"),
            CountryOption("JP", "🇯🇵", "Japan"),
            CountryOption("DE", "🇩🇪", "Germany"),
            CountryOption("KR", "🇰🇷", "South Korea"),
            CountryOption("GB", "🇬🇧", "UK"),
            CountryOption("BR", "🇧🇷", "Brazil"),
            CountryOption("FR", "🇫🇷", "France"),
            CountryOption("CA", "🇨🇦", "Canada"),
            CountryOption("AU", "🇦🇺", "Australia")
        )
    }

    private fun persistSave(s: PlayerSaveState) {
        viewModelScope.launch { saveRepo.persistSave(s) }
    }

    private fun countPendingEchoes(grid: List<List<TileCell>>): Int {
        var count = 0
        for (row in grid) {
            for (cell in row) {
                if (cell.echoQueue != null) count++
            }
        }
        return count
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun prevDayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(System.currentTimeMillis() - 86_400_000L))

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }
}
