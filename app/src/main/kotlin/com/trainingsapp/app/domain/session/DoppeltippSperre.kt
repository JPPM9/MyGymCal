package com.trainingsapp.app.domain.session

/** Lässt nach einer angenommenen Aktion [sperreMs] lang keine weitere zu, damit ein Doppeltipp nur einmal zählt. */
class DoppeltippSperre(private val sperreMs: Long = 500) {

    private var letzteMs: Long? = null

    /** [jetztMs] aus einer Uhr, die nicht springt (`SystemClock.elapsedRealtime()`). */
    fun erlaubt(jetztMs: Long): Boolean {
        letzteMs?.let { if (jetztMs - it < sperreMs) return false }
        letzteMs = jetztMs
        return true
    }
}
