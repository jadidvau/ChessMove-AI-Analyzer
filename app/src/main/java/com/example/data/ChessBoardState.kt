package com.example.data

/**
 * Represents the 8x8 state of a chessboard, with functions to convert to and from FEN.
 */
data class ChessPiece(
    val type: Char, // 'P', 'N', 'B', 'R', 'Q', 'K'
    val isWhite: Boolean
) {
    fun toChar(): Char {
        return if (isWhite) type.uppercaseChar() else type.lowercaseChar()
    }

    companion object {
        fun fromChar(char: Char): ChessPiece {
            return ChessPiece(
                type = char.uppercaseChar(),
                isWhite = char.isUpperCase()
            )
        }
    }
}

class ChessBoardState {
    companion object {
        const val DEFAULT_FEN_PIECES = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR"
        const val DEFAULT_FEN_FULL = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
        const val EMPTY_FEN_PIECES = "8/8/8/8/8/8/8/8"

        // List of all square coordinates ordered from a8 to h1 (row by row, standard reading order)
        val squaresA8toH1: List<String> by lazy {
            val list = mutableListOf<String>()
            for (rank in 8 downTo 1) {
                for (file in 'a'..'h') {
                    list.add("$file$rank")
                }
            }
            list
        }

        /**
         * Parses only the pieces section of a FEN string (e.g. "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR")
         * into a Map of square coordinate to ChessPiece.
         */
        fun parsePiecesFen(fenPieces: String): Map<String, ChessPiece> {
            val board = mutableMapOf<String, ChessPiece>()
            val rows = fenPieces.split("/")
            if (rows.size < 8) return board

            for (rankIndex in 0 until 8) {
                val rankNum = 8 - rankIndex
                val row = rows[rankIndex]
                var fileChar = 'a'
                var i = 0
                while (i < row.length) {
                    val char = row[i]
                    if (char.isDigit()) {
                        val emptySquares = char.toString().toInt()
                        fileChar += emptySquares
                    } else {
                        val piece = ChessPiece.fromChar(char)
                        board["$fileChar$rankNum"] = piece
                        fileChar++
                    }
                    i++
                }
            }
            return board
        }

        /**
         * Converts a Map of square coordinates to ChessPiece back into a pieces-only FEN string.
         */
        fun generatePiecesFen(board: Map<String, ChessPiece>): String {
            val sb = StringBuilder()
            for (rank in 8 downTo 1) {
                var emptyCount = 0
                for (file in 'a'..'h') {
                    val piece = board["$file$rank"]
                    if (piece == null) {
                        emptyCount++
                    } else {
                        if (emptyCount > 0) {
                            sb.append(emptyCount)
                            emptyCount = 0
                        }
                        sb.append(piece.toChar())
                    }
                }
                if (emptyCount > 0) {
                    sb.append(emptyCount)
                }
                if (rank > 1) {
                    sb.append("/")
                }
            }
            return sb.toString()
        }

        /**
         * Generates the complete FEN string.
         */
        fun generateFullFen(
            board: Map<String, ChessPiece>,
            sideToMove: String, // "White" or "Black"
            castleWhiteKingside: Boolean = true,
            castleWhiteQueenside: Boolean = true,
            castleBlackKingside: Boolean = true,
            castleBlackQueenside: Boolean = true,
            enPassantSquare: String = "-"
        ): String {
            val piecesFen = generatePiecesFen(board)
            val turn = if (sideToMove.lowercase() == "white") "w" else "b"

            val castleSb = StringBuilder()
            if (castleWhiteKingside) castleSb.append("K")
            if (castleWhiteQueenside) castleSb.append("Q")
            if (castleBlackKingside) castleSb.append("k")
            if (castleBlackQueenside) castleSb.append("q")
            val castle = if (castleSb.isEmpty()) "-" else castleSb.toString()

            val ep = if (enPassantSquare.isEmpty()) "-" else enPassantSquare

            return "$piecesFen $turn $castle $ep 0 1"
        }
    }
}
