package com.example.kidtactoe

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class Player { X, O }

enum class GameStatus {
    IN_PROGRESS,
    WIN,
    DRAW,
    STOPPED
}

enum class GameMode {
    SINGLE_PLAYER,
    TWO_PLAYER
}

enum class MoveResult {
    PLACED,
    OCCUPIED,
    IGNORED
}

data class GameUiState(
    val board: List<Player?> = List(9) { null },
    val currentTurn: Player = Player.X,
    val status: GameStatus = GameStatus.IN_PROGRESS,
    val winner: Player? = null,
    val winningLine: List<Int> = emptyList(),
    val scoreX: Int = 0,
    val scoreO: Int = 0,
    val draws: Int = 0,
    val gameMode: GameMode = GameMode.SINGLE_PLAYER,
    val isMuted: Boolean = false,
    val isBotThinking: Boolean = false
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val soundManager = SoundManager(application.applicationContext)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var botJob: Job? = null

    private val winningCombinations = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8), // Rows
        listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8), // Columns
        listOf(0, 4, 8), listOf(2, 4, 6)                    // Diagonals
    )

    fun onTileTapped(index: Int): MoveResult {
        val state = _uiState.value
        if (state.status != GameStatus.IN_PROGRESS || state.isBotThinking) {
            return MoveResult.IGNORED
        }
        if (state.board[index] != null) {
            soundManager.play(GameSound.BONK)
            return MoveResult.OCCUPIED
        }

        applyMove(index, state.currentTurn)
        return MoveResult.PLACED
    }

    private fun applyMove(index: Int, player: Player) {
        val currentBoard = _uiState.value.board.toMutableList()
        currentBoard[index] = player
        soundManager.play(GameSound.POP)

        val winLine = findWinningLine(currentBoard, player)
        if (winLine != null) {
            soundManager.play(GameSound.WIN_CHIME)
            _uiState.update { state ->
                state.copy(
                    board = currentBoard,
                    status = GameStatus.WIN,
                    winner = player,
                    winningLine = winLine,
                    scoreX = if (player == Player.X) state.scoreX + 1 else state.scoreX,
                    scoreO = if (player == Player.O) state.scoreO + 1 else state.scoreO,
                    isBotThinking = false
                )
            }
            return
        }

        if (currentBoard.none { it == null }) {
            soundManager.play(GameSound.DRAW_SOUND)
            _uiState.update { state ->
                state.copy(
                    board = currentBoard,
                    status = GameStatus.DRAW,
                    draws = state.draws + 1,
                    isBotThinking = false
                )
            }
            return
        }

        val nextTurn = if (player == Player.X) Player.O else Player.X
        val shouldBotMove = _uiState.value.gameMode == GameMode.SINGLE_PLAYER && nextTurn == Player.O

        _uiState.update { state ->
            state.copy(
                board = currentBoard,
                currentTurn = nextTurn,
                isBotThinking = shouldBotMove
            )
        }

        if (shouldBotMove) {
            triggerFriendlyBotMove()
        }
    }

    /**
     * Kid-friendly AI: 70% playful random valid moves, 30% smart block/win moves.
     */
    private fun triggerFriendlyBotMove() {
        botJob?.cancel()
        botJob = viewModelScope.launch {
            delay(500L) // Natural pause so kids can see their move first
            val board = _uiState.value.board
            if (_uiState.value.status != GameStatus.IN_PROGRESS) return@launch

            val emptyIndices = board.mapIndexedNotNull { idx, cell -> if (cell == null) idx else null }
            if (emptyIndices.isEmpty()) return@launch

            val chosenMove = if (Random.nextFloat() < 0.30f) {
                findSmartMove(board) ?: emptyIndices.random()
            } else {
                emptyIndices.random()
            }

            applyMove(chosenMove, Player.O)
        }
    }

    private fun findSmartMove(board: List<Player?>): Int? {
        // 1. Check if Bot (O) can win in 1 move
        for (combo in winningCombinations) {
            val values = combo.map { board[it] }
            if (values.count { it == Player.O } == 2 && values.count { it == null } == 1) {
                return combo[values.indexOf(null)]
            }
        }
        // 2. Otherwise block Player (X) if they are 1 move away from winning
        for (combo in winningCombinations) {
            val values = combo.map { board[it] }
            if (values.count { it == Player.X } == 2 && values.count { it == null } == 1) {
                return combo[values.indexOf(null)]
            }
        }
        return null
    }

    private fun findWinningLine(board: List<Player?>, player: Player): List<Int>? {
        return winningCombinations.firstOrNull { combo ->
            combo.all { index -> board[index] == player }
        }
    }

    fun toggleGameMode() {
        botJob?.cancel()
        soundManager.play(GameSound.RESET_WHOOSH)
        _uiState.update { state ->
            val newMode = if (state.gameMode == GameMode.SINGLE_PLAYER) {
                GameMode.TWO_PLAYER
            } else {
                GameMode.SINGLE_PLAYER
            }
            GameUiState(
                gameMode = newMode,
                isMuted = state.isMuted
            )
        }
    }

    fun toggleMute() {
        _uiState.update { state ->
            val nextMute = !state.isMuted
            soundManager.isMuted = nextMute
            state.copy(isMuted = nextMute)
        }
    }

    /** Starts a fresh round while keeping the current scoreboard and mode. */
    fun restartRound() {
        botJob?.cancel()
        soundManager.play(GameSound.RESET_WHOOSH)
        _uiState.update { state ->
            state.copy(
                board = List(9) { null },
                currentTurn = Player.X,
                status = GameStatus.IN_PROGRESS,
                winner = null,
                winningLine = emptyList(),
                isBotThinking = false
            )
        }
    }

    /** Stops the current active game session and clears the board. */
    fun stopGame() {
        botJob?.cancel()
        soundManager.play(GameSound.RESET_WHOOSH)
        _uiState.update { state ->
            state.copy(
                board = List(9) { null },
                currentTurn = Player.X,
                status = GameStatus.STOPPED,
                winner = null,
                winningLine = emptyList(),
                isBotThinking = false
            )
        }
    }

    /** Full reset of scores and board. */
    fun resetAll() {
        botJob?.cancel()
        soundManager.play(GameSound.RESET_WHOOSH)
        _uiState.update { state ->
            GameUiState(
                gameMode = state.gameMode,
                isMuted = state.isMuted
            )
        }
    }

    override fun onCleared() {
        botJob?.cancel()
        soundManager.release()
        super.onCleared()
    }
}
