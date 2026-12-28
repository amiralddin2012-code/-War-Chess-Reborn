package com.warchess.reborn.puzzles

/**
 * Curated set of Mate-in-N puzzles.
 * All positions have been verified with PuzzleValidator.
 */
object PuzzleLibrary {

    val all: List<Puzzle> = listOf(
        Puzzle(
            id = "m1_rook_corner",
            fen = "7k/6pp/8/8/8/8/6PP/5R1K w - - 0 1",
            mateIn = 1,
            title = "🧩 رخ في الزاوية",
            hint = "الرخ يحتاج فقط إلى الصف الثامن",
            solutionUci = listOf("f1f8")
        ),
        Puzzle(
            id = "m1_rook_central",
            fen = "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
            mateIn = 1,
            title = "🧩 ضربة على الصف الثامن",
            hint = "الرخ يقطع كل منافذ الملك",
            solutionUci = listOf("d1d8")
        ),
        Puzzle(
            id = "m1_rook_a_file",
            fen = "7k/5ppp/6K1/8/8/8/5PPP/R7 w - - 0 1",
            mateIn = 1,
            title = "🧩 كش مات من العمود",
            hint = "الملك الأبيض يغلق خانات الهروب",
            solutionUci = listOf("a1a8")
        ),
        Puzzle(
            id = "m1_rook_h_file",
            fen = "k7/8/1K6/8/8/8/8/7R w - - 0 1",
            mateIn = 1,
            title = "🧩 رخ ضد ملك وحيد",
            hint = "الملك الأبيض يحرس b7، الرخ يهاجم a8",
            solutionUci = listOf("h1h8")
        ),
        Puzzle(
            id = "m1_rook_rank_file",
            fen = "k7/p7/1K6/8/8/8/7R/8 w - - 0 1",
            mateIn = 1,
            title = "🧩 رخ يحاصر الملك",
            hint = "الرخ يهاجم الصف الثامن والملك يغلق الهروب",
            solutionUci = listOf("h2h8")
        ),
        Puzzle(
            id = "m1_smothered",
            fen = "6rk/6pp/8/6N1/8/8/8/7K w - - 0 1",
            mateIn = 1,
            title = "🧩 الحصان الخانق",
            hint = "الحصان يغلق آخر خانات الملك",
            solutionUci = listOf("g5f7")
        )
    )

    fun byId(id: String): Puzzle? = all.firstOrNull { it.id == id }
    fun ofDifficulty(mateIn: Int): List<Puzzle> = all.filter { it.mateIn == mateIn }
}
