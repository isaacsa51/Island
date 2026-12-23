package com.sameerasw.island.utils

import android.os.Build
import android.view.View

object ForceInvertUtils {
    fun optOut(view: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) view.isForceDarkAllowed = false
    }
}
