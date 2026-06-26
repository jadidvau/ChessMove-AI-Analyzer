package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

sealed interface Screen {
    object Home : Screen
    object BoardSetup : Screen
    object AnalysisResult : Screen
    object History : Screen
    object Settings : Screen
    object About : Screen
}

class ChessViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "ChessViewModel"
    private val database = AppDatabase.getDatabase(application)
    private val dao = database.chessAnalysisDao()

    // Screen navigation
    private val _currentScreen = MutableStateFlow<Screen>(Screen.Home)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    // Settings state
    private val _isDarkMode = MutableStateFlow(true)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _explanationMode = MutableStateFlow("Simple") // "Simple" or "Advanced"
    val explanationMode: StateFlow<String> = _explanationMode.asStateFlow()

    private val _engineStrength = MutableStateFlow("Balanced") // "Fast" / "Balanced" / "Deep"
    val engineStrength: StateFlow<String> = _engineStrength.asStateFlow()

    private val _showTop3Moves = MutableStateFlow(true)
    val showTop3Moves: StateFlow<Boolean> = _showTop3Moves.asStateFlow()

    // Chess Board State (Map of coordinate "e4" to ChessPiece)
    private val _boardState = MutableStateFlow<Map<String, ChessPiece>>(
        ChessBoardState.parsePiecesFen(ChessBoardState.DEFAULT_FEN_PIECES)
    )
    val boardState: StateFlow<Map<String, ChessPiece>> = _boardState.asStateFlow()

    // Side to play (White or Black)
    private val _sideToMove = MutableStateFlow("White")
    val sideToMove: StateFlow<String> = _sideToMove.asStateFlow()

    // Castling rights
    private val _castleWhiteKingside = MutableStateFlow(true)
    val castleWhiteKingside: StateFlow<Boolean> = _castleWhiteKingside.asStateFlow()

    private val _castleWhiteQueenside = MutableStateFlow(true)
    val castleWhiteQueenside: StateFlow<Boolean> = _castleWhiteQueenside.asStateFlow()

    private val _castleBlackKingside = MutableStateFlow(true)
    val castleBlackKingside: StateFlow<Boolean> = _castleBlackKingside.asStateFlow()

    private val _castleBlackQueenside = MutableStateFlow(true)
    val castleBlackQueenside: StateFlow<Boolean> = _castleBlackQueenside.asStateFlow()

    // En Passant coordinate (e.g. "e3" or "-")
    private val _enPassant = MutableStateFlow("-")
    val enPassant: StateFlow<String> = _enPassant.asStateFlow()

    // Manual editor selected piece for placement
    // If null, click on square removes the piece or we are in "select mode"
    private val _editorSelectedPiece = MutableStateFlow<ChessPiece?>(null)
    val editorSelectedPiece: StateFlow<ChessPiece?> = _editorSelectedPiece.asStateFlow()

    // Image capture/upload preview state
    private val _capturedImageUri = MutableStateFlow<Uri?>(null)
    val capturedImageUri: StateFlow<Uri?> = _capturedImageUri.asStateFlow()

    private val _imageRotation = MutableStateFlow(0f)
    val imageRotation: StateFlow<Float> = _imageRotation.asStateFlow()

    private val _cropPercentage = MutableStateFlow(0f) // 0% to 50% margin
    val cropPercentage: StateFlow<Float> = _cropPercentage.asStateFlow()

    // Engine Loading & Result
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _analysisResult = MutableStateFlow<ChessAnalysisResult?>(null)
    val analysisResult: StateFlow<ChessAnalysisResult?> = _analysisResult.asStateFlow()

    private val _isRecognitionUncertain = MutableStateFlow(false)
    val isRecognitionUncertain: StateFlow<Boolean> = _isRecognitionUncertain.asStateFlow()

    // User notes custom text for current session
    private val _userNotes = MutableStateFlow("")
    val userNotes: StateFlow<String> = _userNotes.asStateFlow()

    // Flow of histories from Room
    val historyList: StateFlow<List<ChessAnalysisHistory>> = dao.getAllHistory()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
        _errorMessage.value = null
    }

    fun setDarkMode(enabled: Boolean) {
        _isDarkMode.value = enabled
    }

    fun setExplanationMode(mode: String) {
        _explanationMode.value = mode
    }

    fun setEngineStrength(strength: String) {
        _engineStrength.value = strength
    }

    fun setShowTop3Moves(show: Boolean) {
        _showTop3Moves.value = show
    }

    fun selectEditorPiece(piece: ChessPiece?) {
        _editorSelectedPiece.value = piece
    }

    fun toggleSideToMove() {
        _sideToMove.value = if (_sideToMove.value == "White") "Black" else "White"
    }

    fun setCastleWhiteKingside(enabled: Boolean) { _castleWhiteKingside.value = enabled }
    fun setCastleWhiteQueenside(enabled: Boolean) { _castleWhiteQueenside.value = enabled }
    fun setCastleBlackKingside(enabled: Boolean) { _castleBlackKingside.value = enabled }
    fun setCastleBlackQueenside(enabled: Boolean) { _castleBlackQueenside.value = enabled }
    fun setEnPassant(sq: String) { _enPassant.value = sq }

    fun clearBoard() {
        _boardState.value = emptyMap()
        _isRecognitionUncertain.value = false
    }

    fun resetBoard() {
        _boardState.value = ChessBoardState.parsePiecesFen(ChessBoardState.DEFAULT_FEN_PIECES)
        _sideToMove.value = "White"
        _castleWhiteKingside.value = true
        _castleWhiteQueenside.value = true
        _castleBlackKingside.value = true
        _castleBlackQueenside.value = true
        _enPassant.value = "-"
        _isRecognitionUncertain.value = false
    }

    fun onSquareClickedInEditor(coordinate: String) {
        val currentBoard = _boardState.value.toMutableMap()
        val activePiece = _editorSelectedPiece.value
        if (activePiece != null) {
            // Place piece
            currentBoard[coordinate] = activePiece
        } else {
            // Remove piece
            currentBoard.remove(coordinate)
        }
        _boardState.value = currentBoard
    }

    fun setImageUri(uri: Uri?) {
        _capturedImageUri.value = uri
        _imageRotation.value = 0f
        _cropPercentage.value = 0f
        _errorMessage.value = null
    }

    fun rotateImage() {
        _imageRotation.value = (_imageRotation.value + 90f) % 360f
    }

    fun setCropPercentage(percent: Float) {
        _cropPercentage.value = percent
    }

    fun setUserNotes(notes: String) {
        _userNotes.value = notes
    }

    /**
     * Call Gemini Vision API to detect chessboard squares and pieces from captured image
     */
    fun analyzeBoardPhoto(context: Context, onComplete: (Boolean) -> Unit) {
        val uri = _capturedImageUri.value
        if (uri == null) {
            _errorMessage.value = "Please upload or capture a photo first."
            onComplete(false)
            return
        }

        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch(Dispatchers.IO) {
            val base64 = uriToBase64(context, uri)
            if (base64 == null) {
                withContext(Dispatchers.Main) {
                    _errorMessage.value = "Failed to load image resource."
                    _isLoading.value = false
                    onComplete(false)
                }
                return@launch
            }

            val result = GeminiApiClient.analyzeBoardImage(base64)
            withContext(Dispatchers.Main) {
                _isLoading.value = false
                if (result.success && result.fen != null) {
                    _boardState.value = ChessBoardState.parsePiecesFen(result.fen)
                    _sideToMove.value = if (result.orientation?.lowercase() == "black") "Black" else "White"
                    _isRecognitionUncertain.value = (result.confidence?.lowercase() != "high")
                    _currentScreen.value = Screen.BoardSetup // Navigate to manual setup to verify/correct the board!
                    onComplete(true)
                } else {
                    _errorMessage.value = result.errorMessage ?: "Board not clear. Please upload a clearer image or use manual setup."
                    _isRecognitionUncertain.value = false
                    onComplete(false)
                }
            }
        }
    }

    /**
     * Run Engine Chess analysis on the current board configuration
     */
    fun analyzeBestMove(context: Context) {
        _isLoading.value = true
        _errorMessage.value = null
        _analysisResult.value = null

        viewModelScope.launch(Dispatchers.IO) {
            val board = _boardState.value
            val side = _sideToMove.value
            val cwK = _castleWhiteKingside.value
            val cwQ = _castleWhiteQueenside.value
            val cbK = _castleBlackKingside.value
            val cbQ = _castleBlackQueenside.value
            val ep = _enPassant.value
            val mode = _explanationMode.value
            val strength = _engineStrength.value

            // Generate full FEN string
            val fullFen = ChessBoardState.generateFullFen(
                board, side, cwK, cwQ, cbK, cbQ, ep
            )

            val result = GeminiApiClient.analyzeChessPosition(fullFen, side, mode, strength)
            withContext(Dispatchers.Main) {
                _isLoading.value = false
                if (result.success) {
                    _analysisResult.value = result
                    _userNotes.value = "" // Reset session notes
                    
                    // Save to Room Database History!
                    saveAnalysisToHistory(fullFen, result)
                    _currentScreen.value = Screen.AnalysisResult
                } else {
                    _errorMessage.value = result.errorMessage ?: "Failed to perform chess analysis."
                }
            }
        }
    }

    private suspend fun saveAnalysisToHistory(fullFen: String, result: ChessAnalysisResult) {
        // Serialize top 3 moves to json for simple storage
        val top3Array = JSONArray()
        result.top3Moves.forEach {
            val obj = JSONObject()
            obj.put("notation", it.notation)
            obj.put("reason", it.reason)
            obj.put("evaluation", it.evaluation)
            top3Array.put(obj)
        }

        val historyEntity = ChessAnalysisHistory(
            fen = fullFen,
            imageUri = _capturedImageUri.value?.toString(),
            bestMove = result.bestMove,
            moveType = result.moveType,
            evaluation = result.evaluation,
            confidence = result.confidence,
            reason = result.reason,
            top3MovesJson = top3Array.toString(),
            side = _sideToMove.value,
            explanationMode = _explanationMode.value
        )
        dao.insertHistory(historyEntity)
    }

    fun deleteHistoryItem(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteHistoryById(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.clearAllHistory()
        }
    }

    fun updateHistoryNotes(id: Int, notes: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.updateNotes(id, notes)
        }
    }

    /**
     * Restores a previously saved history record back into current active state
     */
    fun restoreHistoryToActive(history: ChessAnalysisHistory) {
        try {
            // FEN contains: pieces active_color castling en_passant halfmove fullmove
            val parts = history.fen.split(" ")
            if (parts.isNotEmpty()) {
                _boardState.value = ChessBoardState.parsePiecesFen(parts[0])
            }
            if (parts.size > 1) {
                _sideToMove.value = if (parts[1].lowercase() == "w") "White" else "Black"
            }
            if (parts.size > 2) {
                val castle = parts[2]
                _castleWhiteKingside.value = castle.contains("K")
                _castleWhiteQueenside.value = castle.contains("Q")
                _castleBlackKingside.value = castle.contains("k")
                _castleBlackQueenside.value = castle.contains("q")
            }
            if (parts.size > 3) {
                _enPassant.value = parts[3]
            }

            _capturedImageUri.value = history.imageUri?.let { Uri.parse(it) }

            // Restore result structure
            val top3List = mutableListOf<ChessMoveDetails>()
            if (history.top3MovesJson.isNotEmpty()) {
                try {
                    val arr = JSONArray(history.top3MovesJson)
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        top3List.add(
                            ChessMoveDetails(
                                notation = obj.optString("notation"),
                                reason = obj.optString("reason"),
                                evaluation = obj.optString("evaluation")
                            )
                        )
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            // Simple coordinate extraction from reason or guess based on FEN for arrow
            // Let's analyze if there's a standard format like Nf3.
            // Actually we can parse coordinates or leave them empty if not explicitly saved.
            // Let's see if we can guess start & end square or parsing standard notation in the view.
            
            _analysisResult.value = ChessAnalysisResult(
                success = true,
                bestMove = history.bestMove,
                moveType = history.moveType,
                evaluation = history.evaluation,
                confidence = history.confidence,
                reason = history.reason,
                top3Moves = top3List,
                checkmateFinder = CheckmateFinderDetails(
                    checkmateExists = history.evaluation.lowercase().contains("mate"),
                    mateIn = null,
                    bestForcingLine = if (history.evaluation.lowercase().contains("mate")) "Checkmate sequence identified." else "No forced checkmate found."
                ),
                gameStage = "Middlegame"
            )

            _userNotes.value = history.notes
            _currentScreen.value = Screen.AnalysisResult
        } catch (e: Exception) {
            Log.e(TAG, "Error restoring history", e)
        }
    }

    // Helper to convert Image Uri to scaled Base64 string for Gemini payload
    private fun uriToBase64(context: Context, uri: Uri): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()
            if (bitmap == null) return null

            // Scale down to max 800px to maintain highly responsive transfers and stay well under token boundaries
            val maxDim = 800
            val scaledBitmap = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                val ratio = bitmap.width.toFloat() / bitmap.height.toFloat()
                val (w, h) = if (ratio > 1) {
                    maxDim to (maxDim / ratio).toInt()
                } else {
                    ((maxDim * ratio).toInt()) to maxDim
                }
                Bitmap.createScaledBitmap(bitmap, w, h, true)
            } else {
                bitmap
            }

            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
            val bytes = outputStream.toByteArray()
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to encode uri to base64", e)
            null
        }
    }

    /**
     * Create a file in temporary cache directory to receive camera captured fullsize picture
     */
    fun createTempImageFile(context: Context): Uri? {
        return try {
            val cacheDir = context.cacheDir
            val tempFile = File.createTempFile("captured_chess_board", ".jpg", cacheDir)
            val authority = "${context.packageName}.fileprovider"
            androidx.core.content.FileProvider.getUriForFile(context, authority, tempFile)
        } catch (e: Exception) {
            Log.e(TAG, "Error creating temp file", e)
            null
        }
    }
}
