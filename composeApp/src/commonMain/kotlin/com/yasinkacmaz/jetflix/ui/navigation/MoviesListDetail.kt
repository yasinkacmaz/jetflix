package com.yasinkacmaz.jetflix.ui.navigation

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDragHandle
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.PaneExpansionAnchor
import androidx.compose.material3.adaptive.layout.PaneExpansionState
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldScope
import androidx.compose.material3.adaptive.layout.rememberPaneExpansionState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import jetflix.composeapp.generated.resources.Res
import jetflix.composeapp.generated.resources.movie
import jetflix.composeapp.generated.resources.no_movie_selected
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val MIN_LIST_PROPORTION = 0.3f
private const val MAX_LIST_PROPORTION = 0.7f

/**
 * Expansion state of the movies list-detail scene. Dragging is clamped so the list keeps between 30% and 70%
 * of [scaffoldWidth].
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun rememberMoviesPaneExpansionState(scaffoldWidth: () -> Int): PaneExpansionState {
    var trackedProportion by remember { mutableFloatStateOf(0.35f) }
    val expansionState = rememberPaneExpansionState(
        anchors = (3..7).map { PaneExpansionAnchor.Proportion(it / 10f) },
        initialAnchoredIndex = 0,
        consumeDragDelta = { delta ->
            val width = scaffoldWidth()
            if (width <= 0) return@rememberPaneExpansionState delta
            val newProportion = (trackedProportion + delta / width).coerceIn(MIN_LIST_PROPORTION, MAX_LIST_PROPORTION)
            val consumed = newProportion - trackedProportion
            trackedProportion = newProportion
            consumed * width
        },
    )

    val currentAnchor = expansionState.currentAnchor
    LaunchedEffect(currentAnchor) {
        if (currentAnchor is PaneExpansionAnchor.Proportion) {
            trackedProportion = currentAnchor.proportion
        }
    }
    return expansionState
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
val MoviesPaneExpansionDragHandle: @Composable ThreePaneScaffoldScope.(PaneExpansionState) -> Unit = { state ->
    val interactionSource = remember { MutableInteractionSource() }
    VerticalDragHandle(
        modifier = Modifier.paneExpansionDraggable(
            state = state,
            minTouchTargetSize = 24.dp,
            interactionSource = interactionSource,
        ),
        interactionSource = interactionSource,
    )
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
val NoMovieSelectedPane: @Composable ThreePaneScaffoldScope.() -> Unit = {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painter = painterResource(Res.drawable.movie),
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.no_movie_selected),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
