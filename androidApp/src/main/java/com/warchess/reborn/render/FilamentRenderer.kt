package com.warchess.reborn.render

import android.app.ActivityManager
import android.content.Context
import android.view.Surface
import android.view.SurfaceView
import com.google.android.filament.*
import com.google.android.filament.android.UiHelper
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.FilamentInstance
import com.warchess.reborn.engine.Piece
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import com.google.android.filament.utils.Utils
import java.nio.ByteBuffer
import kotlin.math.cos
import kotlin.math.sin

/** Filament scene renderer. All Filament calls are made on the UI/render thread. */
class FilamentRenderer(private val context: Context) {
    var isAvailable: Boolean = false
        private set

    private var engine: Engine? = null
    private var renderer: Renderer? = null
    private var scene: Scene? = null
    private var view: View? = null
    private var swapChain: SwapChain? = null
    private var camera: Camera? = null
    private var cameraEntity: Int = 0
    private var sunEntity: Int = 0
    private var uiHelper: UiHelper? = null
    private var materialProvider: UbershaderProvider? = null
    private var assetLoader: AssetLoader? = null
    private var resourceLoader: ResourceLoader? = null
    private var boardAsset: FilamentAsset? = null
    private val pieceAssets = linkedMapOf<String, FilamentAsset>()
    private val piecePools = linkedMapOf<String, MutableList<FilamentInstance>>()
    private val activePieceInstances = mutableListOf<FilamentInstance>()
    private val pieceInstancesBySquare = linkedMapOf<Int, FilamentInstance>()
    private data class PieceMoveAnimation(
        val instance: FilamentInstance,
        val fromFile: Float,
        val fromRank: Float,
        val toFile: Float,
        val toRank: Float,
        val kind: String,
        val battleEventType: String?,
        val startedAtNanos: Long,
        val transform: FloatArray = FloatArray(16)
    )
    private data class ImpactAnimation(
        val instance: FilamentInstance,
        val square: Int,
        val startedAtNanos: Long,
        val transform: FloatArray = FloatArray(16)
    )
    private data class DeathAnimation(
        val instance: FilamentInstance,
        val square: Int,
        val startedAtNanos: Long
    )
    private data class CharacterClip(val index: Int, val duration: Float)
    private data class PieceIdleAnimation(
        val instance: FilamentInstance,
        val file: Float,
        val rank: Float,
        val phase: Float,
        val transform: FloatArray = FloatArray(16)
    )
    private val pieceMoveAnimations = mutableListOf<PieceMoveAnimation>()
    private val pieceIdleAnimations = mutableListOf<PieceIdleAnimation>()
    private val activeImpactInstances = mutableListOf<ImpactAnimation>()
    private val activeDeathAnimations = mutableListOf<DeathAnimation>()
    private val characterClipCache = java.util.IdentityHashMap<FilamentInstance, Map<String, CharacterClip>>()
    private val highlightAssets = linkedMapOf<String, FilamentAsset>()
    private val highlightPools = linkedMapOf<String, MutableList<FilamentInstance>>()
    private val activeHighlightInstances = mutableListOf<FilamentInstance>()

    private var lastBoardSnapshot: List<Piece?>? = null
    private var lastFactionSnapshot: Pair<String, String>? = null
    private var currentArena: String = "board_arena"
    private var lastHighlightSnapshot: Triple<Int?, Set<Int>, Pair<Int, Int>?>? = null
    private var lastBattleEventSequence: Long? = null
    private var indirectLight: IndirectLight? = null
    private var cameraController: CameraController? = null
    private var fallbackOrbit = true
    private var targetFrameIntervalNanos = 16_666_667L
    private var lastRenderedFrameNanos = 0L

