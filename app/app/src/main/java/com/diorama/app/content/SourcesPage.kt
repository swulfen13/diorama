package com.diorama.app.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.diorama.app.R
import com.diorama.app.scene.ScenePlan
import com.diorama.app.scene.ScenePlanResult
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text

/** Second window: the current plan's title, origin and the sources behind the scene. */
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
    plan.sources.forEach { source ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = source.title, style = PicoTheme.typography.titleSmall, color = PicoTheme.colorScheme.labelPrimary)
            if (source.detail.isNotBlank()) {
                Text(text = source.detail, style = PicoTheme.typography.bodyMedium, color = PicoTheme.colorScheme.labelSecondary)
            }
            if (source.url.isNotBlank()) {
                Text(text = source.url, style = PicoTheme.typography.bodySmall, color = PicoTheme.colorScheme.labelTertiary)
            }
        }
    }
}
