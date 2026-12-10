package io.github.fncreborn.android.ui.controls

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.fncreborn.android.R
import io.github.fncreborn.android.ui.components.FncActionButton
import io.github.fncreborn.android.ui.components.FncHeroHeader
import io.github.fncreborn.android.ui.components.FncSectionHeader
import io.github.fncreborn.android.ui.components.FncSettingRow
import io.github.fncreborn.android.ui.theme.BeltGold
import io.github.fncreborn.android.ui.theme.GloveCrimson
import io.github.fncreborn.android.ui.theme.RingBackground
import io.github.fncreborn.android.ui.theme.RingBorder
import io.github.fncreborn.android.ui.theme.RingSurface
import io.github.fncreborn.android.ui.theme.TapeCream

@Composable
fun ControlsScreen(
    viewModel: ControlsViewModel,
    onDone: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.reload()
    }

    BackHandler {
        if (!viewModel.cancelListening()) {
            onDone()
        }
    }

    val isListening = state.listeningIndex >= 0

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(RingBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = {
                            if (!viewModel.cancelListening()) {
                                onDone()
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("controls_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TapeCream
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.controls_title).uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TapeCream
                    )
                }
            }

            item {
                FncHeroHeader(
                    title = stringResource(R.string.controls_title),
                    subtitle = stringResource(R.string.controls_subtitle),
                    showHeroBackdrop = false
                )
            }

            item {
                val hintText = when {
                    state.errorMessage.isNotEmpty() -> state.errorMessage
                    state.listeningLabel != null -> stringResource(
                        R.string.controls_hint_listening,
                        state.listeningLabel!!
                    )
                    else -> stringResource(R.string.controls_hint_idle)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RingSurface,
                    border = BorderStroke(
                        width = if (isListening) 2.dp else 1.dp,
                        color = when {
                            state.errorMessage.isNotEmpty() -> GloveCrimson
                            isListening -> BeltGold
                            else -> RingBorder
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("controls_hint_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Gamepad,
                            contentDescription = stringResource(R.string.cd_gamepad),
                            tint = if (isListening) BeltGold else TapeCream,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = hintText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TapeCream
                        )
                    }
                }
            }

            item {
                FncSectionHeader(
                    title = stringResource(R.string.controls_section_layout),
                    icon = Icons.Rounded.SportsEsports
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FncActionButton(
                        label = stringResource(R.string.controls_xbox_layout),
                        onClick = { viewModel.applyXboxLayout() },
                        testTag = "controls_xbox_layout_button"
                    )
                    FncActionButton(
                        label = stringResource(R.string.controls_nintendo_layout),
                        onClick = { viewModel.applyNintendoLayout() },
                        testTag = "controls_nintendo_layout_button"
                    )
                }
            }

            item {
                FncSectionHeader(title = stringResource(R.string.controls_section_buttons))
            }

            itemsIndexed(state.rows, key = { _, item -> item.key }) { index, row ->
                FncSettingRow(
                    label = "Game ${row.label}",
                    value = if (row.isListening) "press a button…" else "controller ${row.mappedPhysicalLabel}",
                    highlightBorder = row.isListening,
                    onClick = { viewModel.startListening(index) },
                    testTag = "control_row_${row.key}"
                )
            }

            item {
                Spacer(modifier = Modifier.padding(top = 8.dp))
                FncActionButton(
                    label = stringResource(R.string.action_done),
                    onClick = onDone,
                    primary = true,
                    icon = Icons.Rounded.Check,
                    testTag = "controls_done_button"
                )
            }
        }

        if (isListening) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.changes.any { it.pressed && !it.previousPressed }) {
                                    event.changes.forEach { it.consume() }
                                    viewModel.cancelListening()
                                }
                            }
                        }
                    }
                    .testTag("controls_listening_cancel_overlay")
            )
        }
    }
}
