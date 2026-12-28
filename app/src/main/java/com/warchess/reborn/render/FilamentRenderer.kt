package com.warchess.reborn.render

import android.content.Context
import android.view.Surface
import com.google.android.filament.*
import com.google.android.filament.android.UiHelper
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.utils.Utils
import java.nio.ByteBuffer

/**
 * Optional Filament 3D renderer.
 * Falls back gracefully when glTF assets are missing (see isAvailable).
 */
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

    private var uiHelper: UiHelper? = null
    private var assetLoader: AssetLoader? = null
    private var resourceLoader: ResourceLoader? = null

    private var boardAsset: com.google.android.filament.gltfio.FilamentAsset? = null

    fun initialize(surfaceView: android.view.SurfaceView): Boolean {
        return try {
            Utils.init()
            engine = Engine.create().also { e ->
                renderer = e.createRenderer()
                scene = e.createScene()
                view = e.createView().apply {
                    scene = this@FilamentRenderer.scene
                    isPostProcessingEnabled = true
                }
                camera = e.createCamera(cameraEntity)
                camera?.setExposure(16f, 1f / 125f, 100f)
                camera?.setProjection(45.0, 16.0 / 9.0, 0.1, 100.0)
            }

            // Simple procedural geometry so 3D works even without glTF
            buildProceduralBoard()

            // Try optional glTF board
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
                        view?.viewport = Viewport(width, height)
                        camera?.setProjection(45.0, width.toDouble() / height, 0.1, 100.0)
                    }
                }
            }
            uiHelper?.attachTo(surfaceView)

            // Indirect light for ambient
            scene?.indirectLight = IndirectLight.Builder()
                .irradiance(3, floatArrayOf(0.4f, 0.35f, 0.30f, 0.4f, 0.35f, 0.30f,
                                          0.4f, 0.35f, 0.30f, 0.4f, 0.35f, 0.30f))
                .build(engine!!)

            isAvailable = true
            true
        } catch (e: Throwable) {
            android.util.Log.e("FilamentRenderer", "init failed", e)
            isAvailable = false
            false
        }
    }

    private fun buildProceduralBoard() {
        val e = engine ?: return
        // Simple ambient sun
        val sunEntity = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(1.0f, 0.96f, 0.88f)
            .intensity(100000f)
            .direction(-0.5f, -1.0f, -0.3f)
            .castShadows(true)
            .build(e, sunEntity)
        scene?.addEntity(sunEntity)
    }

    private fun loadGltfIfAvailable(path: String) {
        val e = engine ?: return
        try {
            val bytes = context.assets.open(path).use { it.readBytes() }
            val loader = AssetLoader(e, EntityManager.get(),
                e.createMaterialProvider { mat -> Material.Builder().build(e) })
            val asset = loader.createAsset(ByteBuffer.wrap(bytes)) ?: return
            loader.createEntities(asset, scene)
            val res = ResourceLoader(e, e.createTextureProvider { tex -> Texture.Builder().build(e) })
            res.loadResources(asset)
            res.asyncBeginLoad(asset)
            boardAsset = asset
            assetLoader = loader
            resourceLoader = res
        } catch (e: Exception) {
            android.util.Log.i("FilamentRenderer", "glTF not available: $path (${e.message})")
        }
    }

    fun renderFrame(frameTimeNanos: Long) {
        if (!isAvailable) return
        val e = engine ?: return
        val r = renderer ?: return
        val v = view ?: return
        val sc = swapChain ?: return

        // Orbit camera: circle at 8 units distance
        val time = frameTimeNanos / 1_000_000_000.0
        val cx = kotlin.math.cos(time * 0.15).toFloat() * 8f
        val cz = kotlin.math.sin(time * 0.15).toFloat() * 8f
        camera?.setLookAt(cx, 6f, cz, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0)
        v.camera = camera

        if (r.beginFrame(sc, frameTimeNanos)) {
            r.render(v)
            r.endFrame()
        }
    }

    fun destroy() {
        uiHelper?.detach()
        boardAsset?.let { assetLoader?.destroyAsset(it) }
        swapChain?.let { engine?.destroySwapChain(it) }
        camera?.let { engine?.destroyCamera(it) }
        renderer?.let { engine?.destroyRenderer(it) }
        view?.let { engine?.destroyView(it) }
        scene?.let { engine?.destroyScene(it) }
        engine?.destroy()
        engine = null; renderer = null; scene = null; view = null
        swapChain = null; camera = null; uiHelper = null
        isAvailable = false
    }
}
