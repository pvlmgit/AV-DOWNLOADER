package com.pvlm.av.downloader.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pvlm.av.downloader.ui.theme.LocalOneUIExtras

val OneUIEasing = CubicBezierEasing(0.22f, 0.25f, 0.00f, 1.00f)

@Composable
fun OneUIGroupTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 17.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 8.dp, bottom = 8.dp),
    )
}

@Composable
fun OneUIGroupCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface),
        content = { content() },
    )
}

fun oneUILazyItemShape(index: Int, lastIndex: Int): RoundedCornerShape {
    val top = if (index == 0) 18.dp else 0.dp
    val bottom = if (index == lastIndex) 18.dp else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/** Rich iOS-style rubber-band overscroll bounce */
fun Modifier.iosRubberBand(maxOffsetPx: Float = 180f): Modifier = composed {
    var targetOffset by remember { mutableFloatStateOf(0f) }
    val animatedOffset by
        animateFloatAsState(
            targetValue = targetOffset,
            animationSpec =
                spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            label = "rubberBand",
        )
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    val resistance = 1f - (kotlin.math.abs(targetOffset) / (maxOffsetPx * 1.35f)).coerceIn(0f, 0.75f)
                    targetOffset = (targetOffset + available.y * 0.48f * resistance).coerceIn(-maxOffsetPx, maxOffsetPx)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                targetOffset = 0f
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                targetOffset = 0f
                return Velocity.Zero
            }
        }
    }
    this.nestedScroll(connection).graphicsLayer { translationY = animatedOffset }
}

@Composable
fun OneUIConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Confirm",
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = title,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = message,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = {
                            onConfirm()
                            onDismiss()
                        },
                        shape = CircleShape,
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor =
                                    if (isDestructive) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(confirmLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun OneUIPaginationBar(
    currentPage: Int,
    totalPages: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    if (totalPages <= 1) return
    val extras = LocalOneUIExtras.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier.clip(RoundedCornerShape(999.dp))
                    .background(if (currentPage > 0) extras.accentSoft else MaterialTheme.colorScheme.surface)
                    .clickable(enabled = currentPage > 0, onClick = onPrev)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Prev",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color =
                    if (currentPage > 0) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            )
        }
        Text(
            text = "Page ${currentPage + 1} / $totalPages",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Box(
            modifier =
                Modifier.clip(RoundedCornerShape(999.dp))
                    .background(
                        if (currentPage < totalPages - 1) extras.accentSoft
                        else MaterialTheme.colorScheme.surface
                    )
                    .clickable(enabled = currentPage < totalPages - 1, onClick = onNext)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Next",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color =
                    if (currentPage < totalPages - 1) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            )
        }
    }
}

@Composable
fun OneUIFloatingPaginationFab(
    currentPage: Int,
    totalPages: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (totalPages <= 1) return
    val haptic = LocalHapticFeedback.current
    val extras = LocalOneUIExtras.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extras.glassBorder),
        shadowElevation = 10.dp,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(
                modifier =
                    Modifier.size(34.dp)
                        .clip(CircleShape)
                        .background(if (currentPage > 0) extras.accentSoft else Color.Transparent)
                        .clickable(enabled = currentPage > 0) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPrev()
                        },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.ChevronLeft,
                    contentDescription = "Previous page",
                    tint =
                        if (currentPage > 0) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = "${currentPage + 1}/$totalPages",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            Box(
                modifier =
                    Modifier.size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (currentPage < totalPages - 1) extras.accentSoft else Color.Transparent
                        )
                        .clickable(enabled = currentPage < totalPages - 1) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNext()
                        },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = "Next page",
                    tint =
                        if (currentPage < totalPages - 1) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun OneUIRow(
    title: String,
    icon: @Composable () -> Unit = {},
    subtitle: String? = null,
    trailing: @Composable () -> Unit = { OneUIChevron() },
    isLast: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val extras = LocalOneUIExtras.current
    val haptic = LocalHapticFeedback.current
    Box {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .then(
                        if (onClick != null)
                            Modifier.clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClick()
                            }
                        else Modifier
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) { icon() }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            trailing()
        }
        if (!isLast) {
            Box(
                modifier =
                    Modifier.align(Alignment.BottomStart)
                        .padding(start = 54.dp)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(extras.divider)
            )
        }
    }
}

@Composable
fun OneUIChevron() {
    Icon(
        imageVector = Icons.Outlined.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.size(18.dp),
    )
}

@Composable
fun OneUISwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val extras = LocalOneUIExtras.current
    val haptic = LocalHapticFeedback.current
    val trackColor by
        animateColorAsState(
            targetValue = if (checked) MaterialTheme.colorScheme.primary else extras.switchOff,
            animationSpec = tween(200, easing = OneUIEasing),
            label = "oneui-switch-track",
        )
    val thumbOffset by
        animateDpAsState(
            targetValue = if (checked) 20.dp else 2.dp,
            animationSpec = tween(220, easing = OneUIEasing),
            label = "oneui-switch-thumb",
        )
    Box(
        modifier =
            Modifier.size(width = 52.dp, height = 32.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(trackColor)
                .clickable(role = Role.Switch) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(!checked)
                }
    ) {
        Box(
            modifier =
                Modifier.offset(x = thumbOffset, y = 2.dp)
                    .size(28.dp)
                    .shadow(1.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
        )
    }
}

data class OneUITabItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

@Composable
fun OneUIFloatingTabBar(
    items: List<OneUITabItem>,
    currentRoute: String,
    onSelect: (String) -> Unit,
    badgeCounts: Map<String, Int> = emptyMap(),
    modifier: Modifier = Modifier,
) {
    val extras = LocalOneUIExtras.current
    val haptic = LocalHapticFeedback.current
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 48.dp, vertical = 14.dp)
                .height(68.dp)
                .shadow(8.dp, RoundedCornerShape(999.dp), clip = false)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                .border(1.dp, extras.glassBorder, RoundedCornerShape(999.dp))
    ) {
        Row(
            modifier = Modifier.matchParentSize().padding(horizontal = 5.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val selected = currentRoute == item.route
                val badge = badgeCounts[item.route] ?: 0
                val pillBg by
                    animateColorAsState(
                        targetValue = if (selected) extras.accentSoft else Color.Transparent,
                        animationSpec = tween(200, easing = OneUIEasing),
                        label = "tabPill",
                    )
                val tint by
                    animateColorAsState(
                        targetValue =
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(200, easing = OneUIEasing),
                        label = "tabTint",
                    )
                Column(
                    modifier =
                        Modifier.weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(pillBg)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(item.route)
                            },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.icon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier.size(22.dp),
                        )
                        if (badge > 0) {
                            Box(
                                modifier =
                                    Modifier.offset(x = 8.dp, y = (-4).dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .padding(horizontal = 4.5.dp, vertical = 0.5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (badge > 99) "99+" else "$badge",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 11.sp,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                    Text(
                        text = item.label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                        lineHeight = 12.sp,
                        maxLines = 1,
                        color = tint,
                    )
                }
            }
        }
    }
}
