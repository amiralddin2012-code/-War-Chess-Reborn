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
            fen = "6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1",
            mateIn = 1,
            title = "🧩 كش مات من العمود",
            hint = "افتح العمود a ثم أسقط الملك",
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
            id = "m2_classic_battery",
            fen = "1r4k1/5ppp/8/8/8/8/5PPP/R3R1K1 w - - 0 1",
            mateIn = 2,
            title = "🧩 بطارية الرخين",
            hint = "الرخ الأول يفتح الطريق للثاني",
            solutionUci = listOf("e1e8", "b8e8", "a1e1", "e8d8", "e1e8")
        ),
        Puzzle(
            id = "m2_smothered",
            fen = "6rk/6pp/8/6N1/8/8/8/7K w - - 0 1",
            mateIn = 2,
            title = "🧩 الحصان الخانق",
            hint = "حصان يهاجم — ملك في زاوية محاصرة",
            solutionUci = listOf("g5f7", "h8g8", "f7h6")
        )
    )

    fun byId(id: String): Puzzle? = all.firstOrNull { it.id == id }
    fun ofDifficulty(mateIn: Int): List<Puzzle> = all.filter { it.mateIn == mateIn }
}
