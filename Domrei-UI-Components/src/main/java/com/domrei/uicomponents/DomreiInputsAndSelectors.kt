package com.domrei.uicomponents

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Square-rounded outlined text field (`6.dp` corner radius) matching `LauncherFloatingLabelInput`:
 * the label sits inside as a placeholder when empty and floats into a notched border gap on focus.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DomreiTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    errorText: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    onFocusChange: (Boolean) -> Unit = {},
    onDone: () -> Unit = {},
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes
    val focusRegistry = LocalDomreiFocusRegistry.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val imeInsets = WindowInsets.ime
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    val focusOwner = remember { Any() }
    var isFocused by remember { mutableStateOf(false) }
    var fieldBounds by remember { mutableStateOf<Rect?>(null) }
    var fieldSize by remember { mutableStateOf(IntSize.Zero) }
    val isError = !errorText.isNullOrBlank()

    DisposableEffect(focusRegistry) {
        onDispose { focusRegistry?.clearFocus(focusOwner) }
    }

    LaunchedEffect(isFocused) {
        if (!isFocused) return@LaunchedEffect
        snapshotFlow { imeInsets.getBottom(density) }
            .distinctUntilChanged()
            .collect {
                withFrameNanos { }
                val extraTop = with(density) { 10.dp.toPx() }
                val extraBottom = with(density) { 16.dp.toPx() }
                val targetRect = if (fieldSize.width > 0 && fieldSize.height > 0) {
                    Rect(
                        left = 0f,
                        top = -extraTop,
                        right = fieldSize.width.toFloat(),
                        bottom = fieldSize.height.toFloat() + extraBottom,
                    )
                } else {
                    null
                }
                bringIntoViewRequester.bringIntoView(targetRect)
            }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        disabledTextColor = colors.textDisabled,
        errorTextColor = colors.textPrimary,
        cursorColor = colors.accent,
        errorCursorColor = colors.error,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.borderModal,
        disabledBorderColor = colors.borderSubtle,
        errorBorderColor = colors.errorBorder,
        focusedLabelColor = colors.accent,
        unfocusedLabelColor = colors.textDim,
        disabledLabelColor = colors.textDisabled,
        errorLabelColor = colors.errorText,
        focusedPlaceholderColor = colors.textDim,
        unfocusedPlaceholderColor = colors.textDim,
        focusedTrailingIconColor = colors.textSecondary,
        unfocusedTrailingIconColor = colors.textMuted,
        errorTrailingIconColor = colors.errorText,
    )

    Column(
        modifier = modifier
            .onSizeChanged { fieldSize = it }
            .bringIntoViewRequester(bringIntoViewRequester),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            textStyle = TextStyle(
                color = if (enabled) colors.textPrimary else colors.textDisabled,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            ),
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onDone()
                },
            ),
            cursorBrush = SolidColor(if (isError) colors.error else colors.accent),
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    val bounds = coords.boundsInRoot()
                    fieldBounds = bounds
                    if (isFocused) {
                        focusRegistry?.updateBounds(focusOwner, bounds)
                    }
                }
                .onFocusChanged { focusState ->
                    isFocused = focusState.isFocused
                    if (focusState.isFocused) {
                        focusRegistry?.registerFocus(focusOwner, fieldBounds)
                    } else {
                        focusRegistry?.clearFocus(focusOwner)
                    }
                    onFocusChange(focusState.isFocused)
                },
        ) { innerTextField ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value,
                innerTextField = innerTextField,
                enabled = enabled,
                singleLine = singleLine,
                visualTransformation = VisualTransformation.None,
                interactionSource = interactionSource,
                isError = isError,
                label = if (!label.isNullOrBlank()) {
                    { Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                } else {
                    null
                },
                placeholder = if (!isFocused && placeholder.isNotEmpty()) {
                    {
                        Text(
                            text = placeholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        )
                    }
                } else {
                    null
                },
                trailingIcon = trailingContent?.let { trailing ->
                    {
                        Box(modifier = Modifier.padding(end = 6.dp)) {
                            trailing()
                        }
                    }
                },
                colors = fieldColors,
                contentPadding = PaddingValues(
                    start = 14.dp,
                    top = 10.dp,
                    end = 14.dp,
                    bottom = 10.dp,
                ),
                container = {
                    OutlinedTextFieldDefaults.Container(
                        enabled = enabled,
                        isError = isError,
                        interactionSource = interactionSource,
                        colors = fieldColors,
                        shape = shapes.control,
                    )
                },
            )
        }

        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                color = colors.errorText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Expandable selector card shell shared by [DomreiDropdownSelector] and rich dropdown managers
 * (such as the launcher's Java Runtime Manager), rendering the title, `prefix + active value`,
 * animated chevron, divider hairline, and spring-animated dropdown body.
 */
@Composable
fun DomreiDropdownCard(
    selectedValue: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    selectedPrefix: String? = null,
    enabled: Boolean = true,
    hasOptions: Boolean = true,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes

    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "domreiDropdownChevron",
    )
    val canToggle = enabled && hasOptions

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shapes.container)
            .background(if (enabled) colors.surfaceCard else colors.surfaceControlDisabled)
            .border(1.dp, if (enabled) colors.borderDefault else colors.borderSubtle, shapes.container)
            .padding(14.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = 420f,
                ),
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = if (headerAction == null) {
                Modifier
                    .fillMaxWidth()
                    .domreiPressClickable(
                        enabled = canToggle,
                        pressScale = 0.98f,
                        onClick = { onExpandedChange(!expanded) },
                    )
            } else {
                Modifier.fillMaxWidth()
            },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (!label.isNullOrBlank() || headerAction != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!label.isNullOrBlank()) {
                        Text(
                            text = label,
                            color = if (enabled) colors.textPrimary else colors.textDisabled,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (headerAction != null) {
                                        Modifier.clickable(
                                            enabled = canToggle,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { onExpandedChange(!expanded) },
                                        )
                                    } else {
                                        Modifier
                                    },
                                ),
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    if (headerAction != null) {
                        headerAction()
                    }
                }
            }

            Row(
                modifier = if (headerAction != null) {
                    Modifier
                        .fillMaxWidth()
                        .domreiPressClickable(
                            enabled = canToggle,
                            pressScale = 0.98f,
                            onClick = { onExpandedChange(!expanded) },
                        )
                } else {
                    Modifier.fillMaxWidth()
                },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = buildAnnotatedString {
                        if (!selectedPrefix.isNullOrBlank()) {
                            withStyle(
                                SpanStyle(
                                    color = if (enabled) colors.textPrimary else colors.textDisabled,
                                    fontWeight = FontWeight.Medium,
                                ),
                            ) {
                                append(selectedPrefix)
                                append(" ")
                            }
                        }
                        withStyle(
                            SpanStyle(
                                color = if (enabled) colors.accent else colors.textDisabled,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        ) {
                            append(selectedValue)
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Canvas(
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = chevronRotation },
                ) {
                    val path = Path().apply {
                        moveTo(size.width * 0.2f, size.height * 0.36f)
                        lineTo(size.width * 0.5f, size.height * 0.68f)
                        lineTo(size.width * 0.8f, size.height * 0.36f)
                    }
                    drawPath(
                        path = path,
                        color = if (enabled) colors.textSecondary else colors.textDisabled,
                        style = Stroke(
                            width = 1.8.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                expandVertically(animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f)),
            exit = fadeOut(tween(140, easing = FastOutSlowInEasing)) +
                shrinkVertically(animationSpec = tween(180, easing = FastOutSlowInEasing)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.borderSubtle),
                )
                Spacer(modifier = Modifier.height(2.dp))
                content()
            }
        }
    }
}

