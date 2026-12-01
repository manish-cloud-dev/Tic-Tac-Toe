package com.example.kidtactoe

import android.app.Activity
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

// Kid-Friendly High-Contrast Palette
private val CreamBackground = Color(0xFFFFF9E6)
private val SkyBluePrimary = Color(0xFF29B6F6)
private val CoralRedX = Color(0xFFFF5252)
private val SunnyYellowO = Color(0xFFFFB300)
private val MintWinHighlight = Color(0xFF69F0AE)
private val TileSurface = Color(0xFFFFFFFF)
private val NavyText = Color(0xFF1A237E)

@Composable
fun TicTacToeScreen(
    viewModel: GameViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val context = LocalContext.current
    var showQuitDialog by remember { mutableStateOf(false) }

    // Trigger Android CONFIRM haptic pulse when a player wins
    LaunchedEffect(uiState.status) {
        if (uiState.status == GameStatus.WIN) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        }
    }

    Scaffold(
        containerColor = CreamBackground,
        topBar = {
            KidTopBar(
                gameMode = uiState.gameMode,
                isMuted = uiState.isMuted,
                onToggleMode = { viewModel.toggleGameMode() },
                onToggleMute = { viewModel.toggleMute() },
                onQuitClick = { showQuitDialog = true }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            ScoreBoardCard(
                scoreX = uiState.scoreX,
                scoreO = uiState.scoreO,
                draws = uiState.draws,
                gameMode = uiState.gameMode,
                onResetScores = { viewModel.resetAll() }
            )

            StatusBanner(uiState = uiState)

            GameBoardGrid(
                board = uiState.board,
                winningLine = uiState.winningLine,
                isBoardEnabled = uiState.status == GameStatus.IN_PROGRESS && !uiState.isBotThinking,
                onTileClick = { index ->
                    when (viewModel.onTileTapped(index)) {
                        MoveResult.PLACED -> {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        MoveResult.OCCUPIED -> {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        MoveResult.IGNORED -> Unit
                    }
                }
            )

            BottomActionControls(
                status = uiState.status,
                onRestartClick = { viewModel.restartRound() },
                onStopClick = { viewModel.stopGame() },
                onQuitClick = { showQuitDialog = true }
            )
        }
    }

    if (showQuitDialog) {
        AlertDialog(
            onDismissRequest = { showQuitDialog = false },
            containerColor = Color.White,
            title = {
                Text(
                    text = "Quit Game?",
                    fontWeight = FontWeight.ExtraBold,
                    color = NavyText
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to close KidTacToe?",
                    fontSize = 16.sp,
                    color = NavyText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showQuitDialog = false
                        (context as? Activity)?.finish()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralRedX)
                ) {
                    Text("Yes, Quit", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showQuitDialog = false }) {
                    Text("Keep Playing", fontWeight = FontWeight.Bold, color = NavyText)
                }
            }
        )
    }
}
@Composable
private fun KidTopBar(
    gameMode: GameMode,
    isMuted: Boolean,
    onToggleMode: () -> Unit,
    onToggleMute: () -> Unit,
    onQuitClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        FilledTonalButton(
            onClick = onToggleMode,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = SkyBluePrimary.copy(alpha = 0.2f),
                contentColor = NavyText
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = if (gameMode == GameMode.SINGLE_PLAYER) Icons.Default.SmartToy else Icons.Default.People,
                contentDescription = "Switch Game Mode",
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (gameMode == GameMode.SINGLE_PLAYER) "1P vs Bot" else "2 Players",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Large accessible Mute/Unmute toggle button for parents
            FilledIconButton(
                onClick = onToggleMute,
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = if (isMuted) CoralRedX.copy(alpha = 0.2f) else MintWinHighlight.copy(alpha = 0.45f),
                    contentColor = NavyText
                )
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted) "Unmute Sound" else "Mute Sound",
                    modifier = Modifier.size(28.dp)
                )
            }

            // Quit App button
            FilledIconButton(
                onClick = onQuitClick,
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = CoralRedX.copy(alpha = 0.15f),
                    contentColor = CoralRedX
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = "Quit App",
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun ScoreBoardCard(
    scoreX: Int,
    scoreO: Int,
    draws: Int,
    gameMode: GameMode,
    onResetScores: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScoreBadge(label = "Player X", score = scoreX, color = CoralRedX)
            ScoreBadge(label = "Ties", score = draws, color = SkyBluePrimary)
            ScoreBadge(
                label = if (gameMode == GameMode.SINGLE_PLAYER) "Bot O" else "Player O",
                score = scoreO,
                color = SunnyYellowO
            )
            IconButton(onClick = onResetScores) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reset All Scores",
                    tint = NavyText.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
private fun ScoreBadge(label: String, score: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = NavyText.copy(alpha = 0.7f)
        )
        Text(
            text = score.toString(),
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            color = color
        )
    }
}

