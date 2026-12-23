package com.sameerasw.island.plugins.notifications

import androidx.compose.runtime.mutableStateMapOf

data class SummaryChip(val icon: Int, val label: Int, val count: Int, val urgent: Boolean = false)

data class ShadeSummary(val text: String, val chips: List<SummaryChip>, val stale: Boolean, val ai: Boolean = false)

object ShadeSummaries {
    val summaries = mutableStateMapOf<String, ShadeSummary>()
}
