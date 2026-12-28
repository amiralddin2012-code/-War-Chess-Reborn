package com.warchess.core.animation

enum class AnimationCurve { LINEAR, EASE_IN, EASE_OUT, EASE_IN_OUT }

data class AnimationSpec(
    val durationMillis: Long,
    val curve: AnimationCurve = AnimationCurve.EASE_IN_OUT,
    val delayMillis: Long = 0L
) {
    init {
        require(durationMillis >= 0L)
        require(delayMillis >= 0L)
    }

    fun progress(elapsedMillis: Long): Float {
        if (durationMillis == 0L) return if (elapsedMillis >= delayMillis) 1f else 0f
        val raw = ((elapsedMillis - delayMillis).coerceAtLeast(0L).toFloat() /
            durationMillis.toFloat()).coerceIn(0f, 1f)
        return when (curve) {
            AnimationCurve.LINEAR -> raw
            AnimationCurve.EASE_IN -> raw * raw
            AnimationCurve.EASE_OUT -> 1f - (1f - raw) * (1f - raw)
            AnimationCurve.EASE_IN_OUT -> raw * raw * (3f - 2f * raw)
        }
    }
}
