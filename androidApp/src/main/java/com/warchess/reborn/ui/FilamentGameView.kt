package com.warchess.reborn.ui

import android.view.Choreographer
import android.view.MotionEvent
import android.view.SurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.warchess.reborn.R
import com.warchess.reborn.render.CameraController
import com.warchess.reborn.render.FilamentRenderer
import com.warchess.reborn.engine.Piece
import com.warchess.reborn.game.BattleEvent

/** Lifecycle-aware Filament surface. Taps select squares; drags orbit and pinch zooms. */
@Composable
fun FilamentGameView(
    modifier: Modifier = Modifier,
    flipped: Boolean,
    board: List<Piece?>,
    selected: Int?,
    legalSquares: Set<Int>,
    lastMove: Pair<Int, Int>?,
    battleEvent: BattleEvent? = null,
    arenaId: String = "sky_sanctum",
    whiteFaction: String = "white_army",
    blackFaction: String = "dark_army",
    onSquareTap: (Int) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val controller = remember { CameraController() }
    val renderer = remember(context) { FilamentRenderer(context.applicationContext) }

    Box(modifier = modifier) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { viewContext ->
            SurfaceView(viewContext).apply {
                controller.setFlipped(flipped)
                setOnTouchListener { target, event ->
                    controller.onTouchEvent(event)
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            target.setTag(R.id.filament_touch_origin, floatArrayOf(event.x, event.y))
                        }
                        MotionEvent.ACTION_UP -> {
                            val origin = target.getTag(R.id.filament_touch_origin) as? FloatArray
                            if (origin != null &&
                                kotlin.math.abs(event.x - origin[0]) < 14f &&
                                kotlin.math.abs(event.y - origin[1]) < 14f
                            ) {
                                controller.screenToSquare(
                                    event.x, event.y, target.width, target.height
                                )?.let(onSquareTap)
                            }
                            target.setTag(R.id.filament_touch_origin, null)
                        }
                    }
                    true
                }
                renderer.setCameraController(controller)
                renderer.initialize(this)
                renderer.setArena(arenaId)
                renderer.updateBoard(board, whiteFaction, blackFaction, lastMove, battleEvent?.type?.name)
                renderer.updateHighlights(selected, legalSquares, lastMove, battleEvent?.sequence, battleEvent?.type?.name)
            }
        },
        update = {
            controller.setFlipped(flipped)
            renderer.setArena(arenaId)
            renderer.updateBoard(board, whiteFaction, blackFaction, lastMove, battleEvent?.type?.name)
            renderer.updateHighlights(selected, legalSquares, lastMove, battleEvent?.sequence, battleEvent?.type?.name)
        }
    )
    Row(
        modifier = Modifier.align(Alignment.TopStart)
            .padding(6.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xCC17120F))
            .padding(horizontal = 4.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        TextButton(onClick = controller::setCinematicView) {
            Text("سينمائي", color = Color(0xFFE8C77E), fontSize = 10.sp)
        }
        TextButton(onClick = controller::setTacticalView) {
            Text("تكتيكي", color = Color.White, fontSize = 10.sp)
        }
        TextButton(onClick = controller::rotateQuarterTurn) {
            Text("دوران 90°", color = Color.White, fontSize = 10.sp)
        }
        TextButton(onClick = controller::resetView) {
            Text("إعادة", color = Color(0xFFE8C77E), fontSize = 10.sp)
        }
    }
    }

    DisposableEffect(renderer, lifecycleOwner) {
        val choreographer = Choreographer.getInstance()
        var running = false
        lateinit var frameCallback: Choreographer.FrameCallback
        frameCallback = Choreographer.FrameCallback { frameTimeNanos ->
            if (running) {
                renderer.renderFrame(frameTimeNanos)
                choreographer.postFrameCallback(frameCallback)
            }
        }
        fun startRendering() {
            if (!running) {
                running = true
                choreographer.postFrameCallback(frameCallback)
            }
        }
        fun stopRendering() {
            if (running) {
                running = false
                choreographer.removeFrameCallback(frameCallback)
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> startRendering()
                Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_PAUSE -> stopRendering()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            startRendering()
        }
        onDispose {
            stopRendering()
            lifecycleOwner.lifecycle.removeObserver(observer)
            renderer.destroy()
        }
    }
}
