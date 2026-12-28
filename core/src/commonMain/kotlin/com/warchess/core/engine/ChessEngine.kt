package com.warchess.reborn.engine

class ChessEngine {

    private val board = Array<Piece?>(64) { null }
    private val history = mutableListOf<UndoInfo>()

    var turn: Color = Color.WHITE; private set
    private var castlingRights: Int = 0b1111
    private var enPassantSquare: Int = -1
    private var halfMoveClock: Int = 0
    private var fullMoveNumber: Int = 1

    init { setupInitialPosition() }

    private fun setupInitialPosition() {
        board.fill(null)
        val back = listOf(
            PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
            PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
        )
        for (f in 0..7) {
            board[f] = Piece(back[f], Color.WHITE, f)
            board[8 + f] = Piece(PieceType.PAWN, Color.WHITE, 8 + f)
            board[48 + f] = Piece(PieceType.PAWN, Color.BLACK, 48 + f)
            board[56 + f] = Piece(back[f], Color.BLACK, 56 + f)
        }
        turn = Color.WHITE
        castlingRights = 0b1111
        enPassantSquare = -1
        halfMoveClock = 0
        fullMoveNumber = 1
        history.clear()
    }

    fun reset() = setupInitialPosition()

    fun loadFromFen(fen: String): Boolean {
        val parts = fen.trim().split(Regex("\\s+"))
        if (parts.size != 4 && parts.size != 6) return false

        val parsedBoard = arrayOfNulls<Piece>(64)
        val rows = parts[0].split("/")
        if (rows.size != 8) return false

        for ((rowIndex, row) in rows.withIndex()) {
            var file = 0
            val rank = 7 - rowIndex
            for (symbol in row) {
                if (symbol in '1'..'8') {
                    file += symbol.digitToInt()
                    if (file > 8) return false
                    continue
                }
                val type = when (symbol.lowercaseChar()) {
                    'p' -> PieceType.PAWN
                    'n' -> PieceType.KNIGHT
                    'b' -> PieceType.BISHOP
                    'r' -> PieceType.ROOK
                    'q' -> PieceType.QUEEN
                    'k' -> PieceType.KING
                    else -> return false
                }
                if (file !in 0..7) return false
                val square = rank * 8 + file
                val color = if (symbol.isUpperCase()) Color.WHITE else Color.BLACK
                parsedBoard[square] = Piece(type, color, square)
                file++
            }
            if (file != 8) return false
        }

        if (parsedBoard.count { it?.type == PieceType.KING && it.color == Color.WHITE } != 1 ||
            parsedBoard.count { it?.type == PieceType.KING && it.color == Color.BLACK } != 1) return false

        val nextTurn = when (parts[1]) {
            "w" -> Color.WHITE
            "b" -> Color.BLACK
            else -> return false
        }

        val rightsText = parts[2]
        if (rightsText != "-" &&
            (rightsText.isEmpty() || rightsText.any { it !in "KQkq" } ||
                rightsText.toSet().size != rightsText.length)) return false
        var nextCastlingRights = 0
        if ('K' in rightsText) nextCastlingRights = nextCastlingRights or 1
        if ('Q' in rightsText) nextCastlingRights = nextCastlingRights or 2
        if ('k' in rightsText) nextCastlingRights = nextCastlingRights or 4
        if ('q' in rightsText) nextCastlingRights = nextCastlingRights or 8

        // A castling flag is only valid while its king and corresponding rook
        // still occupy their original squares.
        if ((nextCastlingRights and 1) != 0 &&
            (parsedBoard[4]?.let { it.type == PieceType.KING && it.color == Color.WHITE } != true ||
                parsedBoard[7]?.let { it.type == PieceType.ROOK && it.color == Color.WHITE } != true)) return false
        if ((nextCastlingRights and 2) != 0 &&
            (parsedBoard[4]?.let { it.type == PieceType.KING && it.color == Color.WHITE } != true ||
                parsedBoard[0]?.let { it.type == PieceType.ROOK && it.color == Color.WHITE } != true)) return false
        if ((nextCastlingRights and 4) != 0 &&
            (parsedBoard[60]?.let { it.type == PieceType.KING && it.color == Color.BLACK } != true ||
                parsedBoard[63]?.let { it.type == PieceType.ROOK && it.color == Color.BLACK } != true)) return false
        if ((nextCastlingRights and 8) != 0 &&
            (parsedBoard[60]?.let { it.type == PieceType.KING && it.color == Color.BLACK } != true ||
                parsedBoard[56]?.let { it.type == PieceType.ROOK && it.color == Color.BLACK } != true)) return false

        val nextEnPassant = if (parts[3] == "-") {
            -1
        } else {
            val ep = parts[3]
            if (ep.length != 2 || ep[0] !in 'a'..'h' || ep[1] !in '3'..'6') return false
            if (ep[1] != '3' && ep[1] != '6') return false
            if ((nextTurn == Color.WHITE && ep[1] != '6') ||
                (nextTurn == Color.BLACK && ep[1] != '3')) return false
            val target = (ep[1] - '1') * 8 + (ep[0] - 'a')
            val capturedSquare = if (nextTurn == Color.WHITE) target - 8 else target + 8
            val pawnOriginSquare = if (nextTurn == Color.WHITE) target + 8 else target - 8
            val expectedPawnColor = nextTurn.opposite()
            if (parsedBoard[target] != null ||
                parsedBoard[capturedSquare]?.let {
                    it.type == PieceType.PAWN && it.color == expectedPawnColor
                } != true ||
                parsedBoard[pawnOriginSquare] != null) return false
            target
        }

        val nextHalfMove = if (parts.size == 6) parts[4].toIntOrNull() ?: return false else 0
        val nextFullMove = if (parts.size == 6) parts[5].toIntOrNull() ?: return false else 1
        if (nextHalfMove < 0 || nextFullMove < 1) return false

        for (i in 0..63) board[i] = parsedBoard[i]
        turn = nextTurn
        castlingRights = nextCastlingRights
        enPassantSquare = nextEnPassant
        halfMoveClock = nextHalfMove
        fullMoveNumber = nextFullMove
        history.clear()
        return true
    }

