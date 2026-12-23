package com.sameerasw.island.utils

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.concurrent.ConcurrentHashMap

object AppUtil {
    private const val ICON_SIZE = 96

    private val icons = ConcurrentHashMap<String, ImageBitmap>()

    fun getLowQualityImageBitmap(context: Context, packageName: String): ImageBitmap =
        icons.getOrPut(packageName) {
            val pm = context.packageManager
            val drawable = runCatching { pm.getApplicationIcon(packageName) }.getOrDefault(pm.defaultActivityIcon)
            render(drawable, ICON_SIZE, ICON_SIZE).asImageBitmap()
        }

    fun drawableToBitmap(drawable: Drawable, size: Int? = null): Bitmap {
        if (drawable is BitmapDrawable && size == null) return drawable.bitmap
        return render(
            drawable,
            size ?: drawable.intrinsicWidth.coerceAtLeast(1),
            size ?: drawable.intrinsicHeight.coerceAtLeast(1),
        )
    }

    private fun render(drawable: Drawable, width: Int, height: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(Canvas(bitmap))
        return bitmap
    }

    fun isAndroidAutoRunning(context: Context): Boolean =
        CarConnectionMonitor.isProjecting ||
            context.getSystemService(UiModeManager::class.java)?.currentModeType == Configuration.UI_MODE_TYPE_CAR
}
