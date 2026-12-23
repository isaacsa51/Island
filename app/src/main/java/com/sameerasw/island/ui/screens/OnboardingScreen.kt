package com.sameerasw.island.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.utils.IslandPermission
import com.sameerasw.island.viewmodels.IslandViewModel

private val STEPS = listOf(null, IslandPermission.ACCESSIBILITY, IslandPermission.NOTIFICATIONS)

@Composable
fun OnboardingScreen(
    viewModel: IslandViewModel,
    onLogoPlaced: (Rect) -> Unit,
    logoAlpha: () -> Float,
    onFinish: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    val current = STEPS[step]
    val granted = current != null && viewModel.has(current)

    val next: () -> Unit = { if (step == STEPS.lastIndex) onFinish() else step += 1 }

    LaunchedEffect(step, granted) {
        if (granted) {
            if (current == IslandPermission.ACCESSIBILITY) viewModel.enableIsland()
            next()
        }
    }
    BackHandler(enabled = step > 0) { step = 0 }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        if (current == null) next() else current.openSettings(context)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(if (current == null) R.string.action_get_started else R.string.island_provider_allow))
                }
                if (current != null) {
                    TextButton(
                        onClick = {
                            HapticUtil.performUIHaptic(view)
                            next()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.mode_confirm_decline)) }
                }
            }
        },
    ) { padding ->
        AnimatedContent(targetState = step, modifier = Modifier.padding(padding), label = "onboarding") { index ->
            val permission = STEPS[index]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            ) {
                if (permission == null) {
                    Icon(
                        painter = painterResource(R.drawable.ic_island_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(180.dp)
                            .onGloballyPositioned { onLogoPlaced(it.boundsInWindow()) }
                            .graphicsLayer { alpha = logoAlpha() },
                    )
                } else {
                    Icon(
                        painter = painterResource(permission.icon),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(72.dp),
                    )
                }
                Text(
                    text = stringResource(permission?.title ?: R.string.setup_welcome_title),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(permission?.reason ?: R.string.setup_welcome_text),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = if (permission == null) TextAlign.Center else TextAlign.Start,
                )
            }
        }
    }
}