    fun pieceAt(sq: Int): Piece? = board[sq]
    fun allPieces(): List<Piece> = board.filterNotNull()
    fun halfMoveClock(): Int = halfMoveClock
    fun fullMoveNumber(): Int = fullMoveNumber

    private fun snapshot() = BoardSnapshot(
        board.copyOf(), turn, castlingRights, enPassantSquare, halfMoveClock, fullMoveNumber
    )

    private fun restore(s: BoardSnapshot) {
        for (i in 0..63) board[i] = s.squares[i]
        turn = s.turn; castlingRights = s.castlingRights
        enPassantSquare = s.enPassantSquare; halfMoveClock = s.halfMoveClock
        fullMoveNumber = s.fullMoveNumber
    }

    fun legalMoves(): List<Move> {
        val pseudo = generatePseudoMoves(turn)
        val legal = mutableListOf<Move>()
        for (m in pseudo) {
            val s = snapshot()
            applyMoveInternal(m)
            val inCheck = isKingInCheck(m.pieceColor)
            restore(s)
            if (!inCheck) legal.add(m)
        }
        return legal
    }

    fun legalMovesFrom(sq: Int): List<Move> = legalMoves().filter { it.from == sq }

    /**
     * Generate legal moves for either side without changing the position's
     * actual side-to-move. This is used by evaluation and network validation.
     */
    fun legalMovesFor(color: Color): List<Move> {
        val originalTurn = turn
        return try {
            turn = color
            legalMoves()
        } finally {
            turn = originalTurn
        }
    }

