package com.sameerasw.island.tiles

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.utils.IslandPermission

class IslandTileService : TileService() {
    private val settings by lazy { IslandSettings(this) }

    override fun onStartListening() {
        super.onStartListening()
        update()
    }

    override fun onClick() {
        super.onClick()
        settings.setIslandEnabled(!settings.isIslandEnabled())
        update()
    }

    private fun update() {
        val tile = qsTile ?: return
        val enabled = settings.isIslandEnabled()
        tile.label = getString(R.string.island_title)
        tile.state = when {
            !IslandPermission.ACCESSIBILITY.isGranted(this) -> Tile.STATE_UNAVAILABLE
            enabled -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(if (tile.state == Tile.STATE_ACTIVE) R.string.on else R.string.off)
        }
        tile.updateTile()
    }
}
