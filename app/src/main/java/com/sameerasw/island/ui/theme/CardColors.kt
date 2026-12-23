package com.sameerasw.island.ui.theme

import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun cardListItemColors(containerColor: Color = MaterialTheme.colorScheme.surfaceBright): ListItemColors =
    ListItemDefaults.colors(containerColor = containerColor)
