package com.warchess.reborn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.warchess.reborn.ai.AIPersonality
import com.warchess.reborn.campaign.Mission
import com.warchess.reborn.engine.Color as PieceColor
import com.warchess.reborn.game.GameViewModel
import com.warchess.reborn.game.NetworkViewModel
import com.warchess.reborn.game.PuzzleViewModel
import com.warchess.reborn.puzzles.Puzzle
import com.warchess.reborn.sound.SoundManager
import com.warchess.reborn.ui.*
import com.warchess.reborn.ui.theme.WarChessTheme

sealed class Screen {
    object Menu : Screen()
    object Campaign : Screen()
    object PuzzleList : Screen()
    data class PuzzlePlay(val puzzle: Puzzle) : Screen()
    data class Game(val mission: Mission? = null) : Screen()
    object NetworkLobby : Screen()
    object NetworkGame : Screen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WarChessTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppRoot()
                }
            }
        }
    }
}

@Composable
fun AppRoot() {
    val gameVm: GameViewModel = viewModel()
    val puzzleVm: PuzzleViewModel = viewModel()
    val netVm: NetworkViewModel = viewModel()
    val appContext = LocalContext.current.applicationContext
    val sound = remember(appContext) { SoundManager(appContext) }
    DisposableEffect(Unit) { onDispose { sound.release() } }

    LaunchedEffect(Unit) {
        gameVm.sound = { event ->
            when (event) {
                "move" -> sound.move(); "capture" -> sound.capture()
                "check" -> sound.check(); "select" -> sound.select()
                "win" -> sound.win(); "lose" -> sound.lose()
            }
        }
        puzzleVm.sound = { event ->
            when (event) {
                "select" -> sound.select()
                "puzzleSolved" -> sound.puzzleSolved()
                "check" -> sound.check()
            }
        }
    }

    var screen by remember { mutableStateOf<Screen>(Screen.Menu) }

    BackHandler(enabled = screen !is Screen.Menu) {
        screen = when (screen) {
            is Screen.Game, is Screen.PuzzleList, Screen.Campaign, Screen.NetworkLobby -> Screen.Menu
            is Screen.PuzzlePlay -> Screen.PuzzleList
            Screen.NetworkGame -> { netVm.stopAll(); Screen.Menu }
            else -> Screen.Menu
        }
    }

    when (val s = screen) {
        Screen.Menu -> MainMenuScreen(
            onQuickMatch = {
                gameVm.newGame(true, AIPersonality.TACTICAL, 2, PieceColor.WHITE)
                screen = Screen.Game()
            },
            onCampaign = { screen = Screen.Campaign },
            onPuzzles = { screen = Screen.PuzzleList },
            onLan = { screen = Screen.NetworkLobby }
        )
        Screen.Campaign -> CampaignScreen(
            onSelect = { m ->
                val p = try { AIPersonality.valueOf(m.enemyPersonality) }
                catch (_: Exception) { AIPersonality.TACTICAL }
                gameVm.newGame(true, p, m.aiDepth, PieceColor.WHITE)
                screen = Screen.Game(m)
            },
            onBack = { screen = Screen.Menu }
        )
        is Screen.Game -> GameScreen(vm = gameVm, onExit = { screen = Screen.Menu })

        Screen.PuzzleList -> PuzzleListScreen(
            onSelect = { p ->
                puzzleVm.load(p)
                screen = Screen.PuzzlePlay(p)
            },
            onBack = { screen = Screen.Menu }
        )
        is Screen.PuzzlePlay -> PuzzlePlayScreen(
            vm = puzzleVm,
            onBack = { screen = Screen.PuzzleList }
        )

        Screen.NetworkLobby -> NetworkLobbyScreen(
            vm = netVm,
            onBack = { screen = Screen.Menu },
            onEnterGame = { screen = Screen.NetworkGame }
        )
        Screen.NetworkGame -> NetworkGameScreen(
            vm = netVm,
            onExit = { screen = Screen.Menu }
        )
    }
}