    private fun generatePseudoMoves(color: Color): List<Move> {
        val out = mutableListOf<Move>()
        for (sq in 0..63) {
            val p = board[sq] ?: continue
            if (p.color != color) continue
            when (p.type) {
                PieceType.PAWN -> genPawn(sq, p, out)
                PieceType.KNIGHT -> genOffset(sq, p, KNIGHT_OFFS, out)
                PieceType.BISHOP -> genSlide(sq, p, BISHOP_DIRS, out)
                PieceType.ROOK -> genSlide(sq, p, ROOK_DIRS, out)
                PieceType.QUEEN -> { genSlide(sq, p, BISHOP_DIRS, out); genSlide(sq, p, ROOK_DIRS, out) }
                PieceType.KING -> { genOffset(sq, p, KING_OFFS, out); genCastle(sq, p, out) }
            }
        }
        return out
    }

    private fun genPawn(sq: Int, p: Piece, out: MutableList<Move>) {
        val dir = if (p.color == Color.WHITE) 8 else -8
        val startRank = if (p.color == Color.WHITE) 1 else 6
        val promoRank = if (p.color == Color.WHITE) 7 else 0
        val fwd = sq + dir
        if (fwd in 0..63 && board[fwd] == null) {
            addPawn(sq, fwd, p, null, promoRank, out)
            if (sq / 8 == startRank) {
                val dbl = sq + 2 * dir
                if (board[dbl] == null) out.add(Move(sq, dbl, PieceType.PAWN, p.color))
            }
        }
        val file = sq % 8
        for (df in intArrayOf(-1, 1)) {
            val nf = file + df
            if (nf !in 0..7) continue
            val target = sq + dir + df
            if (target !in 0..63) continue
            val occ = board[target]
            if (occ != null && occ.color != p.color && occ.type != PieceType.KING) {
                addPawn(sq, target, p, occ, promoRank, out)
            } else if (occ == null && target == enPassantSquare) {
                val capSq = if (p.color == Color.WHITE) target - 8 else target + 8
                val captured = board[capSq]
                if (captured?.type == PieceType.PAWN && captured.color == p.color.opposite()) {
                    out.add(Move(sq, target, PieceType.PAWN, p.color, captured, isEnPassant = true))
                }
            }
        }
    }

