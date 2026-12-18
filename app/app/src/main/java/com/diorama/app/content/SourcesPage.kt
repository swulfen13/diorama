package com.diorama.app.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.diorama.app.R
import com.diorama.app.scene.Citations
import com.diorama.app.scene.FactStatus
import com.diorama.app.scene.ScenePlan
import com.diorama.app.scene.ScenePlanResult
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text

/**
 * Second window: the current plan's title and origin, a legend of the four fact statuses, the fact check
 * (claims with status chips and source markers) and the numbered sources with their status.
 */
@Composable
fun SourcesPage() {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.sources_title),
            style = PicoTheme.typography.titleLarge,
            color = PicoTheme.colorScheme.labelPrimary,
        )
        when (val result = rememberScenePlan()) {
            is ScenePlanResult.Valid -> PlanSources(result.plan)
            is ScenePlanResult.Invalid -> Text(
                text = stringResource(R.string.plan_invalid),
                style = PicoTheme.typography.bodyMedium,
                color = PicoTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun PlanSources(plan: ScenePlan) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = plan.title, style = PicoTheme.typography.titleMedium, color = PicoTheme.colorScheme.labelPrimary)
        if (plan.origin.isNotBlank()) {
            Text(text = plan.origin, style = PicoTheme.typography.bodySmall, color = PicoTheme.colorScheme.labelTertiary)
        }
    }
    StatusLegend()
    if (plan.claims.isNotEmpty()) {
        SectionTitle(stringResource(R.string.fact_check_title))
        plan.claims.forEach { claim ->
            StatusRow(FactStatus.fromId(claim.status) ?: FactStatus.DEFAULT) {
                Text(
                    text = Citations.cite(plan, claim.text, claim.sourceIds),
                    style = PicoTheme.typography.bodyMedium,
                    color = PicoTheme.colorScheme.labelPrimary,
                )
            }
        }
    }
    if (plan.sources.isNotEmpty()) {
        SectionTitle(stringResource(R.string.sources_list_title))
        plan.sources.forEachIndexed { i, source ->
            StatusRow(FactStatus.fromId(source.status) ?: FactStatus.DEFAULT) {
                Text(
                    text = "[${i + 1}] ${source.title}",
                    style = PicoTheme.typography.titleSmall,
                    color = PicoTheme.colorScheme.labelPrimary,
                )
                if (source.detail.isNotBlank()) {
                    Text(text = source.detail, style = PicoTheme.typography.bodyMedium, color = PicoTheme.colorScheme.labelSecondary)
                }
                if (source.url.isNotBlank()) {
                    Text(text = source.url, style = PicoTheme.typography.bodySmall, color = PicoTheme.colorScheme.labelTertiary)
                }
            }
        }
    }
}

/** What the four chips mean, two per row. */
@Composable
private fun StatusLegend() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FactStatus.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { status ->
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FactStatusChip(status)
                        Text(
                            text = stringResource(status.explanationRes),
                            style = PicoTheme.typography.labelSmall,
                            color = PicoTheme.colorScheme.labelSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = PicoTheme.typography.titleSmall,
        color = PicoTheme.colorScheme.labelTertiary,
        modifier = Modifier.padding(top = 4.dp),
    )
}

/** A status chip in a fixed-width column, then the statement or source. */
@Composable
private fun StatusRow(status: FactStatus, content: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Box(modifier = Modifier.width(92.dp).padding(top = 2.dp)) { FactStatusChip(status) }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { content() }
    }
}
