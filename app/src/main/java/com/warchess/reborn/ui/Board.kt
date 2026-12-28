package com.warchess.reborn.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.warchess.reborn.engine.Color as PieceColor
import com.warchess.reborn.engine.Piece
import com.warchess.reborn.ui.theme.*

@Composable
fun BoardView(
    pieces: List<Piece?>,
    selected: Int?,
    highlights: Set<Int>,
    lastMove: Pair<Int, Int>?,
    flipped: Boolean,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val measurer = rememberTextMeasurer()
    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .pointerInput(flipped) {
                detectTapGestures { offset ->
                    val size = this.size
                    val sq = size.width / 8f
                    var file = (offset.x / sq).toInt()
                    var rank = (offset.y / sq).toInt()
                    if (flipped) { file = 7 - file; rank = 7 - rank }
                    if (file in 0..7 && rank in 0..7) {
                        val sqIdx = (7 - rank) * 8 + file
                        onTap(sqIdx)
                    }
                }
            }
    ) {
        val size = this.size
        val cell = size.width / 8f

        for (rank in 0..7) for (file in 0..7) {
            val isLight = (rank + file) % 2 == 0
            val base = if (isLight) LightSquare else DarkSquare
            drawRect(
                color = base,
                topLeft = Offset(file * cell, rank * cell),
                size = Size(cell, cell)
            )
        }

        lastMove?.let { (from, to) ->
            for (sq in listOf(from, to)) {
                val f = if (flipped) 7 - (sq % 8) else sq % 8
                val r = if (flipped) sq / 8 else 7 - sq / 8
                drawRect(
                    color = Highlight.copy(alpha = 0.25f),
                    topLeft = Offset(f * cell, r * cell),
                    size = Size(cell, cell)
                )
            }
        }

        highlights.forEach { sq ->
            val f = if (flipped) 7 - (sq % 8) else sq % 8
            val r = if (flipped) sq / 8 else 7 - sq / 8
            drawCircle(
                color = Highlight.copy(alpha = 0.55f),
                radius = cell * 0.18f,
                center = Offset(f * cell + cell / 2, r * cell + cell / 2)
            )
            drawCircle(
                color = Highlight,
                radius = cell * 0.18f,
                center = Offset(f * cell + cell / 2, r * cell + cell / 2),
                style = Stroke(width = 2f)
            )
        }

        selected?.let { sq ->
            val f = if (flipped) 7 - (sq % 8) else sq % 8
            val r = if (flipped) sq / 8 else 7 - sq / 8
            drawRect(
                color = Selected.copy(alpha = 0.45f),
                topLeft = Offset(f * cell, r * cell),
                size = Size(cell, cell)
            )
            drawRect(
                color = Selected,
                topLeft = Offset(f * cell + 4, r * cell + 4),
                size = Size(cell - 8, cell - 8),
                style = Stroke(width = 4f)
            )
        }

        for (sq in 0..63) {
            val p = pieces[sq] ?: continue
            val f = if (flipped) 7 - (sq % 8) else sq % 8
            val r = if (flipped) sq / 8 else 7 - sq / 8
            drawPiece(p, Offset(f * cell + cell / 2, r * cell + cell / 2), cell, measurer)
        }

        val labelStyle = TextStyle(
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 11.sp, fontWeight = FontWeight.Bold
        )
        for (i in 0..7) {
            val letter = if (flipped) "hgfedcba"[i] else "abcdefgh"[i]
            drawText(measurer, letter.toString(), topLeft = Offset(i * cell + 4, size.height - 16), style = labelStyle)
            val num = if (flipped) i + 1 else 8 - i
            drawText(measurer, num.toString(), topLeft = Offset(4f, i * cell + 4f), style = labelStyle)
        }
    }
}

private fun DrawScope.drawPiece(
    p: Piece,
    center: Offset,
    cell: Float,
    measurer: androidx.compose.ui.text.TextMeasurer
) {
    val isWhite = p.color == PieceColor.WHITE
    drawCircle(
        color = Color.Black.copy(alpha = 0.35f),
        radius = cell * 0.40f,
        center = Offset(center.x + 4, center.y + 6)
    )
    drawCircle(
        color = if (isWhite) Color(0xFFF5F0E4) else Color(0xFF1A1A1A),
        radius = cell * 0.42f,
        center = center
    )
    drawCircle(
        color = if (isWhite) Gold else Color(0xFF8B0000),
        radius = cell * 0.42f,
        center = center,
        style = Stroke(width = 3f)
    )
    val style = TextStyle(
        color = if (isWhite) Color(0xFF2A1A0A) else Color(0xFFE0D0B0),
        fontSize = (cell * 0.55f).sp,
        fontWeight = FontWeight.Bold
    )
    val layout = measurer.measure(p.type.symbol, style)
    drawText(
        layout,
        topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f)
    )
}
