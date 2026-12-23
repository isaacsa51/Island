package com.sameerasw.island.plugins.soundmode

import kotlinx.coroutines.flow.MutableStateFlow

data class SoundStatus(val ringerIcon: Int, val modeName: String?, val modeIcon: Int)

object IslandSoundState {
    val current = MutableStateFlow<SoundStatus?>(null)
}

object SoundModePlugin {
    const val ITEM_KEY = "sound_mode"
}
