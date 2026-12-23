package com.sameerasw.island.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameerasw.island.R
import com.sameerasw.island.bridge.EssentialsBridge
import com.sameerasw.island.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_BRIEF_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_DURATION_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_INTERACTIONS_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_MEDIA_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_NOTIFICATIONS_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_PLACEMENT_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_VISUALS_FEATURE_ID
import com.sameerasw.island.ui.features.display.IslandBehaviorSettingsUI
import com.sameerasw.island.ui.features.display.IslandBriefSettingsUI
import com.sameerasw.island.ui.features.display.IslandDurationSettingsUI
import com.sameerasw.island.ui.features.display.IslandInteractionsSettingsUI
import com.sameerasw.island.ui.features.display.IslandMediaSettingsUI
import com.sameerasw.island.ui.features.display.IslandNotificationSettingsUI
import com.sameerasw.island.ui.features.display.IslandPlacementSettingsUI
import com.sameerasw.island.ui.features.display.IslandSettingsUI
import com.sameerasw.island.ui.features.display.IslandVisualsSettingsUI
import com.sameerasw.island.utils.IslandPermission
import com.sameerasw.island.viewmodels.IslandViewModel

private const val PAGE_HOME = "home"
private const val PAGE_APP_SETTINGS = "settings"
private const val PAGE_PERMISSIONS = "permissions"
private const val PAGE_ABOUT = "about"

private fun parentOf(page: String): String =
    if (page == PAGE_PERMISSIONS || page == PAGE_ABOUT) PAGE_APP_SETTINGS else PAGE_HOME

private fun depthOf(page: String): Int = when (page) {
    PAGE_HOME -> 0
    PAGE_PERMISSIONS, PAGE_ABOUT -> 2
    else -> 1
}

private fun titleOf(page: String): Int = when (page) {
    ISLAND_PLACEMENT_FEATURE_ID -> R.string.island_section_placement
    ISLAND_VISUALS_FEATURE_ID -> R.string.island_section_visuals
    ISLAND_DURATION_FEATURE_ID -> R.string.island_section_duration
    ISLAND_BEHAVIOR_FEATURE_ID -> R.string.island_section_behavior
    ISLAND_INTERACTIONS_FEATURE_ID -> R.string.island_section_interactions
    ISLAND_NOTIFICATIONS_FEATURE_ID -> R.string.island_section_notifications
    ISLAND_MEDIA_FEATURE_ID -> R.string.duo_show_media_title
    ISLAND_BRIEF_FEATURE_ID -> R.string.island_brief_title
    PAGE_APP_SETTINGS -> R.string.label_settings
    PAGE_PERMISSIONS -> R.string.settings_section_permissions
    PAGE_ABOUT -> R.string.about_title
    else -> R.string.app_name
}

@Composable
fun IslandNavHost(viewModel: IslandViewModel = viewModel()) {
    val context = LocalContext.current
    var onboarding by rememberSaveable { mutableStateOf(!viewModel.isOnboardingDone()) }
    var page by rememberSaveable { mutableStateOf(PAGE_HOME) }
    val pages = rememberSaveableStateHolder()

    LifecycleResumeEffect(viewModel) {
        viewModel.reload()
        viewModel.refreshPermissions()
        EssentialsBridge.connect()
        onPauseOrDispose {}
    }

    if (onboarding) {
        OnboardingScreen(
            viewModel = viewModel,
            onFinish = {
                viewModel.finishOnboarding()
                onboarding = false
            },
        )
        return
    }

    val goBack = {
        pages.removeState(page)
        page = parentOf(page)
    }
    BackHandler(enabled = page != PAGE_HOME, onBack = goBack)

    val canPreview = viewModel.isIslandEnabled.value && viewModel.has(IslandPermission.ACCESSIBILITY)
    val onPreview = { viewModel.triggerIslandPreview(context) }

    AnimatedContent(
        targetState = page,
        transitionSpec = {
            val direction = if (depthOf(targetState) >= depthOf(initialState)) 1 else -1
            (slideInHorizontally { direction * it / 6 } + fadeIn()) togetherWith
                (slideOutHorizontally { -direction * it / 6 } + fadeOut())
        },
        label = "page",
    ) { current ->
        pages.SaveableStateProvider(current) {
            SettingsPage(
                title = stringResource(titleOf(current)),
                onBack = goBack.takeIf { current != PAGE_HOME },
                onSettings = { page = PAGE_APP_SETTINGS }.takeIf { current == PAGE_HOME },
                onPreview = onPreview.takeIf {
                    canPreview && current != PAGE_APP_SETTINGS && current != PAGE_PERMISSIONS && current != PAGE_ABOUT
                },
            ) {
                when (current) {
                    PAGE_HOME -> IslandSettingsUI(viewModel, onOpenPage = { page = it })
                    ISLAND_PLACEMENT_FEATURE_ID -> IslandPlacementSettingsUI(viewModel)
                    ISLAND_VISUALS_FEATURE_ID -> IslandVisualsSettingsUI(viewModel)
                    ISLAND_DURATION_FEATURE_ID -> IslandDurationSettingsUI(viewModel)
                    ISLAND_BEHAVIOR_FEATURE_ID -> IslandBehaviorSettingsUI(viewModel)
                    ISLAND_INTERACTIONS_FEATURE_ID -> IslandInteractionsSettingsUI(viewModel)
                    ISLAND_NOTIFICATIONS_FEATURE_ID -> IslandNotificationSettingsUI(viewModel)
                    ISLAND_MEDIA_FEATURE_ID -> IslandMediaSettingsUI(viewModel)
                    ISLAND_BRIEF_FEATURE_ID -> IslandBriefSettingsUI(viewModel)
                    PAGE_APP_SETTINGS -> AppSettingsContent(
                        viewModel = viewModel,
                        onOpenPermissions = { page = PAGE_PERMISSIONS },
                        onOpenAbout = { page = PAGE_ABOUT },
                    )
                    PAGE_PERMISSIONS -> PermissionsContent(viewModel)
                    PAGE_ABOUT -> AboutContent()
                }
            }
        }
    }
}
