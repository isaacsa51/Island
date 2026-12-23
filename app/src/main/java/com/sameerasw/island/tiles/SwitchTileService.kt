package com.sameerasw.island.tiles

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.StringRes
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.utils.IslandPermission

abstract class SwitchTileService(@param:StringRes private val label: Int) : TileService() {
    protected val settings by lazy { IslandSettings(this) }

    protected abstract var isOn: Boolean

    override fun onStartListening() {
        super.onStartListening()
        update()
    }

    override fun onClick() {
        super.onClick()
        isOn = !isOn
        update()
    }

    private fun update() {
        val tile = qsTile ?: return
        tile.label = getString(label)
        tile.state = when {
            !IslandPermission.ACCESSIBILITY.isGranted(this) -> Tile.STATE_UNAVAILABLE
            isOn -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(if (tile.state == Tile.STATE_ACTIVE) R.string.on else R.string.off)
        }
        tile.updateTile()
    }
}
