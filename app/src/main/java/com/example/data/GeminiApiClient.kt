package com.example.data

import android.util.Log
import com.example.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class BoardRecognitionResult(
    val success: Boolean,
    val fen: String? = null,
    val orientation: String? = null,
    val confidence: String? = null,
    val errorMessage: String? = null
)

data class ChessMoveDetails(
    val notation: String,
    val reason: String,
    val evaluation: String
)

data class CheckmateFinderDetails(
    val checkmateExists: Boolean,
    val mateIn: Int?,
    val bestForcingLine: String
)

data class ChessAnalysisResult(
    val success: Boolean,
    val bestMove: String = "",
    val bestMoveFromSquare: String = "",
    val bestMoveToSquare: String = "",
    val moveType: String = "",
    val evaluation: String = "",
    val winningChance: String = "",
    val confidence: String = "",
    val reason: String = "",
    val top3Moves: List<ChessMoveDetails> = emptyList(),
    val checkmateFinder: CheckmateFinderDetails = CheckmateFinderDetails(false, null, "No forced checkmate found."),
    val blunderWarning: String? = null,
    val gameStage: String = "Middlegame",
    val errorMessage: String? = null
)

object GeminiApiClient {
    private const val TAG = "GeminiApiClient"
    private const val MODEL_NAME = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    /**
     * Identifies a chess position from an image (base64 encoded).
     * Returns a Chess FEN pieces pattern.
     */
    suspend fun analyzeBoardImage(base64Image: String): BoardRecognitionResult {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return BoardRecognitionResult(
                success = false,
                errorMessage = "API Key is missing! Please configure GEMINI_API_KEY in the Secrets panel."
            )
        }

        val prompt = """
            You are an expert Chess Board Vision system. Your goal is to detect a chessboard from the provided image and convert it into a Forsyth-Edwards Notation (FEN) format representing the current pieces on the board.

            Analyze:
            1. White and Black pieces (King, Queen, Rook, Bishop, Knight, Pawn).
            2. Board orientation (is White at the bottom, or is Black at the bottom).
            3. If the image is unclear, blurry, tilted, or pieces are not detected properly, flag success as false with an error message: "Board not clear. Please upload a clearer image or use manual setup."

            Return a STRICT JSON response inside the required format (application/json) containing:
            {
              "success": boolean,
              "fen": "pieces state ONLY, e.g., r3k2r/pp1b1ppp/1qn1pn2/1B1p4/1b1P4/1PN1PN2/P2B1PPP/R3K2R", // (only the 8 ranks of pieces separated by /, do NOT include active side, castling, etc.)
              "orientation": "white" or "black",
              "confidence": "low" or "medium" or "high",
              "errorMessage": "error description if success is false"
            }
        """.trimIndent()

