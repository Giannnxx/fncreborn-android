package io.github.fncreborn.android.ui.touch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.fncreborn.android.data.TouchControlItem
import io.github.fncreborn.android.data.TouchControlType
import io.github.fncreborn.android.data.TouchMacro
import io.github.fncreborn.android.ui.theme.BeltGold
import io.github.fncreborn.android.ui.theme.GloveCrimson
import io.github.fncreborn.android.ui.theme.GloveCrimsonFocused
import io.github.fncreborn.android.ui.theme.MutedStone
import io.github.fncreborn.android.ui.theme.RingBackground
import io.github.fncreborn.android.ui.theme.RingBorder
import io.github.fncreborn.android.ui.theme.RingSurface
import io.github.fncreborn.android.ui.theme.TapeCream
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Virtual touch overlay renderer supporting:
 * - Edit mode: drag-to-move, selection highlight, scale badge up to 1000%.
 * - Play / Test mode: live multi-button presses, analog stick deflection, D-pad,
 *   and custom multi-step macro execution with live active-input HUD feedback.
 */
@Composable
fun TouchOverlayCanvas(
    controls: List<TouchControlItem>,
    macros: List<TouchMacro>,
    isEditMode: Boolean,
    selectedControlId: String? = null,
    showLiveInputHud: Boolean = true,
    modifier: Modifier = Modifier,
    onSelectControl: (String) -> Unit = {},
    onMoveControl: (String, Float, Float) -> Unit = { _, _, _ -> },
    onVirtualInputsChanged: (Set<String>) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val macrosById = remember(macros) { macros.associateBy { it.id } }

    // Active inputs tracked per source ID (manual touches + running macros)
    val manualInputs = remember { mutableStateMapOf<String, Set<String>>() }
    val macroInputs = remember { mutableStateMapOf<String, Set<String>>() }
    val macroJobs = remember { mutableMapOf<String, Job>() }
    var activeMacroName by remember { mutableStateOf<String?>(null) }

    fun combinedInputs(): Set<String> {
        val result = LinkedHashSet<String>()
        manualInputs.values.forEach { result.addAll(it) }
        macroInputs.values.forEach { result.addAll(it) }
        return result
    }

    fun notifyInputs() {
        onVirtualInputsChanged(combinedInputs())
    }

    fun stopMacro(controlId: String) {
        macroJobs.remove(controlId)?.cancel()
        macroInputs.remove(controlId)
        if (macroJobs.isEmpty()) {
            activeMacroName = null
        }
        notifyInputs()
    }

    fun triggerMacro(controlId: String, macro: TouchMacro) {
        macroJobs[controlId]?.cancel()
        val job = scope.launch {
            activeMacroName = macro.name
            do {
                for (step in macro.steps) {
                    if (!isActive) break
                    macroInputs[controlId] = step.inputs.toSet()
                    notifyInputs()
                    delay(step.holdMs.coerceAtLeast(20L))
                    macroInputs.remove(controlId)
                    notifyInputs()
                    if (step.delayAfterMs > 0L) {
                        delay(step.delayAfterMs)
                    }
                }
            } while (isActive && macro.repeatWhileHeld)
            macroInputs.remove(controlId)
            macroJobs.remove(controlId)
            if (macroJobs.isEmpty()) {
                activeMacroName = null
            }
            notifyInputs()
        }
        macroJobs[controlId] = job
    }

    DisposableEffect(isEditMode) {
        onDispose {
            macroJobs.values.forEach { it.cancel() }
            macroJobs.clear()
            manualInputs.clear()
            macroInputs.clear()
            activeMacroName = null
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val canvasWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val canvasHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        if (isEditMode) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stepX = size.width / 8f
                val stepY = size.height / 6f
                for (i in 1 until 8) {
                    drawLine(
                        color = RingBorder.copy(alpha = 0.45f),
                        start = Offset(stepX * i, 0f),
                        end = Offset(stepX * i, size.height),
                        strokeWidth = 1f
                    )
                }
                for (j in 1 until 6) {
                    drawLine(
                        color = RingBorder.copy(alpha = 0.45f),
                        start = Offset(0f, stepY * j),
                        end = Offset(size.width, stepY * j),
                        strokeWidth = 1f
                    )
                }
            }
        }

        if (!isEditMode && showLiveInputHud) {
            val active = combinedInputs()
            if (active.isNotEmpty() || activeMacroName != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = RingSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, BeltGold),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                        .testTag("touch_live_input_hud")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        if (activeMacroName != null) {
                            Text(
                                text = "MACRO: $activeMacroName",
                                style = MaterialTheme.typography.labelMedium,
                                color = GloveCrimsonFocused
                            )
                        }
                        if (active.isNotEmpty()) {
                            Text(
                                text = active.joinToString(" + "),
                                style = MaterialTheme.typography.labelMedium,
                                color = BeltGold
                            )
                        }
                    }
                }
            }
        }

        controls.forEach { item ->
            val baseDp: Dp = if (item.type.isStickOrPad) 108.dp else 56.dp
            val scaledDp = baseDp * (item.scalePercent / 100f)
            val sizePx = with(density) { scaledDp.toPx() }
            val centerX = item.xFraction * canvasWidthPx
            val centerY = item.yFraction * canvasHeightPx
            val isSelected = isEditMode && item.id == selectedControlId
            val isMacro = item.type == TouchControlType.MACRO
            val macro = if (isMacro && item.macroId != null) macrosById[item.macroId] else null

            val isPressed = manualInputs[item.id]?.isNotEmpty() == true ||
                macroInputs[item.id]?.isNotEmpty() == true

            val itemModifier = Modifier
                .offset {
                    IntOffset(
                        x = (centerX - sizePx / 2f).roundToInt(),
                        y = (centerY - sizePx / 2f).roundToInt()
                    )
                }
                .size(scaledDp)
                .alpha(item.opacityPercent / 100f)
                .testTag("touch_control_${item.id}")

            if (isEditMode) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = itemModifier
                        .pointerInput(item.id, canvasWidthPx, canvasHeightPx) {
                            detectTapGestures(
                                onTap = { onSelectControl(item.id) }
                            )
                        }
                        .pointerInput(item.id, canvasWidthPx, canvasHeightPx) {
                            detectDragGestures(
                                onDragStart = { onSelectControl(item.id) },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onMoveControl(
                                        item.id,
                                        dragAmount.x / canvasWidthPx,
                                        dragAmount.y / canvasHeightPx
                                    )
                                }
                            )
                        }
                ) {
                    TouchControlVisual(
                        item = item,
                        sizeDp = scaledDp,
                        isSelected = isSelected,
                        isPressed = false,
                        stickOffset = Offset.Zero,
                        showScaleBadge = isSelected
                    )
                }
            } else {
                when (item.type) {
                    TouchControlType.LEFT_STICK, TouchControlType.RIGHT_STICK -> {
                        var knobOffset by remember(item.id) { mutableStateOf(Offset.Zero) }
                        val prefix = if (item.type == TouchControlType.LEFT_STICK) "LS" else "RS"
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = itemModifier.pointerInput(item.id, sizePx) {
                                val maxRadius = (sizePx * 0.32f).coerceAtLeast(12f)
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val delta = offset - Offset(sizePx / 2f, sizePx / 2f)
                                        val dist = hypot(delta.x, delta.y)
                                        knobOffset = if (dist > maxRadius) {
                                            delta * (maxRadius / dist)
                                        } else {
                                            delta
                                        }
                                        manualInputs[item.id] = stickDirections(prefix, knobOffset, maxRadius)
                                        notifyInputs()
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val next = knobOffset + dragAmount
                                        val dist = hypot(next.x, next.y)
                                        knobOffset = if (dist > maxRadius) {
                                            next * (maxRadius / dist)
                                        } else {
                                            next
                                        }
                                        manualInputs[item.id] = stickDirections(prefix, knobOffset, maxRadius)
                                        notifyInputs()
                                    },
                                    onDragEnd = {
                                        knobOffset = Offset.Zero
                                        manualInputs.remove(item.id)
                                        notifyInputs()
                                    },
                                    onDragCancel = {
                                        knobOffset = Offset.Zero
                                        manualInputs.remove(item.id)
                                        notifyInputs()
                                    }
                                )
                            }
                        ) {
                            TouchControlVisual(
                                item = item,
                                sizeDp = scaledDp,
                                isSelected = false,
                                isPressed = manualInputs[item.id]?.isNotEmpty() == true,
                                stickOffset = knobOffset,
                                showScaleBadge = false
                            )
                        }
                    }

                    TouchControlType.DPAD -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = itemModifier.pointerInput(item.id, sizePx) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val activeTouch = event.changes.firstOrNull { it.pressed }
                                        if (activeTouch != null) {
                                            activeTouch.consume()
                                            val delta = activeTouch.position - Offset(sizePx / 2f, sizePx / 2f)
                                            manualInputs[item.id] = dpadDirection(delta)
                                            notifyInputs()
                                        } else if (manualInputs.containsKey(item.id)) {
                                            manualInputs.remove(item.id)
                                            notifyInputs()
                                        }
                                    }
                                }
                            }
                        ) {
                            TouchControlVisual(
                                item = item,
                                sizeDp = scaledDp,
                                isSelected = false,
                                isPressed = isPressed,
                                stickOffset = Offset.Zero,
                                showScaleBadge = false
                            )
                        }
                    }

                    TouchControlType.MACRO -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = itemModifier.pointerInput(item.id, macro) {
                                awaitPointerEventScope {
                                    var wasDown = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val isDown = event.changes.any { it.pressed }
                                        if (isDown && !wasDown) {
                                            event.changes.forEach { it.consume() }
                                            wasDown = true
                                            if (macro != null) {
                                                triggerMacro(item.id, macro)
                                            }
                                        } else if (!isDown && wasDown) {
                                            wasDown = false
                                            if (macro?.repeatWhileHeld == true) {
                                                stopMacro(item.id)
                                            }
                                        }
                                    }
                                }
                            }
                        ) {
                            TouchControlVisual(
                                item = item,
                                sizeDp = scaledDp,
                                isSelected = false,
                                isPressed = isPressed,
                                stickOffset = Offset.Zero,
                                showScaleBadge = false
                            )
                        }
                    }

                    else -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = itemModifier.pointerInput(item.id, item.type) {
                                awaitPointerEventScope {
                                    var wasDown = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val isDown = event.changes.any { it.pressed }
                                        if (isDown && !wasDown) {
                                            event.changes.forEach { it.consume() }
                                            wasDown = true
                                            manualInputs[item.id] = setOf(item.type.defaultLabel)
                                            notifyInputs()
                                        } else if (!isDown && wasDown) {
                                            wasDown = false
                                            manualInputs.remove(item.id)
                                            notifyInputs()
                                        }
                                    }
                                }
                            }
                        ) {
                            TouchControlVisual(
                                item = item,
                                sizeDp = scaledDp,
                                isSelected = false,
                                isPressed = isPressed,
                                stickOffset = Offset.Zero,
                                showScaleBadge = false
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun stickDirections(prefix: String, offset: Offset, maxRadius: Float): Set<String> {
    val threshold = maxRadius * 0.28f
    val active = LinkedHashSet<String>()
    if (offset.y < -threshold) active.add("$prefix-UP")
    if (offset.y > threshold) active.add("$prefix-DOWN")
    if (offset.x < -threshold) active.add("$prefix-LEFT")
    if (offset.x > threshold) active.add("$prefix-RIGHT")
    if (active.isEmpty()) active.add(prefix)
    return active
}

private fun dpadDirection(delta: Offset): Set<String> {
    return if (kotlin.math.abs(delta.x) > kotlin.math.abs(delta.y)) {
        if (delta.x < 0f) setOf("D-LEFT") else setOf("D-RIGHT")
    } else {
        if (delta.y < 0f) setOf("D-UP") else setOf("D-DOWN")
    }
}

@Composable
private fun TouchControlVisual(
    item: TouchControlItem,
    sizeDp: Dp,
    isSelected: Boolean,
    isPressed: Boolean,
    stickOffset: Offset,
    showScaleBadge: Boolean
) {
    val isMacro = item.type == TouchControlType.MACRO
    val borderColor = when {
        isSelected -> BeltGold
        isPressed -> BeltGold
        isMacro -> GloveCrimsonFocused
        else -> TapeCream.copy(alpha = 0.55f)
    }
    val fillColor = when {
        isPressed && isMacro -> GloveCrimson
        isPressed -> BeltGold.copy(alpha = 0.35f)
        isMacro -> GloveCrimson.copy(alpha = 0.35f)
        else -> RingSurface.copy(alpha = 0.72f)
    }

    val shape = when (item.type) {
        TouchControlType.BUTTON_LB,
        TouchControlType.BUTTON_RB,
        TouchControlType.BUTTON_LT,
        TouchControlType.BUTTON_RT,
        TouchControlType.BUTTON_BACK,
        TouchControlType.BUTTON_START,
        TouchControlType.MACRO -> RoundedCornerShape(14.dp)
        else -> CircleShape
    }

    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        Surface(
            shape = shape,
            color = fillColor,
            border = BorderStroke(if (isSelected || isPressed) 2.5.dp else 1.5.dp, borderColor),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                if (item.type == TouchControlType.LEFT_STICK || item.type == TouchControlType.RIGHT_STICK) {
                    Surface(
                        shape = CircleShape,
                        color = if (isPressed) BeltGold else TapeCream.copy(alpha = 0.35f),
                        border = BorderStroke(1.5.dp, borderColor),
                        modifier = Modifier
                            .offset { IntOffset(stickOffset.x.roundToInt(), stickOffset.y.roundToInt()) }
                            .size(sizeDp * 0.44f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (item.type == TouchControlType.LEFT_STICK) "L" else "R",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isPressed) RingBackground else TapeCream
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(4.dp)
                    ) {
                        if (isMacro) {
                            Text(
                                text = "MACRO",
                                fontSize = (9f * (item.scalePercent / 100f).coerceIn(0.8f, 3f)).sp,
                                color = BeltGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = item.label,
                            fontSize = (13f * (item.scalePercent / 100f).coerceIn(0.75f, 3.2f)).sp,
                            fontWeight = FontWeight.Bold,
                            color = TapeCream,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (showScaleBadge) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = BeltGold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
            ) {
                Text(
                    text = "${item.scalePercent}%",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = RingBackground,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}
