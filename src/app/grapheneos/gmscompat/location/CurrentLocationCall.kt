// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: MIT

package app.grapheneos.gmscompat.location

import android.location.Location
import android.location.LocationListener
import app.grapheneos.gmscompat.logd
import com.google.android.gms.common.internal.ICancelToken
import com.google.android.gms.location.CurrentLocationRequest
import java.util.concurrent.Executor

class CurrentLocationCall(
    private val client: Client,
    private val provider: OsLocationProvider,
    private val request: CurrentLocationRequest,
    private val executor: Executor,
    private val onResult: (Location?) -> Unit,
) : ICancelToken.Stub(), LocationListener {
    private val endTimer = RequestEndTimer { deliver(null) }
    private var isEnded = false

    fun start() {
        val cachedLocation = OsLocationProvider.getPassive(client, request.granularity).getLastLocation(client)
            ?.takeIf { it.elapsedRealtimeAgeMillis <= request.maxUpdateAgeMillis }
        if (cachedLocation != null) {
            return deliver(cachedLocation)
        }

        val osRequest = android.location.LocationRequest.Builder(0L).apply {
            setMaxUpdates(1)
            setDurationMillis(request.durationMillis)
            setQuality(gmsPriorityToOsQuality(request.priority))
            setCoarse(provider.coarse)
        }.build()
        synchronized(this) {
            client.locationManager.requestLocationUpdates(provider.name, osRequest, executor, this)
            endTimer.start(osRequest.durationMillis)
        }
    }

    override fun cancel() = end { logd{"canceled"} }

    override fun onLocationChanged(location: Location) = deliver(location)

    override fun onProviderDisabled(provider: String) = deliver(null)

    private fun deliver(location: Location?) = end { onResult(location) }

    private fun end(onEnded: () -> Unit) {
        synchronized(this) {
            if (isEnded) {
                return
            }
            isEnded = true
        }
        client.locationManager.removeUpdates(this)
        endTimer.cancel()
        onEnded()
    }
}