@Composable
private fun StatusBanner(uiState: GameUiState) {
    val message = when (uiState.status) {
        GameStatus.WIN -> {
            if (uiState.winner == Player.X) "🎉 Player X Wins!"
            else if (uiState.gameMode == GameMode.SINGLE_PLAYER) "🤖 Friendly Bot Wins!"
            else "🎉 Player O Wins!"
        }
        GameStatus.DRAW -> "🤝 It's a Tie Game!"
        GameStatus.STOPPED -> "⏸️ Game Stopped"
        GameStatus.IN_PROGRESS -> {
            if (uiState.isBotThinking) "🤖 Bot is thinking..."
            else if (uiState.currentTurn == Player.X) "Your Turn: X"
            else if (uiState.gameMode == GameMode.SINGLE_PLAYER) "Bot's Turn: O"
            else "Player O's Turn"
        }
    }

    Text(
        text = message,
        fontSize = 26.sp,
        fontWeight = FontWeight.ExtraBold,
        color = NavyText,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun GameBoardGrid(
    board: List<Player?>,
    winningLine: List<Int>,
    isBoardEnabled: Boolean,
    onTileClick: (Int) -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "winPulse")
    val winPulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "winScale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(SkyBluePrimary.copy(alpha = 0.25f), RoundedCornerShape(28.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        for (row in 0 until 3) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (col in 0 until 3) {
                    val index = row * 3 + col
                    val isWinningTile = index in winningLine
                    GameTile(
                        player = board[index],
                        isWinningTile = isWinningTile,
                        winPulseScale = if (isWinningTile) winPulseScale else 1.0f,
                        enabled = isBoardEnabled,
                        onClick = { onTileClick(index) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun GameTile(
    player: Player?,
    isWinningTile: Boolean,
    winPulseScale: Float,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pieceScale by animateFloatAsState(
        targetValue = if (player != null) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "pieceBounce"
    )

    val tileColor by animateColorAsState(
        targetValue = if (isWinningTile) MintWinHighlight else TileSurface,
        animationSpec = tween(durationMillis = 300),
        label = "tileWinColor"
    )

    Surface(
        modifier = modifier
            .scale(winPulseScale)
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(20.dp),
        color = tileColor,
        border = BorderStroke(
            width = if (isWinningTile) 4.dp else 2.dp,
            color = if (isWinningTile) NavyText else SkyBluePrimary.copy(alpha = 0.4f)
        ),
        shadowElevation = 4.dp
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp)
        ) {
            if (player != null) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(pieceScale)
                ) {
                    val strokeWidth = size.minDimension * 0.22f
                    if (player == Player.X) {
                        // Thick Chunky Coral X
                        drawLine(
                            color = CoralRedX,
                            start = Offset(size.width * 0.15f, size.height * 0.15f),
                            end = Offset(size.width * 0.85f, size.height * 0.85f),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = CoralRedX,
                            start = Offset(size.width * 0.85f, size.height * 0.15f),
                            end = Offset(size.width * 0.15f, size.height * 0.85f),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round)
} else {
// Thick Sunny Yellow Circle
drawCircle(
color = SunnyYellowO,
radius = (size.minDimension - strokeWidth) / 2.2f,
style = Stroke(width = strokeWidth)
)
}
}
}
}
}
}
@Composable
private fun BottomActionControls(
status: GameStatus,
onRestartClick: () -> Unit,
onStopClick: () -> Unit,
onQuitClick: () -> Unit
) {
Row(
modifier = Modifier
.fillMaxWidth()
.navigationBarsPadding(),
horizontalArrangement = Arrangement.spacedBy(12.dp),
verticalAlignment = Alignment.CenterVertically
) {
// Big Play Again / Restart Button
Button(
onClick = onRestartClick,
modifier = Modifier
.weight(1.4f)
.height(62.dp),
shape = RoundedCornerShape(20.dp),
colors = ButtonDefaults.buttonColors(
containerColor = SkyBluePrimary,
contentColor = Color.White
)
) {
Icon(
imageVector = Icons.Default.Refresh,
contentDescription = null,
modifier = Modifier.size(28.dp)
)
Spacer(modifier = Modifier.width(8.dp))
Text(
text = if (status == GameStatus.STOPPED) "Start Game" else "Play Again",
fontSize = 19.sp,
fontWeight = FontWeight.ExtraBold
)
}
// Stop Round Button
OutlinedButton(
onClick = onStopClick,
enabled = status == GameStatus.IN_PROGRESS,
modifier = Modifier
.weight(1f)
.height(62.dp),
shape = RoundedCornerShape(20.dp),
border = BorderStroke(2.dp, CoralRedX),
colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralRedX)
) {
Icon(
imageVector = Icons.Default.PauseCircle,
contentDescription = null,
modifier = Modifier.size(24.dp)
)
Spacer(modifier = Modifier.width(6.dp))
Text(
text = "Stop",
fontSize = 17.sp,
fontWeight = FontWeight.Bold
)
}
}
}
