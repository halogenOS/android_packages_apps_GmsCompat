// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: MIT

package app.grapheneos.gmscompat.location

import android.os.Handler
import android.os.Looper
import android.os.SystemClock

internal class RequestEndTimer(private val onEnd: () -> Unit) {
    private val handler = Handler(Looper.getMainLooper())

    fun start(durationMillis: Long) {
        val nowMillis = SystemClock.elapsedRealtime()
        if (durationMillis < Long.MAX_VALUE - nowMillis) {
            postEndCheck(nowMillis + durationMillis)
        }
    }

    fun cancel() = handler.removeCallbacksAndMessages(this)

    private fun postEndCheck(endsAtMillis: Long) {
        handler.postDelayed({
            if (SystemClock.elapsedRealtime() < endsAtMillis) {
                postEndCheck(endsAtMillis)
            } else {
                onEnd()
            }
        }, this, endsAtMillis - SystemClock.elapsedRealtime())
    }
}
