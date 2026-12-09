package com.domrei.launcher.ui.panels

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.domrei.launcher.ui.theme.LauncherColorTokens
import com.domrei.launcher.ui.theme.LauncherTheme
import com.domrei.uicomponents.DomreiButton
import com.domrei.uicomponents.DomreiButtonVariant
import com.domrei.uicomponents.DomreiUiTheme
import com.domrei.uicomponents.domreiPressClickable
import com.domrei.uicomponents.domreiSurface
import com.domrei.skinview.SkinAnimations
import com.domrei.skinview.SkinModel
import com.domrei.skinview.SkinViewer
import com.domrei.skinview.SkinViewerConfig
import com.domrei.launcher.*
import com.domrei.launcher.launch.*
import com.domrei.launcher.ui.components.*
import com.domrei.launcher.ui.dialogs.*
import com.domrei.launcher.ui.panels.*
import com.domrei.launcher.R

@Composable
fun RightPlayAndSkinPanel(
    instances: List<LauncherInstance>,
    selectedInstanceId: String,
    onInstanceSelect: (LauncherInstance) -> Unit,
    onAddInstanceClick: () -> Unit,
    activeUsername: String,
    isChangePanelOpen: Boolean,
    onChangeToggle: () -> Unit,
    onPlayClick: () -> Unit,
    screenWidth: Dp,
    screenHeight: Dp,
    backgroundConfig: BackgroundConfig,
    sharedTimeSeconds: State<Float>,
    modifier: Modifier = Modifier,
    blurredBackgroundLayer: GraphicsLayer? = null,
    blurredBackgroundScale: Float = 1f,
    backgroundRootOffset: Offset = Offset.Zero,
    backgroundFrameTick: () -> Int = { 0 },
    isSuspended: Boolean = false,
    activeAccount: LauncherAccount? = null,
    skinRefreshKey: Int = 0,
    onReorderInstances: (List<LauncherInstance>) -> Unit = {},
    isPlayExpandedHidden: Boolean = false,
    onPlayButtonPositioned: (Offset, IntSize) -> Unit = { _, _ -> },
) {
    val colors = LauncherTheme.colors
    // No account -> the account skin grayed out in the classic model; capes are never shown.
    val hasAccount = activeUsername.isNotBlank()
    val skin = if (hasAccount) {
        rememberAccountSkinState(activeAccount, skinRefreshKey)
    } else {
        rememberNoAccountSkin()
    }
    val cape = rememberAccountCapeState(activeAccount, skinRefreshKey)

    val activeSkinModel = activeAccount?.skinVariant ?: SkinModel.CLASSIC

    val skinConfig = remember(activeUsername, activeSkinModel) {
        SkinViewerConfig(
            model = activeSkinModel,
            animation = SkinAnimations.CoolDisplay,
            autoRotate = false,
            dragToRotate = false,
            allowPitch = false,
            pinchToZoom = false,
            doubleTapToReset = false,
            initialYaw = -22f,
            initialPitch = 5f,
            initialZoom = 1.28f,
            backgroundColor = LauncherColorTokens.TransparentArgb,
            transparentBackground = true,
            nameTag = activeUsername,
            nameTagScale = 1.15f,
        )
    }

    val panelEndPadding = 56.dp
    val playColumnWidth = 200.dp
    val playButtonHeight = 56.dp
    val playBottomPadding = 38.dp
    val uiShapes = DomreiUiTheme.shapes
    val rowSpacing = 10.dp
    val buttonShape = uiShapes.container
    val selectedInstance = remember(instances, selectedInstanceId) {
        instances.firstOrNull { it.id == selectedInstanceId } ?: instances.firstOrNull()
    }
    val selectedInstanceName = selectedInstance?.name.orEmpty()

    // Same container smoothly springs between 56dp x 56dp Change button and 300dp x full-height Instance List panel
    val resizeSpec = spring<Dp>(
        dampingRatio = 0.84f,
        stiffness = 360f,
    )
    val changeWidth by animateDpAsState(
        targetValue = if (isChangePanelOpen) 300.dp else 56.dp,
        animationSpec = resizeSpec,
        label = "changeWidth",
    )
    val changeHeight by animateDpAsState(
        targetValue = if (isChangePanelOpen) (screenHeight - 10.dp).coerceAtLeast(56.dp) else 56.dp,
        animationSpec = resizeSpec,
        label = "changeHeight",
    )
    val changeBottomPadding by animateDpAsState(
        targetValue = if (isChangePanelOpen) 5.dp else playBottomPadding,
        animationSpec = resizeSpec,
        label = "changeBottomPadding",
    )

    Row(
        modifier = modifier
            .fillMaxHeight()
            .padding(end = panelEndPadding),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(rowSpacing),
    ) {
        // Unified Change Button / Panel:
        // Closed -> 56dp x 56dp button showing only "change" icon.
        // Open   -> Resizes to 300dp width & full height showing [{icon} {instance-name}    ] list.
        Box(
            modifier = Modifier
                .padding(bottom = changeBottomPadding)
                .width(changeWidth)
                .height(changeHeight)
                .domreiPressClickable(
                    enabled = !isChangePanelOpen,
                    pressScale = 0.93f,
                    role = Role.Button,
                    onClick = onChangeToggle,
                )
                .clip(buttonShape),
            contentAlignment = Alignment.Center,
        ) {
            val density = LocalDensity.current
            val screenWidthPx = with(density) { screenWidth.roundToPx() }
            val screenHeightPx = with(density) { screenHeight.roundToPx() }
            val rightInsetPx = with(density) { (panelEndPadding + playColumnWidth + rowSpacing).roundToPx() }

            // 1. Shared Frosted Glass Backdrop Layer (samples the single blurred fullscreen background)
            FrostedGlassBackdrop(
                blurredBackgroundLayer = blurredBackgroundLayer,
                blurredBackgroundScale = blurredBackgroundScale,
                backgroundRootOffset = backgroundRootOffset,
                backgroundFrameTick = backgroundFrameTick,
                sharedTimeSeconds = sharedTimeSeconds,
                backgroundConfig = backgroundConfig,
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                fallbackOffsetX = { maxWidth ->
                    -(screenWidthPx.coerceAtLeast(maxWidth) - rightInsetPx - maxWidth)
                },
                fallbackOffsetY = { maxHeight ->
                    val changeBottomInsetPx = with(density) { changeBottomPadding.roundToPx() }
                    -(screenHeightPx.coerceAtLeast(maxHeight) - changeBottomInsetPx - maxHeight)
                },
            )

            // 2. Frosted glass outer border
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = 1.dp,
                        brush = colors.panelBorderBrush,
                        shape = buttonShape,
                    ),
            )

            // 3. Smooth Crossfade inside the resizing container (no SizeTransform so blur never glitches)
            Crossfade(
                targetState = isChangePanelOpen,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                label = "changePanelCrossfade",
            ) { panelOpen ->
                if (!panelOpen) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_change),
                            contentDescription = stringResource(R.string.action_change_instance),
                            tint = colors.iconPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                } else if (instances.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_instances),
                            contentDescription = null,
                            tint = colors.iconMuted,
                            modifier = Modifier.size(30.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.no_instances_installed),
                            color = colors.textSecondary,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        DomreiButton(
                            text = stringResource(R.string.add_instance),
                            variant = DomreiButtonVariant.PRIMARY,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                            leadingContent = {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_add),
                                    contentDescription = stringResource(R.string.add_instance),
                                    tint = colors.accent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            onClick = onAddInstanceClick,
                        )
                    }
                } else {
                    val lazyListState = rememberLazyListState()
                    val haptic = LocalHapticFeedback.current
                    val soundPlayer = LocalLauncherSoundPlayer.current
                    val reorderState = rememberReorderableState(
                        listState = lazyListState,
                        totalItemsCount = { instances.size },
                        onMove = { from, to -> onReorderInstances(instances.reorder(from, to)) },
                    )

                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top),
                    ) {
                        items(
                            count = instances.size,
                            key = { index -> instances[index].id },
                        ) { index ->
                            val instance = instances[index]
                            val isDragging = reorderState.isItemDragging(index, instance.id)
                            val itemModifier = if (isDragging) Modifier else Modifier.animateItem()

                            val isSelected = instance.id == selectedInstanceId
                            val instanceName = instance.name
                            val instanceSubtitle = if (
                                instance.loaderType == InstanceLoaderType.FABRIC &&
                                !instance.loaderVersion.isNullOrBlank()
                            ) {
                                stringResource(R.string.instance_subtitle_fabric, instance.mcVersion, instance.loaderVersion)
                            } else if (instance.loaderType == InstanceLoaderType.HORIZON) {
                                stringResource(R.string.instance_subtitle_horizon, instance.mcVersion)
                            } else {
                                stringResource(R.string.instance_subtitle_vanilla, instance.mcVersion)
                            }
                            val itemShape = uiShapes.container
                            val itemBgState = animateColorAsState(
                                targetValue = when {
                                    isDragging -> colors.surfaceCardSelected
                                    isSelected -> colors.surfaceCardSelected
                                    else -> colors.surfaceCard
                                },
                                animationSpec = tween(durationMillis = 200),
                                label = "instanceItemBg",
                            )
                            val itemBorderState = animateColorAsState(
                                targetValue = when {
                                    isDragging -> colors.accent
                                    isSelected -> colors.borderSelectedCard
                                    else -> colors.borderSubtle
                                },
                                animationSpec = tween(durationMillis = 200),
                                label = "instanceItemBorder",
                            )
                            val itemContentColor by animateColorAsState(
                                targetValue = if (isSelected) colors.accent else colors.textStrong,
                                animationSpec = tween(durationMillis = 200),
                                label = "instanceItemContent",
                            )

                            Box(
                                modifier = itemModifier
                                    .fillMaxWidth()
                                    .reorderableItem(
                                        state = reorderState,
                                        key = instance.id,
                                        index = index,
                                        enabled = instances.size > 1,
                                        haptic = haptic,
                                        soundPlayer = soundPlayer,
                                    ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .domreiPressClickable(
                                            pressScale = 0.96f,
                                            onClick = {
                                                if (!reorderState.isDragging && !reorderState.justFinishedDrag) {
                                                    onInstanceSelect(instance)
                                                }
                                            },
                                        )
                                        .domreiSurface(
                                            shape = itemShape,
                                            backgroundColor = itemBgState,
                                            borderColor = itemBorderState,
                                            borderWidth = if (isDragging) 1.5.dp else 1.dp,
                                        )
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Start,
                                ) {
                                    InstanceLoaderIcon(
                                        loaderType = instance.loaderType,
                                        contentDescription = instanceName,
                                        defaultTint = itemContentColor,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = instanceName,
                                            color = itemContentColor,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = instanceSubtitle,
                                            color = colors.white.copy(alpha = 0.52f),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right Column: 3D Skin View standing right above the Play Button
        Column(
            modifier = Modifier
                .width(playColumnWidth)
                .fillMaxHeight()
                .padding(bottom = playBottomPadding, top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .height(250.dp)
                    .aspectRatio(0.82f),
                contentAlignment = Alignment.BottomCenter,
            ) {
                SkinViewer(
                    modifier = Modifier.fillMaxSize(),
                    skin = skin,
                    cape = cape,
                    config = skinConfig,
                    paused = isSuspended,
                )
            }

            // Play Button with Real-Time Gaussian Blur + Smooth Press Bounce
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(playButtonHeight)
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) {
                            onPlayButtonPositioned(coords.positionInRoot(), coords.size)
                        }
                    }
                    .graphicsLayer {
                        alpha = if (isPlayExpandedHidden) 0f else 1f
                    }
                    .domreiPressClickable(
                        enabled = !isPlayExpandedHidden,
                        pressScale = 0.95f,
                        role = Role.Button,
                        onClick = onPlayClick,
                    )
                    .clip(buttonShape),
                contentAlignment = Alignment.Center,
            ) {
                val playDensity = LocalDensity.current
                val playScreenWidthPx = with(playDensity) { screenWidth.roundToPx() }
                val playScreenHeightPx = with(playDensity) { screenHeight.roundToPx() }
                val playEndInsetPx = with(playDensity) { panelEndPadding.roundToPx() }
                val playBottomInsetPx = with(playDensity) { playBottomPadding.roundToPx() }

                // 1. Shared Frosted Glass Backdrop Layer (samples the single blurred fullscreen background)
                FrostedGlassBackdrop(
                    blurredBackgroundLayer = blurredBackgroundLayer,
                    blurredBackgroundScale = blurredBackgroundScale,
                    backgroundRootOffset = backgroundRootOffset,
                    backgroundFrameTick = backgroundFrameTick,
                    sharedTimeSeconds = sharedTimeSeconds,
                    backgroundConfig = backgroundConfig,
                    screenWidth = screenWidth,
                    screenHeight = screenHeight,
                    fallbackOffsetX = { maxWidth ->
                        -(playScreenWidthPx.coerceAtLeast(maxWidth) - playEndInsetPx - maxWidth)
                    },
                    fallbackOffsetY = { maxHeight ->
                        -(playScreenHeightPx.coerceAtLeast(maxHeight) - playBottomInsetPx - maxHeight)
                    },
                )

                // 2. Frosted glass outer border (matching the switch version button)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = 1.dp,
                            brush = colors.panelBorderBrush,
                            shape = buttonShape,
                        ),
                )

                // 3. Sharp Foreground "PLAY" Text + Fancy AnimatedContent Instance Name below "PLAY"
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.action_play),
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp,
                        ),
                    )
                    AnimatedContent(
                        targetState = selectedInstanceName.ifEmpty { stringResource(R.string.no_instance_selected) },
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                                slideInVertically(
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 400f),
                                    initialOffsetY = { fullHeight -> fullHeight },
                                ) +
                                scaleIn(initialScale = 0.90f, animationSpec = tween(200)))
                                .togetherWith(
                                    fadeOut(animationSpec = tween(150, easing = FastOutSlowInEasing)) +
                                        slideOutVertically(
                                            animationSpec = tween(160, easing = FastOutSlowInEasing),
                                            targetOffsetY = { fullHeight -> -fullHeight },
                                        ) +
                                        scaleOut(targetScale = 0.90f, animationSpec = tween(150)),
                                )
                                .using(SizeTransform(clip = false))
                        },
                        label = "instanceNameAnimatedContent",
                    ) { name ->
                        Text(
                            text = name,
                            color = colors.textSubtle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
