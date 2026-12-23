package com.sameerasw.island.ui.core.cards

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.utils.ColorUtil

val LocalPastelIcons = staticCompositionLocalOf { false }

@Composable
fun PastelIcon(@DrawableRes iconRes: Int, contentDescription: String?, modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    // Resource ids change between builds, names don't
    val key = remember(iconRes) { resources.getResourceEntryName(iconRes) }
    Box(
        modifier = modifier
            .size(40.dp)
            .background(ColorUtil.getPastelColorFor(key), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = ColorUtil.getVibrantColorFor(key),
            modifier = Modifier.size(24.dp),
        )
    }
}