    fun initialize(surfaceView: SurfaceView): Boolean = try {
        Utils.init()
        val e = Engine.create()
        engine = e
        renderer = e.createRenderer()
        scene = e.createScene()
        val memoryInfo = ActivityManager.MemoryInfo()
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        activityManager?.getMemoryInfo(memoryInfo)
        // Use Android's low-RAM classification plus total memory as a conservative
        // fallback. Keep a clean 30/60 Hz budget rather than an unstable 45 Hz target.
        val totalRamGb = memoryInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
        val lowMemoryDevice = activityManager?.isLowRamDevice == true || totalRamGb < 3.5
        targetFrameIntervalNanos = if (lowMemoryDevice) 33_333_333L else 16_666_667L
        view = e.createView().apply {
            scene = this@FilamentRenderer.scene
            isPostProcessingEnabled = !lowMemoryDevice
            antiAliasing = View.AntiAliasing.FXAA
        }

        cameraEntity = EntityManager.get().create()
        camera = e.createCamera(cameraEntity).apply {
            setExposure(16f, 1f / 125f, 100f)
            setProjection(45.0, 16.0 / 9.0, 0.1, 100.0, Camera.Fov.VERTICAL)
            lookAt(0.0, 7.0, 9.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0)
        }
        view?.camera = camera

        materialProvider = UbershaderProvider(e)
        assetLoader = AssetLoader(e, materialProvider!!, EntityManager.get())
        resourceLoader = ResourceLoader(e, true)
        buildProceduralLighting()
        loadGltfIfAvailable("models/board_arena.glb")

        uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK).apply {
            renderCallback = object : UiHelper.RendererCallback {
                override fun onNativeWindowChanged(surface: Surface) {
                    swapChain = engine?.createSwapChain(surface)
                }
                override fun onDetachedFromSurface() {
                    swapChain?.let { engine?.destroySwapChain(it) }
                    swapChain = null
                }
                override fun onResized(width: Int, height: Int) {
                    if (height <= 0) return
                    view?.viewport = Viewport(0, 0, width, height)
                    camera?.setProjection(45.0, width.toDouble() / height, 0.1, 100.0, Camera.Fov.VERTICAL)
                }
            }
        }
        uiHelper?.attachTo(surfaceView)
        isAvailable = true
        true
    } catch (t: Throwable) {
        android.util.Log.e(TAG, "Filament initialization failed", t)
        destroy()
        false
    }

    fun setCameraController(controller: CameraController) {
        cameraController = controller
        fallbackOrbit = false
    }

    /** Synchronizes independent Filament instances with the authoritative chess-engine board. */
    fun updateBoard(
        board: List<Piece?>,
        whiteFaction: String = "white_army",
        blackFaction: String = "dark_army",
        lastMove: Pair<Int, Int>? = null,
        battleEventType: String? = null
    ) {
        val factionSnapshot = whiteFaction to blackFaction
        if (!isAvailable || (lastBoardSnapshot == board && lastFactionSnapshot == factionSnapshot)) return
        val e = engine ?: return
        val s = scene ?: return
        val loader = assetLoader ?: return
        val previousBoard = lastBoardSnapshot
        val previousFactions = lastFactionSnapshot
        val previousInstances = pieceInstancesBySquare.toMap()
        val capturedSquare = lastMove?.second?.takeIf { square ->
            battleEventType == "CAPTURE" &&
                previousBoard?.get(square) != null &&
                board.getOrNull(square)?.color != previousBoard?.get(square)?.color
        }
        val capturedInstance = capturedSquare?.let { previousInstances[it] }
        lastBoardSnapshot = board.toList()
        lastFactionSnapshot = factionSnapshot

        activePieceInstances.forEach { instance ->
            if (instance !== capturedInstance) s.removeEntities(instance.entities)
        }
        activePieceInstances.clear()
        if (capturedInstance != null && capturedSquare != null) {
            setPieceTransform(e, capturedInstance, capturedSquare % 8 - 3.5f, capturedSquare / 8 - 3.5f, PIECE_BOARD_OFFSET_Y)
            activeDeathAnimations.removeAll { it.instance === capturedInstance }
            activeDeathAnimations += DeathAnimation(capturedInstance, capturedSquare, now)
        }
        pieceInstancesBySquare.clear()
        pieceMoveAnimations.clear()
        pieceIdleAnimations.clear()
        val claimedPreviousSquares = mutableSetOf<Int>()
        val usedInstances = mutableMapOf<String, MutableSet<FilamentInstance>>()
        val now = System.nanoTime()

        board.forEachIndexed { square, piece ->
            if (piece == null) return@forEachIndexed
            val side = if (piece.color == com.warchess.reborn.engine.Color.WHITE) "white" else "black"
            val key = "piece_" + side + "_" + piece.type.name.lowercase()
            val asset = pieceAssets[key] ?: loadPieceAsset(key) ?: return@forEachIndexed
            val pool = piecePools.getOrPut(key) { mutableListOf() }
            val usedForKey = usedInstances.getOrPut(key) { mutableSetOf() }

            // Reuse the same miniature when its faction/role survives the move, then animate it.
            val previousPieceMatches: (Int) -> Boolean = { old ->
                old in 0..63 &&
                    old !in claimedPreviousSquares &&
                    (lastMove?.let { move -> old == move.first && square != move.second } != true) &&
                    previousBoard?.get(old)?.let { it.color == piece.color && it.type == piece.type } == true &&
                    previousInstances.containsKey(old)
            }
            // Prefer the engine-reported origin for the piece that made the move.
            // This avoids confusing identical pawns when several are close together.
            val preferredOrigin = lastMove?.takeIf { move ->
                square == move.second &&
                    previousFactions == factionSnapshot &&
                    previousPieceMatches(move.first)
            }?.first
            val oldSquare = if (previousFactions == factionSnapshot && previousBoard != null) {
                preferredOrigin ?: previousBoard.indices
                    .filter(previousPieceMatches)
                    .minByOrNull { old ->
                        kotlin.math.abs(old % 8 - square % 8) + kotlin.math.abs(old / 8 - square / 8)
                    }
            } else null
            val reused = oldSquare?.let { previousInstances[it] }
            val instance = reused ?: pool.firstOrNull { candidate ->
                candidate !in usedForKey && activeDeathAnimations.none { it.instance === candidate }
            } ?: loader.createInstance(asset)?.also { pool.add(it) }
                ?: return@forEachIndexed
            usedForKey += instance
            if (oldSquare != null && reused != null) claimedPreviousSquares += oldSquare

            val toFile = (square % 8).toFloat() - 3.5f
            val toRank = (square / 8).toFloat() - 3.5f
            if (oldSquare != null && reused != null && oldSquare != square) {
                val fromFile = (oldSquare % 8).toFloat() - 3.5f
                val fromRank = (oldSquare / 8).toFloat() - 3.5f
                setPieceTransform(e, instance, fromFile, fromRank, PIECE_BOARD_OFFSET_Y)
                pieceMoveAnimations += PieceMoveAnimation(
                    instance = instance,
                    fromFile = fromFile,
                    fromRank = fromRank,
                    toFile = toFile,
                    toRank = toRank,
                    kind = piece.type.name.lowercase(),
                    battleEventType = battleEventType,
                    startedAtNanos = now
                )
            } else {
                setPieceTransform(e, instance, toFile, toRank, PIECE_BOARD_OFFSET_Y)
            }
            s.addEntities(instance.entities)
            activePieceInstances += instance
            pieceInstancesBySquare[square] = instance
            pieceIdleAnimations += PieceIdleAnimation(
                instance = instance,
                file = toFile,
                rank = toRank,
                phase = (square * 0.73f) % (2f * Math.PI.toFloat())
            )
        }
    }

    private fun characterClips(instance: FilamentInstance): Map<String, CharacterClip> =
        characterClipCache.getOrPut(instance) {
            val animator = instance.animator
            val clips = linkedMapOf<String, CharacterClip>()
            for (index in 0 until animator.animationCount) {
                val name = animator.getAnimationName(index).lowercase()
                clips[name] = CharacterClip(index, animator.getAnimationDuration(index))
            }
            clips
        }

    private fun applyCharacterClip(
        instance: FilamentInstance,
        clipName: String,
        elapsedSeconds: Float,
        loop: Boolean = true
    ): Float {
        val clip = characterClips(instance)[clipName.lowercase()] ?: return 0f
        val animator = instance.animator
        val duration = clip.duration.coerceAtLeast(0.001f)
        val time = if (loop) elapsedSeconds % duration else elapsedSeconds.coerceIn(0f, duration)
        animator.applyAnimation(clip.index, time)
        animator.updateBoneMatrices()
        return duration
    }

    private fun setPieceTransform(engine: Engine, instance: FilamentInstance, file: Float, rank: Float, y: Float) {
        val transform = FloatArray(16)
        android.opengl.Matrix.setIdentityM(transform, 0)
        android.opengl.Matrix.translateM(transform, 0, file, y, rank)
        engine.transformManager.setTransform(engine.transformManager.getInstance(instance.root), transform)
    }

    /** Switches the loaded battlefield without recreating the Filament engine. */
    fun setArena(arenaId: String) {
        val allowed = setOf(
            "desert", "enchanted_forest", "frozen_wastes", "graveyard", "catacombs", "sky_sanctum",
            "jungle_sanctuaries", "ancient_temples", "dragon_cave", "volcanic_lava", "ruined_castle"
        )
        val safeId = arenaId.takeIf { it in allowed } ?: "sky_sanctum"
        val path = "arena_" + safeId + ".glb"
        if (!isAvailable || currentArena == path) return
        boardAsset?.let { asset ->
            scene?.removeEntities(asset.entities)
            scene?.removeEntities(asset.lightEntities)
            assetLoader?.destroyAsset(asset)
        }
        boardAsset = null
        currentArena = path
        loadGltfIfAvailable("models/" + path)
    }

    /** Draws selected, legal-destination and last-move frames directly in the 3D scene. */
    fun updateHighlights(
        selected: Int?,
        legalSquares: Set<Int>,
        lastMove: Pair<Int, Int>?,
        battleEventSequence: Long? = null,
        battleEventType: String? = null
    ) {
        val snapshot = Triple(selected, legalSquares.toSet(), lastMove)
        val eventChanged = battleEventSequence != null && battleEventSequence != lastBattleEventSequence
        if (!isAvailable || (lastHighlightSnapshot == snapshot && !eventChanged)) return
        val previousSnapshot = lastHighlightSnapshot
        if (battleEventSequence != null) lastBattleEventSequence = battleEventSequence
        val e = engine ?: return
        val s = scene ?: return
        val loader = assetLoader ?: return
        lastHighlightSnapshot = snapshot
        activeHighlightInstances.forEach { s.removeEntities(it.entities) }
        activeHighlightInstances.clear()
        val requests = mutableListOf<Pair<String, Int>>()
        lastMove?.let {
            requests += "highlight_last" to it.first
            requests += "highlight_last" to it.second
            // Spawn a one-shot landing burst only when a new engine move arrives.
            if (eventChanged || previousSnapshot?.third != lastMove) {
                // The event stream is authoritative; keep the impact effect synchronized
                // even when a move is replayed after undo or a repeated position occurs.
                requests += "effect_impact_burst" to it.second
            }
        }
        selected?.let { requests += "highlight_selected" to it }
        legalSquares.forEach { requests += "highlight_legal" to it }
        val used = mutableMapOf<String, Int>()
        requests.distinct().forEach { (key, square) ->
            val asset = highlightAssets[key] ?: loadHighlightAsset(key) ?: return@forEach
            val pool = highlightPools.getOrPut(key) { mutableListOf() }
            val slot = used[key] ?: 0
            val instance = if (key == "effect_impact_burst") {
                pool.firstOrNull { candidate ->
                    activeImpactInstances.none { active -> active.instance === candidate }
                } ?: loader.createInstance(asset)?.also { pool.add(it) }
            } else {
                pool.getOrNull(slot) ?: loader.createInstance(asset)?.also { pool.add(it) }
            } ?: return@forEach
            used[key] = slot + 1
            val transform = FloatArray(16)
            android.opengl.Matrix.setIdentityM(transform, 0)
            android.opengl.Matrix.translateM(transform, 0, square % 8 - 3.5f, HIGHLIGHT_BOARD_HEIGHT, square / 8 - 3.5f)
            e.transformManager.setTransform(e.transformManager.getInstance(instance.root), transform)
            s.addEntities(instance.entities)
            if (key == "effect_impact_burst") {
                activeImpactInstances += ImpactAnimation(instance, square, System.nanoTime())
            } else {
                activeHighlightInstances += instance
            }
        }
    }

    private fun loadHighlightAsset(key: String): FilamentAsset? {
        val loader = assetLoader ?: return null
        val resources = resourceLoader ?: return null
        return try {
            val bytes = context.assets.open("models/" + key + ".glb").use { it.readBytes() }
            val asset = loader.createAsset(ByteBuffer.wrap(bytes)) ?: return null
            resources.asyncBeginLoad(asset)
            highlightAssets[key] = asset
            asset
        } catch (t: Throwable) {
            android.util.Log.e(TAG, "Unable to load board highlight: " + key, t)
            null
        }
    }

    private fun loadPieceAsset(key: String): FilamentAsset? {
        val loader = assetLoader ?: return null
        val resources = resourceLoader ?: return null
        return try {
            val bytes = context.assets.open("models/" + key + ".glb").use { it.readBytes() }
            val asset = loader.createAsset(ByteBuffer.wrap(bytes)) ?: return null
            resources.asyncBeginLoad(asset)
            pieceAssets[key] = asset
            asset
        } catch (t: Throwable) {
            android.util.Log.e(TAG, "Unable to load independent piece model: " + key, t)
            null
        }
    }

    private fun buildProceduralLighting() {
        val e = engine ?: return
        val s = scene ?: return
        sunEntity = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(1.0f, 0.88f, 0.72f)
            .intensity(90_000f)
            .direction(-0.45f, -1.0f, -0.35f)
            .castShadows(true)
            .build(e, sunEntity)
        s.addEntity(sunEntity)
        indirectLight = IndirectLight.Builder()
            .irradiance(3, FloatArray(27) { 0.18f })
            .build(e)
        s.indirectLight = indirectLight
    }

    private fun loadGltfIfAvailable(path: String) {
        val loader = assetLoader ?: return
        val resources = resourceLoader ?: return
        try {
            val bytes = context.assets.open(path).use { it.readBytes() }
            val asset = loader.createAsset(ByteBuffer.wrap(bytes)) ?: return
            boardAsset = asset
            resources.asyncBeginLoad(asset)
            scene?.addEntities(asset.entities)
            scene?.addEntities(asset.lightEntities)
        } catch (t: Throwable) {
            android.util.Log.w(TAG, "Optional scene asset unavailable: $path", t)
        }
    }

    fun renderFrame(frameTimeNanos: Long) {
        if (!isAvailable) return
        val r = renderer ?: return
        val v = view ?: return
        val sc = swapChain ?: return
        // Adaptive frame pacing prevents the render loop from spending GPU time
        // above the device's memory-based budget when Choreographer ticks faster.
        if (lastRenderedFrameNanos != 0L &&
            frameTimeNanos - lastRenderedFrameNanos < targetFrameIntervalNanos
        ) return
        lastRenderedFrameNanos = frameTimeNanos
        resourceLoader?.asyncUpdateLoad()
        if (pieceMoveAnimations.isNotEmpty()) {
            val now = frameTimeNanos
            val iterator = pieceMoveAnimations.iterator()
            while (iterator.hasNext()) {
                val animation = iterator.next()
                val raw = ((now - animation.startedAtNanos).toFloat() / PIECE_MOVE_DURATION_NANOS).coerceIn(0f, 1f)
                val eased = raw * raw * (3f - 2f * raw)
                // A chess move is staged as a readable, weighty arc rather than a
                // straight translation: anticipation at take-off, a lifted travel
                // arc, then a short controlled landing settle.
                val arc = sin(raw * Math.PI).toFloat().coerceAtLeast(0f)
                // Each chess role has its own movement weight and attack language.
                // This is root-level combat staging; authored skeletal animation is a later asset phase.
                val liftFactor = when (animation.kind) {
                    "knight" -> 1.55f
                    "queen" -> 1.28f
                    "bishop" -> 1.08f
                    "rook" -> 0.62f
                    "king" -> 0.78f
                    else -> 0.52f
                }
                val lift = arc * PIECE_MOVE_LIFT * liftFactor
                val elapsedSeconds = (now - animation.startedAtNanos).coerceAtLeast(0L) / 1_000_000_000f
                val clip = if (animation.battleEventType == "CAPTURE" && raw < 0.82f) "Attack" else "Walk"
                applyCharacterClip(animation.instance, clip, elapsedSeconds)
                val file = animation.fromFile + (animation.toFile - animation.fromFile) * eased
                val rank = animation.fromRank + (animation.toRank - animation.fromRank) * eased
                val transform = animation.transform
                android.opengl.Matrix.setIdentityM(transform, 0)
                android.opengl.Matrix.translateM(transform, 0, file, PIECE_BOARD_OFFSET_Y + lift, rank)
                val travelAngle = Math.toDegrees(
                    kotlin.math.atan2(
                        (animation.toRank - animation.fromRank).toDouble(),
                        (animation.toFile - animation.fromFile).toDouble()
                    )
                ).toFloat()
                val attackSway = sin(raw * 2.0 * Math.PI).toFloat() * when (animation.kind) {
                    "queen" -> 15.0f
                    "knight" -> 11.0f
                    "bishop" -> 8.0f
                    "rook" -> 2.0f
                    "king" -> 4.0f
                    else -> 5.0f
                }
                val bank = arc * when (animation.kind) {
                    "knight" -> 13.0f
                    "queen" -> 9.0f
                    "bishop" -> 5.0f
                    else -> 2.0f
                }
                val captureThrust = if (animation.battleEventType == "CAPTURE") {
                    sin(raw * Math.PI).toFloat().coerceAtLeast(0f) * 0.12f
                } else 0f
                val landingPulse = 1.0f + arc * when (animation.kind) {
                    "rook", "king" -> 0.065f
                    "queen", "knight" -> 0.055f
                    else -> 0.035f
                }
                android.opengl.Matrix.rotateM(transform, 0, travelAngle + attackSway, 0f, 1f, 0f)
                android.opengl.Matrix.rotateM(transform, 0, bank, 0f, 0f, 1f)
                android.opengl.Matrix.translateM(transform, 0, 0f, 0f, -captureThrust)
                android.opengl.Matrix.scaleM(transform, 0, landingPulse, 1.0f - arc * 0.025f, landingPulse)
                engine?.let { filamentEngine ->
                    filamentEngine.transformManager.setTransform(
                        filamentEngine.transformManager.getInstance(animation.instance.root), transform
                    )
                }
                if (raw >= 1f) iterator.remove()
            }
        }
        if (pieceIdleAnimations.isNotEmpty()) {
            val moving = pieceMoveAnimations
            val seconds = frameTimeNanos / 1_000_000_000.0
            val filamentEngine = engine
            pieceIdleAnimations.forEach { idle ->
                if (moving.any { it.instance === idle.instance }) return@forEach
                applyCharacterClip(idle.instance, "Idle", (seconds + idle.phase).toFloat())
                val breathing = sin(seconds * 2.15 + idle.phase).toFloat() * 0.024f
                val sway = sin(seconds * 1.35 + idle.phase).toFloat() * 1.25f
                val transform = idle.transform
                android.opengl.Matrix.setIdentityM(transform, 0)
                android.opengl.Matrix.translateM(
                    transform, 0, idle.file, PIECE_BOARD_OFFSET_Y + breathing, idle.rank
                )
                android.opengl.Matrix.rotateM(transform, 0, sway, 0f, 1f, 0f)
                filamentEngine?.let { activeEngine ->
                    activeEngine.transformManager.setTransform(
                        activeEngine.transformManager.getInstance(idle.instance.root), transform
                    )
                }
            }
        }
        if (activeDeathAnimations.isNotEmpty()) {
            val iterator = activeDeathAnimations.iterator()
            while (iterator.hasNext()) {
                val death = iterator.next()
                val elapsed = (frameTimeNanos - death.startedAtNanos).coerceAtLeast(0L) / 1_000_000_000f
                val duration = applyCharacterClip(death.instance, "Death", elapsed, loop = false)
                if (duration <= 0f || elapsed >= duration) {
                    scene?.removeEntities(death.instance.entities)
                    iterator.remove()
                }
            }
        }
        if (activeImpactInstances.isNotEmpty()) {
            val e = engine
            val s = scene
            val iterator = activeImpactInstances.iterator()
            while (iterator.hasNext()) {
                val animation = iterator.next()
                val raw = ((frameTimeNanos - animation.startedAtNanos).toFloat() /
                    IMPACT_DURATION_NANOS).coerceIn(0f, 1f)
                val eased = raw * raw * (3f - 2f * raw)
                // Expanding impact pulse with a slight rebound: the ring grows
                // quickly, eases, and settles instead of scaling linearly.
                val pulse = sin(raw * Math.PI).toFloat().coerceAtLeast(0f)
                val scale = 0.22f + pulse * 1.48f
                val lift = pulse * 0.20f
                val transform = animation.transform
                android.opengl.Matrix.setIdentityM(transform, 0)
                android.opengl.Matrix.translateM(
                    transform, 0,
                    animation.square % 8 - 3.5f,
                    HIGHLIGHT_BOARD_HEIGHT + lift,
                    animation.square / 8 - 3.5f
                )
                android.opengl.Matrix.scaleM(transform, 0, scale, scale, scale)
                e?.let { filamentEngine ->
                    filamentEngine.transformManager.setTransform(
                        filamentEngine.transformManager.getInstance(animation.instance.root), transform
                    )
                }
                if (raw >= 1f) {
                    s?.removeEntities(animation.instance.entities)
                    iterator.remove()
                }
            }
        }

        val eye = cameraController?.computeEye()
        if (eye != null) {
            camera?.lookAt(
                eye[0].toDouble(), eye[1].toDouble(), eye[2].toDouble(),
                eye[3].toDouble(), eye[4].toDouble(), eye[5].toDouble(),
                0.0, 1.0, 0.0
            )
        } else if (fallbackOrbit) {
            val time = frameTimeNanos / 1_000_000_000.0
            camera?.lookAt(cos(time * 0.08) * 9.0, 7.0, sin(time * 0.08) * 9.0,
                0.0, 0.0, 0.0, 0.0, 1.0, 0.0)
        }
        if (r.beginFrame(sc, frameTimeNanos)) {
            try { r.render(v) } finally { r.endFrame() }
        }
    }

    fun destroy() {
        isAvailable = false
        lastRenderedFrameNanos = 0L
        uiHelper?.detach()
        uiHelper = null
        resourceLoader?.asyncCancelLoad()
        resourceLoader?.evictResourceData()
        activeHighlightInstances.forEach { instance -> scene?.removeEntities(instance.entities) }
        activeHighlightInstances.clear()
        activeImpactInstances.forEach { animation -> scene?.removeEntities(animation.instance.entities) }
        activeImpactInstances.clear()
        lastHighlightSnapshot = null
        lastBattleEventSequence = null
        lastBoardSnapshot = null
        lastFactionSnapshot = null
        currentArena = "board_arena"
        highlightAssets.values.forEach { asset -> assetLoader?.destroyAsset(asset) }
        highlightAssets.clear()
        highlightPools.clear()
        activePieceInstances.forEach { instance -> scene?.removeEntities(instance.entities) }
        activeDeathAnimations.forEach { death -> scene?.removeEntities(death.instance.entities) }
        activePieceInstances.clear()
        pieceInstancesBySquare.clear()
        pieceMoveAnimations.clear()
        pieceIdleAnimations.clear()
        pieceAssets.values.forEach { asset -> assetLoader?.destroyAsset(asset) }
        pieceAssets.clear()
        piecePools.clear()
        activeDeathAnimations.clear()
        characterClipCache.clear()
        boardAsset?.let { asset ->
            scene?.removeEntities(asset.entities)
            scene?.removeEntities(asset.lightEntities)
            assetLoader?.destroyAsset(asset)
        }
        boardAsset = null
        assetLoader?.destroy()
        assetLoader = null
        materialProvider?.destroyMaterials()
        materialProvider?.destroy()
        materialProvider = null
        resourceLoader?.destroy()
        resourceLoader = null
        swapChain?.let { engine?.destroySwapChain(it) }
        swapChain = null
        if (cameraEntity != 0) {
            engine?.destroyCameraComponent(cameraEntity)
            EntityManager.get().destroy(cameraEntity)
            cameraEntity = 0
        }
        if (sunEntity != 0) {
            engine?.destroyEntity(sunEntity)
            EntityManager.get().destroy(sunEntity)
            sunEntity = 0
        }
        indirectLight?.let { engine?.destroyIndirectLight(it) }
        indirectLight = null
        renderer?.let { engine?.destroyRenderer(it) }
        renderer = null
        view?.let { engine?.destroyView(it) }
        view = null
        scene?.let { engine?.destroyScene(it) }
        scene = null
        engine?.destroy()
        engine = null
        camera = null
        cameraController = null
    }

    companion object { private const val TAG = "FilamentRenderer"; private const val PIECE_BOARD_OFFSET_Y = 0.12f; private const val HIGHLIGHT_BOARD_HEIGHT = 0.28f; private const val PIECE_MOVE_DURATION_NANOS = 420_000_000f; private const val PIECE_MOVE_LIFT = 0.52f; private const val IMPACT_DURATION_NANOS = 620_000_000f }
}