    private fun addPawn(from: Int, to: Int, p: Piece, cap: Piece?, promoRank: Int, out: MutableList<Move>) {
        if (to / 8 == promoRank) {
            for (pt in listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT))
                out.add(Move(from, to, PieceType.PAWN, p.color, cap, promotion = pt))
        } else out.add(Move(from, to, PieceType.PAWN, p.color, cap))
    }

    private fun genOffset(sq: Int, p: Piece, offs: Array<Pair<Int, Int>>, out: MutableList<Move>) {
        val r = sq / 8; val f = sq % 8
        for ((dr, df) in offs) {
            val nr = r + dr; val nf = f + df
            if (nr !in 0..7 || nf !in 0..7) continue
            val to = nr * 8 + nf
            val occ = board[to]
            if (occ == null || (occ.color != p.color && occ.type != PieceType.KING)) {
                out.add(Move(sq, to, p.type, p.color, if (occ?.color == p.color.opposite()) occ else null))
            }
        }
    }

    private fun genSlide(sq: Int, p: Piece, dirs: Array<Pair<Int, Int>>, out: MutableList<Move>) {
        val r0 = sq / 8; val f0 = sq % 8
        for ((dr, df) in dirs) {
            var r = r0 + dr; var f = f0 + df
            while (r in 0..7 && f in 0..7) {
                val to = r * 8 + f
                val occ = board[to]
                if (occ == null) out.add(Move(sq, to, p.type, p.color))
                else {
                    if (occ.color != p.color && occ.type != PieceType.KING) {
                        out.add(Move(sq, to, p.type, p.color, occ))
                    }
                    break
                }
                r += dr; f += df
            }
        }
    }

    private fun genCastle(sq: Int, p: Piece, out: MutableList<Move>) {
        if (isKingInCheck(p.color)) return
        if (p.color == Color.WHITE && sq == 4) {
            if ((castlingRights and 1) != 0 && board[5] == null && board[6] == null &&
                board[7]?.let { it.type == PieceType.ROOK && it.color == Color.WHITE } == true &&
                !isSquareAttacked(5, Color.BLACK) && !isSquareAttacked(6, Color.BLACK))
                out.add(Move(4, 6, PieceType.KING, p.color, isCastle = true))
            if ((castlingRights and 2) != 0 && board[3] == null && board[2] == null && board[1] == null &&
                board[0]?.let { it.type == PieceType.ROOK && it.color == Color.WHITE } == true &&
                !isSquareAttacked(3, Color.BLACK) && !isSquareAttacked(2, Color.BLACK))
                out.add(Move(4, 2, PieceType.KING, p.color, isCastle = true))
        } else if (p.color == Color.BLACK && sq == 60) {
            if ((castlingRights and 4) != 0 && board[61] == null && board[62] == null &&
                board[63]?.let { it.type == PieceType.ROOK && it.color == Color.BLACK } == true &&
                !isSquareAttacked(61, Color.WHITE) && !isSquareAttacked(62, Color.WHITE))
                out.add(Move(60, 62, PieceType.KING, p.color, isCastle = true))
            if ((castlingRights and 8) != 0 && board[59] == null && board[58] == null && board[57] == null &&
                board[56]?.let { it.type == PieceType.ROOK && it.color == Color.BLACK } == true &&
                !isSquareAttacked(59, Color.WHITE) && !isSquareAttacked(58, Color.WHITE))
                out.add(Move(60, 58, PieceType.KING, p.color, isCastle = true))
        }
    }

    /** Applies a move only when it is legal in the current position. */
    fun playMove(move: Move): Boolean {
        if (legalMoves().none { it == move }) return false
        makeMove(move)
        return true
    }

    internal fun makeMove(move: Move): UndoInfo {
        val s = snapshot()
        applyMoveInternal(move)
        val undo = UndoInfo(s, move)
        history.add(undo)
        return undo
    }

    internal fun undoMove(undo: UndoInfo) {
        restore(undo.snapshot)
        history.removeLastOrNull()
    }

    fun undoLastMove(): Boolean {
        val last = history.removeLastOrNull() ?: return false
        restore(last.snapshot)
        return true
    }

    private fun applyMoveInternal(m: Move) {
        val moving = board[m.from] ?: return
        if (m.isEnPassant) {
            val capSq = if (moving.color == Color.WHITE) m.to - 8 else m.to + 8
            board[capSq] = null
        }
        board[m.to] = moving.copy(type = m.promotion ?: moving.type, square = m.to)
        board[m.from] = null

        if (m.isCastle) when (m.to) {
            6 -> { board[5] = board[7]?.copy(square = 5); board[7] = null }
            2 -> { board[3] = board[0]?.copy(square = 3); board[0] = null }
            62 -> { board[61] = board[63]?.copy(square = 61); board[63] = null }
            58 -> { board[59] = board[56]?.copy(square = 59); board[56] = null }
        }

        enPassantSquare = if (moving.type == PieceType.PAWN && kotlin.math.abs(m.to - m.from) == 16)
            (m.from + m.to) / 2 else -1

        if (moving.type == PieceType.KING)
            castlingRights = if (moving.color == Color.WHITE) castlingRights and 0b1100 else castlingRights and 0b0011
        if (m.from == 0 || m.to == 0) castlingRights = castlingRights and 0b1101
        if (m.from == 7 || m.to == 7) castlingRights = castlingRights and 0b1110
        if (m.from == 56 || m.to == 56) castlingRights = castlingRights and 0b0111
        if (m.from == 63 || m.to == 63) castlingRights = castlingRights and 0b1011

        halfMoveClock = if (moving.type == PieceType.PAWN || m.captured != null) 0 else halfMoveClock + 1
        if (turn == Color.BLACK) fullMoveNumber++
        turn = turn.opposite()
    }

    fun isKingInCheck(color: Color): Boolean {
        val ksq = board.indexOfFirst { it?.type == PieceType.KING && it.color == color }
        return ksq == -1 || isSquareAttacked(ksq, color.opposite())
    }

    private fun isSquareAttacked(sq: Int, by: Color): Boolean {
        val r = sq / 8; val f = sq % 8
        val pDir = if (by == Color.WHITE) 1 else -1
        for (df in intArrayOf(-1, 1)) {
            val pr = r - pDir; val pf = f + df
            if (pr in 0..7 && pf in 0..7) {
                val p = board[pr * 8 + pf]
                if (p?.type == PieceType.PAWN && p.color == by) return true
            }
        }
        for ((dr, df) in KNIGHT_OFFS) {
            val nr = r + dr; val nf = f + df
            if (nr in 0..7 && nf in 0..7) {
                val p = board[nr * 8 + nf]
                if (p?.type == PieceType.KNIGHT && p.color == by) return true
            }
        }
        for ((dr, df) in KING_OFFS) {
            val nr = r + dr; val nf = f + df
            if (nr in 0..7 && nf in 0..7) {
                val p = board[nr * 8 + nf]
                if (p?.type == PieceType.KING && p.color == by) return true
            }
        }
        for ((dr, df) in BISHOP_DIRS) {
            var nr = r + dr; var nf = f + df
            while (nr in 0..7 && nf in 0..7) {
                val p = board[nr * 8 + nf]
                if (p != null) {
                    if (p.color == by && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) return true
                    break
                }
                nr += dr; nf += df
            }
        }
        for ((dr, df) in ROOK_DIRS) {
            var nr = r + dr; var nf = f + df
            while (nr in 0..7 && nf in 0..7) {
                val p = board[nr * 8 + nf]
                if (p != null) {
                    if (p.color == by && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) return true
                    break
                }
                nr += dr; nf += df
            }
        }
        return false
    }

    fun status(): GameStatus {
        val legal = legalMoves()
        val inCheck = isKingInCheck(turn)
        if (legal.isEmpty()) return if (inCheck) GameStatus.CHECKMATE else GameStatus.STALEMATE
        if (halfMoveClock >= 100) return GameStatus.DRAW_50MOVE
        if (isInsufficientMaterial()) return GameStatus.DRAW_INSUFFICIENT
        return if (inCheck) GameStatus.CHECK else GameStatus.ONGOING

    }

    private fun isInsufficientMaterial(): Boolean {
        val remaining = board.filterNotNull().filter { it.type != PieceType.KING }
        if (remaining.isEmpty()) return true
        if (remaining.any { it.type == PieceType.PAWN || it.type == PieceType.ROOK || it.type == PieceType.QUEEN }) {
            return false
        }
        if (remaining.size == 1) return true
        if (remaining.all { it.type == PieceType.BISHOP }) {
            val squareColors = remaining.map { (it.square / 8 + it.square % 8) % 2 }.toSet()
            return squareColors.size == 1
        }
        return false
    }

    fun isCheckmate(): Boolean {
        return legalMoves().isEmpty() && isKingInCheck(turn)
    }

    companion object {
        private val KNIGHT_OFFS = arrayOf(
            -2 to -1, -2 to 1, -1 to -2, -1 to 2,
            1 to -2, 1 to 2, 2 to -1, 2 to 1
        )
        private val KING_OFFS = arrayOf(
            -1 to -1, -1 to 0, -1 to 1, 0 to -1,
            0 to 1, 1 to -1, 1 to 0, 1 to 1
        )
        private val BISHOP_DIRS = arrayOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
        private val ROOK_DIRS = arrayOf(-1 to 0, 0 to -1, 0 to 1, 1 to 0)
    }
}
