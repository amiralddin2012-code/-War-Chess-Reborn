package com.warchess.reborn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import android.app.Activity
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
    object NewGameSetup : Screen()
    object Campaign : Screen()
    object PuzzleList : Screen()
    data class PuzzlePlay(val puzzle: Puzzle) : Screen()
    data class Game(val mission: Mission? = null) : Screen()
    object Options : Screen()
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
    val currentContext = LocalContext.current
    val appContext = currentContext.applicationContext
    val sound = remember(appContext) { SoundManager(appContext) }
    DisposableEffect(Unit) { onDispose { sound.release() } }

    LaunchedEffect(Unit) {
        gameVm.sound = { event ->
            when (event) {
                "move" -> sound.move(); "capture" -> sound.capture()
                "check" -> sound.check(); "select" -> sound.select()
                "win" -> sound.win(); "lose" -> sound.lose()
                "promotion" -> sound.promotion()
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
    var infoDialog by remember { mutableStateOf<String?>(null) }
    var soundEnabled by remember { mutableStateOf(true) }
    var soundVolume by remember { mutableFloatStateOf(0.75f) }

    LaunchedEffect(soundEnabled, soundVolume) {
        sound.setVolume(if (soundEnabled) soundVolume else 0f)
    }

    BackHandler(enabled = screen !is Screen.Menu) {
        screen = when (screen) {
            is Screen.Game, is Screen.PuzzleList, Screen.NewGameSetup, Screen.Campaign, Screen.Options, Screen.NetworkLobby -> Screen.Menu
            is Screen.PuzzlePlay -> Screen.PuzzleList
            Screen.NetworkGame -> { netVm.stopAll(); Screen.Menu }
            else -> Screen.Menu
        }
    }

    when (val s = screen) {
        Screen.Menu -> MainMenuScreen(
            onQuickPlay = {
                gameVm.newGame(
                    vsAI = true,
                    personality = AIPersonality.TACTICAL,
                    depth = 3,
                    playerColor = PieceColor.WHITE
                )
                screen = Screen.Game()
            },
            onNewGame = { screen = Screen.NewGameSetup },
            onLoadGame = { infoDialog = "Load Game is listed in the original menu. Persistent save-slot support is not implemented yet; it will be added with the save/load reconstruction." },
            onNetworkGame = { screen = Screen.NetworkLobby },
            onOptions = { screen = Screen.Options },
            onHelp = { infoDialog = "War Chess help: select one of your pieces, then choose a highlighted legal destination. Captures will use the original attack/death presentation." },
            onCredits = { infoDialog = "Original game: Super Empire Interactive. Reborn is an independent reconstruction and does not include proprietary original assets." },
            onExit = { (currentContext as? Activity)?.finish() }
        )
        Screen.NewGameSetup -> NewGameSetupScreen(
            onStart = { mode, color, difficulty ->
                val vsAI = mode == OriginalGameMode.WHITE_VS_COMPUTER ||
                    mode == OriginalGameMode.BLACK_VS_COMPUTER ||
                    mode == OriginalGameMode.AUTO_BATTLE
                gameVm.newGame(
                    vsAI = vsAI,
                    personality = AIPersonality.TACTICAL,
                    depth = ((difficulty + 1) / 2).coerceIn(1, 5),
                    playerColor = color,
                    autoBattle = mode == OriginalGameMode.AUTO_BATTLE
                )
                screen = Screen.Game()
            },
            onBack = { screen = Screen.Menu }
        )
        Screen.Options -> OptionsScreen(
            soundEnabled = soundEnabled,
            soundVolume = soundVolume,
            onSoundEnabledChange = { soundEnabled = it },
            onSoundVolumeChange = { soundVolume = it },
            onBack = { screen = Screen.Menu }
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

    infoDialog?.let { message ->
        AlertDialog(
            onDismissRequest = { infoDialog = null },
            title = { Text("War Chess") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { infoDialog = null }) { Text("OK") } }
        )
    }
}
