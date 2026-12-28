package com.warchess.reborn.render

import android.content.Context
import android.view.Surface
import android.view.SurfaceView
import com.google.android.filament.*
import com.google.android.filament.android.UiHelper
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import com.google.android.filament.utils.Utils
import java.nio.ByteBuffer

/**
 * Optional Filament renderer. The Compose board remains the fallback if the
 * device cannot initialize Filament or the optional GLB is absent.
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
    private var sunEntity: Int = 0

    private var uiHelper: UiHelper? = null
    private var materialProvider: UbershaderProvider? = null
    private var assetLoader: AssetLoader? = null
    private var resourceLoader: ResourceLoader? = null
    private var boardAsset: FilamentAsset? = null
    private var indirectLight: IndirectLight? = null

    fun initialize(surfaceView: SurfaceView): Boolean {
        return try {
            Utils.init()
            val e = Engine.create()
            engine = e
            renderer = e.createRenderer()
            scene = e.createScene()
            view = e.createView().apply {
                scene = this@FilamentRenderer.scene
                isPostProcessingEnabled = true
            }

            cameraEntity = EntityManager.get().create()
            camera = e.createCamera(cameraEntity).apply {
                setExposure(16f, 1f / 125f, 100f)
                setProjection(45.0, 16.0 / 9.0, 0.1, 100.0, Camera.Fov.VERTICAL)
                lookAt(0.0, 6.0, 8.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0)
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
            android.util.Log.e("FilamentRenderer", "Initialization failed", t)
            destroy()
            false
        }
    }

    private fun buildProceduralLighting() {
        val e = engine ?: return
        val s = scene ?: return

        sunEntity = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(1.0f, 0.96f, 0.88f)
            .intensity(100_000f)
            .direction(-0.5f, -1.0f, -0.3f)
            .castShadows(true)
            .build(e, sunEntity)
        s.addEntity(sunEntity)

        indirectLight = IndirectLight.Builder()
            .irradiance(3, FloatArray(27) { 0.15f })
            .build(e)
        s.indirectLight = indirectLight
    }

    private fun loadGltfIfAvailable(path: String) {
        val e = engine ?: return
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
            android.util.Log.i("FilamentRenderer", "Optional GLB unavailable: $path", t)
        }
    }

    fun renderFrame(frameTimeNanos: Long) {
        if (!isAvailable) return
        val e = engine ?: return
        val r = renderer ?: return
        val v = view ?: return
        val sc = swapChain ?: return

        resourceLoader?.asyncUpdateLoad()

        val time = frameTimeNanos / 1_000_000_000.0
        val cx = kotlin.math.cos(time * 0.15) * 8.0
        val cz = kotlin.math.sin(time * 0.15) * 8.0
        camera?.lookAt(cx, 6.0, cz, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0)
        v.camera = camera

        if (r.beginFrame(sc, frameTimeNanos)) {
            r.render(v)
            r.endFrame()
        }
    }

    fun destroy() {
        isAvailable = false
        uiHelper?.detach()
        uiHelper = null

        resourceLoader?.asyncCancelLoad()
        resourceLoader?.evictResourceData()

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
    }
}
