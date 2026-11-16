package com.maverick.puddle.setup

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.maverick.puddle.R
import com.maverick.puddle.ui.theme.PuddleTheme

/**
 * The setup screen's layout. It only draws what it is given and reports the button tap.
 * It holds no state and asks Android nothing, so it can be previewed and tested alone.
 *
 * The steps for adding the widget by hand are always shown. Not every launcher can add a
 * widget from a button, and even when one can, the user may dismiss its dialog.
 *
 * @param canPinWidget whether the launcher can add a widget when asked by an app.
 */
@Composable
fun SetupContent(
    canPinWidget: Boolean,
    onAddWidget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.pet_idle_0),
            contentDescription = null, // decorative: the name follows straight after
            modifier = Modifier.size(144.dp),
        )
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
        )
        Text(
            text = stringResource(R.string.setup_intro),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )

        if (canPinWidget) {
            Button(onClick = onAddWidget) {
                Text(text = stringResource(R.string.setup_add_widget))
            }
        }

        ManualSteps(alone = !canPinWidget)
    }
}

@Composable
private fun ManualSteps(alone: Boolean) {
    Column(
        modifier = Modifier.padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(
                if (alone) R.string.setup_manual_heading_alone else R.string.setup_manual_heading_with_button,
            ),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(text = stringResource(R.string.setup_manual_step_1), style = MaterialTheme.typography.bodyMedium)
        Text(text = stringResource(R.string.setup_manual_step_2), style = MaterialTheme.typography.bodyMedium)
        Text(text = stringResource(R.string.setup_manual_step_3), style = MaterialTheme.typography.bodyMedium)
    }
}

@Preview(name = "The launcher can add the widget", showBackground = true)
@Composable
private fun SetupContentWithButtonPreview() {
    PuddleTheme {
        Surface { SetupContent(canPinWidget = true, onAddWidget = {}) }
    }
}

@Preview(name = "The launcher cannot add the widget", showBackground = true)
@Composable
private fun SetupContentManualOnlyPreview() {
    PuddleTheme {
        Surface { SetupContent(canPinWidget = false, onAddWidget = {}) }
    }
}
