package com.maverick.puddle.setup

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.maverick.puddle.R
import com.maverick.puddle.ui.theme.PuddleTheme
import com.maverick.puddle.widget.Pet
import kotlinx.coroutines.launch

@Composable
fun SetupContent(
    canPinWidget: Boolean,
    onAddWidget: (Pet) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState { Pet.entries.size }
    val pet = Pet.entries[pagerState.currentPage]
    val petName = stringResource(pet.displayName)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PetPager(pagerState)
        Text(text = petName, style = MaterialTheme.typography.headlineLarge)
        PageDots(selected = pagerState.currentPage)

        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.setup_intro),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )

            if (canPinWidget) {
                Button(onClick = { onAddWidget(pet) }) {
                    Text(text = stringResource(R.string.setup_add_widget, petName))
                }
            }

            ManualSteps(alone = !canPinWidget)
        }
    }
}

@Composable
private fun PetPager(state: PagerState) {
    val pageWidth = 220.dp
    val scope = rememberCoroutineScope()

    BoxWithConstraints {
        HorizontalPager(
            state = state,
            pageSize = PageSize.Fixed(pageWidth),
            // Centres the pet in view, which leaves room for its neighbours to peek in.
            contentPadding = PaddingValues(horizontal = ((maxWidth - pageWidth) / 2).coerceAtLeast(0.dp)),
        ) { page ->
            Image(
                painter = painterResource(Pet.entries[page].portrait),
                contentDescription = stringResource(Pet.entries[page].displayName),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(192.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .selectable(selected = page == state.currentPage) {
                        scope.launch { state.animateScrollToPage(page) }
                    },
            )
        }
    }
}

@Composable
private fun PageDots(selected: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pet.entries.indices.forEach { index ->
            val colour = if (index == selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            Box(
                Modifier
                    .size(8.dp)
                    .background(colour, CircleShape),
            )
        }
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
