package com.sameerasw.island.utils.media

import android.content.Context
import android.media.session.MediaController

object MusicSessionUtil {
    // Needs the notification listener, which arrives with the media plugin
    fun playingMusicSession(context: Context, excluded: Set<String> = emptySet()): MediaController? = null

    fun isPlayingMusic(context: Context, excluded: Set<String> = emptySet()): Boolean =
        playingMusicSession(context, excluded) != null
}
