package dev.astera.api.utils.math

class Timer {
    private var time = -1L

    fun passedMs(ms: Long): Boolean {
        return getMs(System.nanoTime() - time) >= ms
    }

    fun reset() {
        time = System.nanoTime()
    }

    fun getPassedTimeMs(): Long {
        if (time == -1L) return 999999L
        return getMs(System.nanoTime() - time)
    }

    private fun getMs(time: Long): Long {
        return time / 1_000_000L
    }
}
