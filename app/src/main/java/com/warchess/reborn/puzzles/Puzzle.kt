package com.warchess.reborn.puzzles

/**
 * A Mate-in-N puzzle.
 *
 * Convention: "Mate in N" means the side to move can force checkmate
 * in **at most** N of their own moves, against best defense.
 *
 * @property id stable identifier
 * @property fen starting FEN (side to move is the solver)
 * @property mateIn N — solver's own moves until mate
 * @property title short name
 * @property hint optional text hint
 * @property solutionUci solution moves in UCI (alternating solver/opponent)
 */
data class Puzzle(
    val id: String,
    val fen: String,
    val mateIn: Int,
    val title: String,
    val hint: String = "",
    val solutionUci: List<String> = emptyList()
)

sealed class PuzzleResult {
    data class Solved(val moves: List<String>) : PuzzleResult()
    data class WrongMove(val reason: String) : PuzzleResult()
    data class NeedsMore(val remainingMateIn: Int) : PuzzleResult()
}
