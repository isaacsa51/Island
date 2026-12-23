package com.sameerasw.island.plugins.media

import android.content.Context
import android.graphics.Bitmap
import com.sameerasw.island.utils.AppIconUtil
import com.sameerasw.island.utils.AppUtil

object MediaSessionSource {
    fun appIcon(context: Context, packageName: String): Bitmap? =
        runCatching { AppUtil.drawableToBitmap(AppIconUtil.islandAppIcon(context, packageName)) }.getOrNull()
}
