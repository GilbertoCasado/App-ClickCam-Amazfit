package com.clickcam.companion

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class ClickCamTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        if (ClickCamForegroundService.isRunning) {
            ClickCamForegroundService.stop(this)
        } else {
            ClickCamForegroundService.start(this)
        }
        updateTileState()
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        val running = ClickCamForegroundService.isRunning
        tile.state = if (running) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = if (running) "Ativo" else "Parado"
        tile.updateTile()
    }
}