/** Option item row used inside [DomreiDropdownCard] and [DomreiDropdownSelector]. */
@Composable
fun DomreiDropdownOption(
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes
    val itemBg by animateColorAsState(
        targetValue = if (selected) colors.surfaceCardSelected else colors.surfaceCard.copy(alpha = 0f),
        animationSpec = tween(180),
        label = "domreiDropdownItemBg",
    )

    val clickModifier = if (onClick != null) {
        Modifier.domreiPressClickable(pressScale = 0.98f, onClick = onClick)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(clickModifier)
            .clip(shapes.control)
            .background(itemBg)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

/**
 * Unified expandable dropdown selector styled like Domrei Launcher's Renderer settings card
 * (`surfaceCard` container, `borderDefault` stroke, internal `borderSubtle` divider, and
 * `surfaceCardSelected` / `accent` highlighted active option) with square-rounded `8.dp`/`6.dp`
 * geometry.
 */
@Composable
fun DomreiDropdownSelector(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    selectedPrefix: String? = null,
    enabled: Boolean = true,
) {
    val colors = DomreiUiTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val selectedText = options.getOrNull(selectedIndex).orEmpty()

    DomreiDropdownCard(
        selectedValue = selectedText,
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
        label = label,
        selectedPrefix = selectedPrefix,
        enabled = enabled,
        hasOptions = options.isNotEmpty(),
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = index == selectedIndex
            DomreiDropdownOption(
                selected = isSelected,
                onClick = {
                    onSelect(index)
                    expanded = false
                },
            ) {
                Text(
                    text = option,
                    color = if (isSelected) colors.accent else colors.textPrimary,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
