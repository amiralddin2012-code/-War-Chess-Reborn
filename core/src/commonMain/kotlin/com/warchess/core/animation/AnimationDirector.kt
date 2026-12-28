package com.warchess.core.animation

/** Platform-neutral animation clock. Renderers sample it using frame timestamps. */
class AnimationDirector {
    private val tracks = mutableMapOf<String, Track>()

    data class Track(
        val from: Float,
        val to: Float,
        val startedAtMillis: Long,
        val spec: AnimationSpec
    )

    fun start(id: String, from: Float, to: Float, nowMillis: Long, spec: AnimationSpec) {
        require(id.isNotBlank())
        tracks[id] = Track(from, to, nowMillis, spec)
    }

    fun value(id: String, nowMillis: Long): Float? {
        val track = tracks[id] ?: return null
        val progress = track.spec.progress(nowMillis - track.startedAtMillis)
        if (progress >= 1f) {
            tracks.remove(id)
            return track.to
        }
        return track.from + (track.to - track.from) * progress
    }

    fun cancel(id: String) { tracks.remove(id) }
    fun clear() { tracks.clear() }
    fun activeCount(): Int = tracks.size
}
