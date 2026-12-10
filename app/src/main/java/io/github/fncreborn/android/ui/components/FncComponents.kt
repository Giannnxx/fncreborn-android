package io.github.fncreborn.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.fncreborn.android.R
import io.github.fncreborn.android.ui.theme.BeltGold
import io.github.fncreborn.android.ui.theme.GloveCrimson
import io.github.fncreborn.android.ui.theme.GloveCrimsonFocused
import io.github.fncreborn.android.ui.theme.MutedStone
import io.github.fncreborn.android.ui.theme.RingBackground
import io.github.fncreborn.android.ui.theme.RingBorder
import io.github.fncreborn.android.ui.theme.RingSurface
import io.github.fncreborn.android.ui.theme.RingSurfaceFocused
import io.github.fncreborn.android.ui.theme.TapeCream

@Composable
fun FncHeroHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    showHeroBackdrop: Boolean = true
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(RingSurface)
    ) {
        if (showHeroBackdrop) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_ring_1796878932349),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.42f)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                RingBackground.copy(alpha = 0.92f),
                                RingBackground.copy(alpha = 0.65f),
                                RingBackground.copy(alpha = 0.85f)
                            )
                        )
                    )
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, BeltGold.copy(alpha = 0.7f)),
                color = Color(0xFF181617),
                modifier = Modifier.size(64.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_launcher_glove_1796878932151),
                    contentDescription = stringResource(R.string.cd_app_icon),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.displaySmall,
                    color = TapeCream
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedStone
                )
            }
        }
    }
}

@Composable
fun FncSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 6.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BeltGold,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.titleSmall,
            color = BeltGold
        )
    }
}

@Composable
fun FncActionButton(
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val highlighted = enabled && (focused || pressed)

    val containerColor by animateColorAsState(
        targetValue = when {
            !enabled && primary -> GloveCrimson.copy(alpha = 0.4f)
            !enabled -> RingSurface.copy(alpha = 0.5f)
            primary && highlighted -> GloveCrimsonFocused
            primary -> GloveCrimson
            highlighted -> RingSurfaceFocused
            else -> RingSurface
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "button_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (highlighted) BeltGold else if (primary) GloveCrimsonFocused.copy(alpha = 0.3f) else RingBorder,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "button_border"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (highlighted) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = if (primary) 58.dp else 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = BeltGold.copy(alpha = 0.35f)),
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .alpha(if (enabled) 1f else 0.5f)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TapeCream,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (primary) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = TapeCream,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun FncSettingRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    highlightBorder: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val highlighted = enabled && (focused || pressed || highlightBorder)

    val containerColor by animateColorAsState(
        targetValue = when {
            !enabled -> RingSurface.copy(alpha = 0.45f)
            highlighted -> RingSurfaceFocused
            else -> RingSurface
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "row_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (highlighted) BeltGold else RingBorder,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "row_border"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (highlighted) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = BeltGold.copy(alpha = 0.25f)),
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .alpha(if (enabled) 1f else 0.45f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MutedStone,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TapeCream,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    color = BeltGold,
                    textAlign = TextAlign.End
                )
            }
            if (!note.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedStone
                )
            }
        }
    }
}
