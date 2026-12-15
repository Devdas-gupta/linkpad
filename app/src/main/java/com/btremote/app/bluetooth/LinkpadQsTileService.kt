package com.btremote.app.bluetooth

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Quick Settings tile — appears in the Android notification shade pulldown.
 * State: ACTIVE = Bluetooth HID connected, INACTIVE = not connected.
 * Tapping opens the app (or reconnects if already running).
 *
 * BUG 20: Now collects connectionState flow in onStartListening so tile
 * reflects real-time connection changes while the shade is open.
 */
@AndroidEntryPoint
class LinkpadQsTileService : TileService() {

    @Inject lateinit var controller: HidServiceController

    private val tileScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var stateJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        // BUG 20 — Start collecting flow so tile reflects live connection changes
        stateJob?.cancel()
        stateJob = tileScope.launch {
            controller.connectionState.collect {
                updateTile()
            }
        }
    }

    override fun onStopListening() {
        super.onStopListening()
        // BUG 20 — Cancel collection when shade is closed
        stateJob?.cancel()
        stateJob = null
    }

    override fun onDestroy() {
        tileScope.cancel()
        super.onDestroy()
    }

    override fun onClick() {
        super.onClick()
        val intent = buildLaunchIntent()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            launchLegacyTileActivity(intent)
        }
        updateTile()
    }

    @Suppress("DEPRECATION")
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun launchLegacyTileActivity(intent: Intent) {
        startActivityAndCollapse(intent)
    }

    private fun buildLaunchIntent(): Intent =
        packageManager.getLaunchIntentForPackage(packageName)
            ?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            } ?: Intent(this, com.btremote.app.MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }

    private fun updateTile() {
        val tile = qsTile ?: return
        val conn = controller.connectionState.value
        val connected = conn is ConnectionState.Connected
        val deviceName = (conn as? ConnectionState.Connected)
            ?.let { it.deviceName ?: it.device.address } ?: ""

        tile.state   = if (connected) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label   = "Linkpad"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            tile.subtitle = if (connected) deviceName else "Not connected"
        }
        tile.updateTile()
    }
}
