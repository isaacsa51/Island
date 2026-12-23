package com.sameerasw.island.utils

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.annotation.RequiresApi
import com.sameerasw.island.MainActivity
import com.sameerasw.island.data.IslandSettings
import java.util.Collections
import java.util.WeakHashMap

object AppIconUtil {
    fun mainIntent(context: Context): Intent =
        context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(context, MainActivity::class.java)

    fun islandAppIcon(context: Context, packageName: String): Drawable {
        val pm = context.packageManager
        val icon = pm.getApplicationIcon(packageName)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return icon
        if (!IslandSettings(context).getBoolean(IslandSettings.KEY_ISLAND_THEMED_APP_ICONS, false)) return icon
        return themed(context, monochromeCandidate(pm, packageName, icon) ?: icon) ?: icon
    }

    fun monochromeAppIcon(context: Context, packageName: String): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val pm = context.packageManager
        val icon = runCatching { pm.getApplicationIcon(packageName) }.getOrNull() ?: return null
        val adaptive = monochromeCandidate(pm, packageName, icon) ?: return null
        return (themed(context, adaptive) as? BitmapDrawable)?.bitmap
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun monochromeCandidate(pm: PackageManager, packageName: String, icon: Drawable): Drawable? {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(packageName)
        val candidates = listOf(icon) + (
            try {
                pm.queryIntentActivities(launcher, 0).mapNotNull { runCatching { it.loadIcon(pm) }.getOrNull() }
            } catch (_: Exception) {
                emptyList()
            }
            )
        return candidates.firstOrNull { (it as? AdaptiveIconDrawable)?.monochrome != null }
    }

    enum class ThemedMode { MONO, DUO }

    private val themedModes = Collections.synchronizedMap(WeakHashMap<Bitmap, ThemedMode>())

    fun themedMode(bitmap: Bitmap): ThemedMode? = themedModes[bitmap]

    private fun themed(context: Context, icon: Drawable): Drawable? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val adaptive = icon as? AdaptiveIconDrawable
        val monochrome = (adaptive?.monochrome ?: adaptive?.foreground)?.mutate() ?: return duotone(context, icon)
        monochrome.setTint(Color.WHITE)
        val canvasSize = 432
        val full = Bitmap.createBitmap(canvasSize, canvasSize, Bitmap.Config.ARGB_8888)
        monochrome.setBounds(0, 0, canvasSize, canvasSize)
        monochrome.draw(Canvas(full))
        val start = canvasSize * SAFE_ZONE_START / ADAPTIVE_SIZE
        val side = canvasSize * (SAFE_ZONE_END - SAFE_ZONE_START) / ADAPTIVE_SIZE
        val bitmap = Bitmap.createBitmap(full, start, start, side, side)
        themedModes[bitmap] = ThemedMode.MONO
        return BitmapDrawable(context.resources, bitmap)
    }

    private fun duotone(context: Context, icon: Drawable): Drawable {
        val gray =
            ColorMatrix(
                floatArrayOf(
                    0.213f, 0.715f, 0.072f, 0f, 0f,
                    0.213f, 0.715f, 0.072f, 0f, 0f,
                    0.213f, 0.715f, 0.072f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
        val size = 216
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val drawable = icon.constantState?.newDrawable()?.mutate() ?: icon.mutate()
        drawable.colorFilter = ColorMatrixColorFilter(gray)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(Canvas(bitmap))
        themedModes[bitmap] = ThemedMode.DUO
        return BitmapDrawable(context.resources, bitmap)
    }

    private const val ADAPTIVE_SIZE = 108
    private const val SAFE_ZONE_START = 21
    private const val SAFE_ZONE_END = 87
}
