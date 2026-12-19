package com.diorama.app.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.diorama.app.R
import com.diorama.app.plan.PlanOrigin
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonChip
import com.pico.spatial.ui.design.CircularProgressIndicator
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField

/** Question box: type a question (or tap a suggestion) and the diorama is rebuilt from the answer. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestionPanel(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val status by PlanStore.status.collectAsState()
    var question by rememberSaveable { mutableStateOf("") }
    val loading = status is AskStatus.Loading
    val ask = { q: String ->
        question = q
        PlanStore.ask(context, q)
    }
    val suggestions = listOf(
        stringResource(R.string.suggestion_austerlitz),
        stringResource(R.string.suggestion_mary_celeste),
        stringResource(R.string.suggestion_pompeii),
        stringResource(R.string.suggestion_troy),
        stringResource(R.string.suggestion_titanic),
        stringResource(R.string.suggestion_hannibal),
        stringResource(R.string.suggestion_apollo),
        stringResource(R.string.suggestion_endurance),
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextField(
                value = question,
                onValueChange = { question = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text(text = stringResource(R.string.question_placeholder)) },
                singleLine = true,
                enabled = !loading,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { if (!loading) ask(question) }),
            )
            Button(onClick = { ask(question) }, enabled = !loading && question.isNotBlank()) {
                Text(text = stringResource(R.string.build_diorama))
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.try_label),
                modifier = Modifier.align(Alignment.CenterVertically),
                style = PicoTheme.typography.labelMedium,
                color = PicoTheme.colorScheme.labelTertiary,
            )
            suggestions.forEach { suggestion ->
                ButtonChip(label = { Text(text = suggestion) }, onClick = { if (!loading) ask(suggestion) })
            }
        }
        AskStatusLine(status)
    }
}

@Composable
private fun AskStatusLine(status: AskStatus) {
    when (status) {
        AskStatus.Idle -> Unit
        is AskStatus.Loading -> Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(R.string.building_scene),
                style = PicoTheme.typography.bodySmall,
                color = PicoTheme.colorScheme.labelSecondary,
            )
        }
        is AskStatus.Answered -> {
            val note = when (status.origin) {
                PlanOrigin.LIVE -> stringResource(R.string.live_scene)
                PlanOrigin.OFFLINE_NO_PROXY -> stringResource(R.string.offline_no_proxy)
                PlanOrigin.OFFLINE_PROXY_FAILED -> stringResource(R.string.offline_proxy_failed)
                PlanOrigin.CURATED -> stringResource(R.string.curated_scene)
            }
            Text(
                text = note,
                style = PicoTheme.typography.bodySmall,
                color = PicoTheme.colorScheme.labelTertiary,
            )
        }
    }
}