        try {
            // Build Gemini request body
            val requestJson = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", prompt)
                            })
                            put(JSONObject().apply {
                                put("inlineData", JSONObject().apply {
                                    put("mimeType", "image/jpeg")
                                    put("data", base64Image)
                                })
                            })
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("responseMimeType", "application/json")
                    put("temperature", 0.1) // Low temperature for high accuracy/factual detection
                })
            }

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = requestJson.toString().toRequestBody(mediaType)

            val request = Request.Builder()
                .url("$BASE_URL?key=$apiKey")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val bodyStr = response.body?.string() ?: ""
                    Log.e(TAG, "API call failed with code ${response.code}: $bodyStr")
                    return BoardRecognitionResult(success = false, errorMessage = "API error ${response.code}: $bodyStr")
                }

                val bodyStr = response.body?.string() ?: return BoardRecognitionResult(success = false, errorMessage = "Empty API response")
                Log.d(TAG, "API Response: $bodyStr")

                val root = JSONObject(bodyStr)
                val candidates = root.optJSONArray("candidates")
                if (candidates == null || candidates.length() == 0) {
                    return BoardRecognitionResult(success = false, errorMessage = "No response generated by AI")
                }
                val contentText = candidates.getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")

                val jsonResponse = JSONObject(contentText)
                val success = jsonResponse.optBoolean("success", false)
                if (!success) {
                    val err = jsonResponse.optString("errorMessage", "Board not clear. Please upload a clearer image or use manual setup.")
                    return BoardRecognitionResult(success = false, errorMessage = err)
                }

                return BoardRecognitionResult(
                    success = true,
                    fen = jsonResponse.optString("fen"),
                    orientation = jsonResponse.optString("orientation", "white"),
                    confidence = jsonResponse.optString("confidence", "medium")
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception during board vision analysis", e)
            return BoardRecognitionResult(success = false, errorMessage = "Error: ${e.localizedMessage ?: "Unknown network error"}")
        }
    }

    /**
     * Chess engine analysis using free online Stockfish APIs (chess-api.com and stockfish.online as fallback).
     */
    suspend fun analyzeChessPosition(
        fen: String,
        sideToMove: String,
        explanationMode: String,
        engineStrength: String
    ): ChessAnalysisResult {
        // Depth mapping: Fast: 8, Balanced: 12, Deep: 16+
        val targetDepth = when (engineStrength.lowercase()) {
            "fast" -> 8
            "balanced" -> 12
            "deep" -> 16
            else -> 12
        }

        try {
            // 1. Try modern Chess-API (supports 3-variants/top 3 lines)
            val requestJson = JSONObject().apply {
                put("fen", fen)
                put("variants", 3)
                put("depth", targetDepth)
            }

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = requestJson.toString().toRequestBody(mediaType)

            val request = Request.Builder()
                .url("https://chess-api.com/v1")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyStr = response.body?.string() ?: ""
                    Log.d(TAG, "Chess-API Stockfish Response: $bodyStr")

                    val jsonResponse = JSONObject(bodyStr)
                    val bestMove = jsonResponse.optString("bestMove", "")
                    val textResult = jsonResponse.optString("text", "")

                    // Extract coordinates for start/end arrow
                    var fromSquare = ""
                    var toSquare = ""
                    if (bestMove.length >= 4) {
                        fromSquare = bestMove.substring(0, 2)
                        toSquare = bestMove.substring(2, 4)
                    }

                    // Parse evaluation and mate
                    val isMate = !jsonResponse.isNull("mate") || jsonResponse.optString("type") == "mate"
                    val mateVal = if (jsonResponse.isNull("mate")) null else jsonResponse.optInt("mate")
                    val evalVal = jsonResponse.optDouble("eval", 0.0)

                    val evaluationStr = if (isMate) {
                        val mateMoves = mateVal ?: 0
                        if (mateMoves > 0) "Mate in $mateMoves" else "Mate in ${-mateMoves}"
                    } else {
                        String.format("%.2f", evalVal)
                    }

                    val winningChanceStr = if (isMate) {
                        val mateMoves = mateVal ?: 0
                        if (mateMoves > 0) "White is winning" else "Black is winning"
                    } else {
                        if (evalVal > 1.0) "White is winning" else if (evalVal < -1.0) "Black is winning" else "Equal position"
                    }

                    // Parse top 3 moves (variants)
                    val top3List = mutableListOf<ChessMoveDetails>()
                    val variantsArray = jsonResponse.optJSONArray("variants")
                    if (variantsArray != null && variantsArray.length() > 0) {
                        for (i in 0 until minOf(variantsArray.length(), 3)) {
                            val vObj = variantsArray.getJSONObject(i)
                            val vBestMove = vObj.optString("bestMove", "")
                            val vIsMate = !vObj.isNull("mate") || vObj.optString("type") == "mate"
                            val vMateVal = if (vObj.isNull("mate")) null else vObj.optInt("mate")
                            val vEvalVal = vObj.optDouble("eval", 0.0)

                            val vEvalStr = if (vIsMate) {
                                val vMateMoves = vMateVal ?: 0
                                if (vMateMoves > 0) "Mate in $vMateMoves" else "Mate in ${-vMateMoves}"
                            } else {
                                String.format("%.2f", vEvalVal)
                            }

                            val vContinuationArray = vObj.optJSONArray("continuation")
                            val vContList = mutableListOf<String>()
                            if (vContinuationArray != null) {
                                for (j in 0 until vContinuationArray.length()) {
                                    vContList.add(vContinuationArray.getString(j))
                                }
                            }
                            val contText = vContList.joinToString(" ")

                            top3List.add(
                                ChessMoveDetails(
                                    notation = vBestMove,
                                    reason = if (contText.isNotEmpty()) "Continuation: $contText" else "Optimal line",
                                    evaluation = vEvalStr
                                )
                            )
                        }
                    } else {
                        // Fallback: use main continuation if variants array is empty
                        val mainContinuationArray = jsonResponse.optJSONArray("continuation")
                        val mainContList = mutableListOf<String>()
                        if (mainContinuationArray != null) {
                            for (j in 0 until mainContinuationArray.length()) {
                                mainContList.add(mainContinuationArray.getString(j))
                            }
                        }
                        top3List.add(
                            ChessMoveDetails(
                                notation = bestMove,
                                reason = "Continuation: " + mainContList.joinToString(" "),
                                evaluation = evaluationStr
                            )
                        )
                    }

                    // Build checkmate details
                    val checkmateDetails = CheckmateFinderDetails(
                        checkmateExists = isMate,
                        mateIn = mateVal,
                        bestForcingLine = if (isMate) {
                            val mainContinuationArray = jsonResponse.optJSONArray("continuation")
                            val mainContList = mutableListOf<String>()
                            if (mainContinuationArray != null) {
                                for (j in 0 until mainContinuationArray.length()) {
                                    mainContList.add(mainContinuationArray.getString(j))
                                }
                            }
                            mainContList.joinToString(" ")
                        } else {
                            "No forced checkmate found."
                        }
                    )

                    return ChessAnalysisResult(
                        success = true,
                        bestMove = bestMove,
                        bestMoveFromSquare = fromSquare,
                        bestMoveToSquare = toSquare,
                        moveType = "Engine Best Move",
                        evaluation = evaluationStr,
                        winningChance = winningChanceStr,
                        confidence = "High",
                        reason = textResult.ifEmpty { "Stockfish suggests $bestMove as the strongest candidate." },
                        top3Moves = top3List,
                        checkmateFinder = checkmateDetails,
                        blunderWarning = if (isMate && (mateVal ?: 0) < 0) "Warning: Opponent has forced checkmate! Defend carefully." else null,
                        gameStage = "Stockfish Depth $targetDepth"
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Primary Chess-API analysis failed, attempting stockfish.online fallback", e)
        }

        // 2. Fallback to Stockfish.online API
        try {
            val encodedFen = java.net.URLEncoder.encode(fen, "UTF-8")
            val fallbackUrl = "https://stockfish.online/api/s/v2.php?fen=$encodedFen&depth=$targetDepth"
            val fallbackRequest = Request.Builder().url(fallbackUrl).build()

            client.newCall(fallbackRequest).execute().use { fbResponse ->
                if (fbResponse.isSuccessful) {
                    val bodyStr = fbResponse.body?.string() ?: ""
                    Log.d(TAG, "Stockfish.online Fallback Response: $bodyStr")
                    val jsonResponse = JSONObject(bodyStr)

                    val bestmoveRaw = jsonResponse.optString("bestmove", "")
                    var bestMove = bestmoveRaw
                    if (bestmoveRaw.startsWith("bestmove ")) {
                        val parts = bestmoveRaw.split(" ")
                        if (parts.size > 1) {
                            bestMove = parts[1]
                        }
                    }

                    var fromSquare = ""
                    var toSquare = ""
                    if (bestMove.length >= 4) {
                        fromSquare = bestMove.substring(0, 2)
                        toSquare = bestMove.substring(2, 4)
                    }

                    val isMate = !jsonResponse.isNull("mate")
                    val mateVal = if (jsonResponse.isNull("mate")) null else jsonResponse.optInt("mate")
                    val evalVal = jsonResponse.optDouble("evaluation", 0.0)

                    val evaluationStr = if (isMate) {
                        val mateMoves = mateVal ?: 0
                        if (mateMoves > 0) "Mate in $mateMoves" else "Mate in ${-mateMoves}"
                    } else {
                        String.format("%.2f", evalVal)
                    }

                    val continuationStr = jsonResponse.optString("continuation", "")

                    val top3List = mutableListOf<ChessMoveDetails>()
                    top3List.add(
                        ChessMoveDetails(
                            notation = bestMove,
                            reason = "Continuation: $continuationStr",
                            evaluation = evaluationStr
                        )
                    )

                    val checkmateDetails = CheckmateFinderDetails(
                        checkmateExists = isMate,
                        mateIn = mateVal,
                        bestForcingLine = if (isMate) continuationStr else "No forced checkmate found."
                    )

                    return ChessAnalysisResult(
                        success = true,
                        bestMove = bestMove,
                        bestMoveFromSquare = fromSquare,
                        bestMoveToSquare = toSquare,
                        moveType = "Engine Best Move",
                        evaluation = evaluationStr,
                        winningChance = if (isMate) "Forced Mate" else if (evalVal > 1.0) "White advantage" else if (evalVal < -1.0) "Black advantage" else "Equal",
                        confidence = "High",
                        reason = "Stockfish suggests $bestMove. Continuation: $continuationStr",
                        top3Moves = top3List,
                        checkmateFinder = checkmateDetails,
                        blunderWarning = if (isMate && (mateVal ?: 0) < 0) "Warning: Opponent has forced checkmate!" else null,
                        gameStage = "Stockfish Depth $targetDepth"
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "All Stockfish engine APIs failed", e)
            return ChessAnalysisResult(
                success = false,
                errorMessage = "All chess engine APIs failed. Please check your internet connection."
            )
        }

        return ChessAnalysisResult(
            success = false,
            errorMessage = "Chess analysis returned an invalid response."
        )
    }
}
