package com.sameerasw.island.duo

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.view.MotionEvent
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.gestures.CompactGestures
import com.sameerasw.island.gestures.SlideMode
import com.sameerasw.island.gestures.SlideSettings
import com.sameerasw.island.ui.IslandHaptics
import kotlin.math.abs
import kotlin.math.hypot

internal class DuoSlideSettings(private val settings: IslandSettings) : SlideSettings {
    override val mode get() = settings.getDuoSlideMode()
    override val track get() = settings.isDuoShowMediaEnabled() && settings.isDuoSlideTrackEnabled()
    override val inverted get() = settings.isDuoSlideInvertDirectionEnabled()

    // The ring shows the level itself
    override val showsVolumePanel = false
}

// The actions are the island's own, this only draws them on the ring
internal class DuoGestures(
    private val context: Context,
    private val actions: CompactGestures,
    private val view: DuoOverlayView,
    private val onTap: () -> (() -> Unit)?,
) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val density = context.resources.displayMetrics.density
    private val slop = 12f * density
    private val volumeStep = 18f * density
    private val soundModeReach = 38f * density
    private val trackReach = 65f * density

    var placement: DuoPlacement? = null
    var touchRadius = 0f
    var ringRadius = 1f

    private var mode = SlideMode.None
    private var downX = 0f
    private var downY = 0f
    private var downAt = 0L
    private var lastStepX = 0f
    private var lastPercent = 0
    private var active = false
    private var sliding = false
    private var armed = false
    private var committed = false

    fun onTouch(event: MotionEvent): Boolean {
        val center = placement ?: return false
        val x = event.rawX
        val y = event.rawY
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                active = hypot(x - center.centerX, y - center.centerY) <= touchRadius
                if (!active) return false
                mode = actions.slideMode
                downX = x
                downY = y
                lastStepX = x
                downAt = SystemClock.uptimeMillis()
                sliding = false
                armed = false
                committed = false
                view.triggerTapAnimation()
            }
            MotionEvent.ACTION_MOVE -> if (active) slide(x, y)
            MotionEvent.ACTION_UP -> if (active) {
                view.releaseTrackRotation()
                val still = hypot(x - downX, y - downY) < slop && SystemClock.uptimeMillis() - downAt < TAP_MS
                when {
                    mode == SlideMode.Track && armed -> {
                        IslandHaptics.commit(context)
                        actions.slideCommit(x - downX)
                    }
                    !sliding && still -> onTap()?.let {
                        IslandHaptics.tap(context)
                        it()
                    }
                }
                active = false
            }
            MotionEvent.ACTION_CANCEL -> {
                view.releaseTrackRotation()
                active = false
            }
        }
        return true
    }

    private fun slide(x: Float, y: Float) {
        val dx = x - downX
        if (mode == SlideMode.None) return
        if (!sliding) {
            if (abs(dx) <= slop || abs(dx) <= abs(y - downY) * 1.1f) return
            sliding = true
            actions.slideBegin()
            lastPercent = actions.levelPercent()
        }
        when (mode) {
            SlideMode.Volume -> {
                if (abs(x - lastStepX) >= volumeStep) {
                    actions.slideStep(forward = x > lastStepX)
                    lastStepX = x
                    IslandHaptics.sliderStep(context)
                }
                view.setInteractiveVolume(
                    audio.getStreamVolume(AudioManager.STREAM_MUSIC),
                    audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
                )
            }
            SlideMode.Brightness -> {
                val percent = actions.slideTo(dx, context.resources.displayMetrics.widthPixels * 0.6f)
                if (percent / 5 != lastPercent / 5) IslandHaptics.sliderStep(context)
                lastPercent = percent
                view.setInteractiveBrightness(percent, 100)
            }
            SlideMode.SoundMode -> {
                if (!committed && abs(dx) >= soundModeReach) {
                    committed = true
                    IslandHaptics.commit(context)
                    actions.slideCommit(dx)
                }
                view.setInteractiveSoundMode(audio.ringerMode)
            }
            SlideMode.Track -> {
                val radius = ((placement?.cameraRadius ?: 0f) + 14f * density) * ringRadius
                val turn = dx / radius.coerceAtLeast(1f) * DEGREES_PER_RADIAN
                // Follows the finger, or the other way around when mirrored
                view.setInteractiveTrackRotation(if (actions.trackForward(dx) == dx > 0f) -turn else turn)
                val past = abs(dx) >= trackReach
                if (past && !armed) IslandHaptics.thresholdReached(context)
                armed = past
            }
            SlideMode.None -> Unit
        }
    }

    private companion object {
        const val TAP_MS = 350L
        const val DEGREES_PER_RADIAN = 57.29578f
    }
}
