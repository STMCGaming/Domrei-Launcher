package com.domrei.launcher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.domrei.launcher.ui.components.ControlEditorCanvas
import com.domrei.launcher.ui.components.ControlElementPropertiesDialog
import com.domrei.launcher.ui.components.ControlToolboxDockMath
import com.domrei.launcher.ui.components.ControlToolboxOverlay
import com.domrei.launcher.ui.components.DomreiActionButtonIcon
import com.domrei.launcher.ui.components.FullScreenBlurDialog
import com.domrei.launcher.ui.components.SmoothTabSwitchEasing
import com.domrei.launcher.ui.components.ToolboxAnchor
import com.domrei.launcher.ui.components.ToolboxEdge
import com.domrei.launcher.ui.dialogs.AccentColorPickerDialogContent
import com.domrei.launcher.ui.theme.DomreiLauncherTheme
import com.domrei.launcher.ui.theme.LauncherTheme
import com.domrei.uicomponents.DomreiButton
import com.domrei.uicomponents.DomreiButtonVariant
import com.domrei.uicomponents.DomreiDivider
import com.domrei.uicomponents.DomreiDropdownOption
import com.domrei.uicomponents.DomreiLabeledSlider
import com.domrei.uicomponents.DomreiSwitchRow
import com.domrei.uicomponents.DomreiUiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Control layer editor screen opened from Controls settings via a fullscreen expand transition.
 * Displays an empty solid black editing canvas alongside the HyperOS/Samsung-style 4-edge
 * dockable side toolbox.
 */
class ControlLayoutEditorActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureFullScreenWithCutout()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }

        val initialLayoutId = intent?.getStringExtra(EXTRA_LAYOUT_ID).orEmpty()
        val initialLayoutName = intent?.getStringExtra(EXTRA_LAYOUT_NAME).orEmpty()
        val accentColor = AppearancePreferences(this).loadAccentColor()
        val editorPreferences = ControlEditorPreferences(this)
        val initialEditorSettings = editorPreferences.loadSettings()
        val initialAnchor = loadSavedToolboxAnchor()
        val layoutStore = ControlLayoutStore(this)

        setContent {
            var toolboxAnchor by remember { mutableStateOf(initialAnchor) }
            var isToolboxExpanded by remember { mutableStateOf(false) }
            var isLayoutDialogOpen by remember { mutableStateOf(false) }
            var isSettingsDialogOpen by remember { mutableStateOf(false) }
            var isBgColorPickerOpen by remember { mutableStateOf(false) }
            var editorSettings by remember { mutableStateOf(initialEditorSettings) }
            var isDismissingEditor by remember { mutableStateOf(false) }
            var availableLayouts by remember { mutableStateOf<List<ControlLayout>>(emptyList()) }
            var currentLayoutId by remember { mutableStateOf(initialLayoutId) }
            var currentLayoutName by remember { mutableStateOf(initialLayoutName) }
            var editorDocument by remember { mutableStateOf(ControlLayoutDocument()) }
            var savedDocument by remember { mutableStateOf(ControlLayoutDocument()) }
            var pendingUnsavedAction by remember { mutableStateOf<PendingUnsavedAction?>(null) }
            var selectedElementId by remember { mutableStateOf<String?>(null) }
            var editingElementId by remember { mutableStateOf<String?>(null) }
            val revealAlpha = remember { Animatable(0f) }
            val scope = rememberCoroutineScope()
            val mediaPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                scope.launch {
                    editorPreferences.importBackgroundMedia(uri)
                        .onSuccess { importedSource ->
                            editorSettings = editorSettings.copy(backgroundSource = importedSource)
                        }
                        .onFailure {
                            Toast.makeText(
                                this@ControlLayoutEditorActivity,
                                R.string.editor_settings_media_error,
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                }
            }

            fun exitEditorImmediately() {
                if (isDismissingEditor) return
                isDismissingEditor = true
                editingElementId = null
                isLayoutDialogOpen = false
                isSettingsDialogOpen = false
                isBgColorPickerOpen = false
                pendingUnsavedAction = null
                scope.launch {
                    revealAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
                    )
                    finish()
                }
            }

            fun switchToLayoutImmediately(selected: ControlLayout) {
                selectedElementId = null
                editingElementId = null
                scope.launch {
                    val decoded = withContext(Dispatchers.IO) {
                        layoutStore.saveSelectedLayoutId(selected.id)
                        ControlEditorCodec.decode(layoutStore.loadLayoutJson(selected.id))
                    }
                    currentLayoutId = selected.id
                    currentLayoutName = selected.name
                    editorDocument = decoded
                    savedDocument = decoded
                }
            }

            fun attemptExitEditor() {
                if (isDismissingEditor) return
                if (editorDocument != savedDocument) {
                    pendingUnsavedAction = PendingUnsavedAction.ExitEditor
                } else {
                    exitEditorImmediately()
                }
            }

            fun attemptSwitchLayout(selected: ControlLayout) {
                isLayoutDialogOpen = false
                if (selected.id == currentLayoutId || isDismissingEditor) return
                if (editorDocument != savedDocument) {
                    pendingUnsavedAction = PendingUnsavedAction.SwitchLayout(selected)
                } else {
                    switchToLayoutImmediately(selected)
                }
            }

            fun saveCurrentLayout(onSaved: () -> Unit = {}) {
                val targetId = currentLayoutId
                if (targetId.isEmpty()) {
                    onSaved()
                    return
                }
                val fallbackName = currentLayoutName
                val snapshot = editorDocument
                scope.launch {
                    val updated = withContext(Dispatchers.IO) {
                        val payload = ControlEditorCodec.encode(snapshot)
                        layoutStore.saveLayoutJson(targetId, payload)
                    }
                    savedDocument = snapshot
                    availableLayouts = updated
                    val displayName = updated.firstOrNull { it.id == targetId }?.name
                        ?: fallbackName
                    Toast.makeText(
                        this@ControlLayoutEditorActivity,
                        getString(R.string.editor_toolbox_saved_format, displayName),
                        Toast.LENGTH_SHORT,
                    ).show()
                    onSaved()
                }
            }

            LaunchedEffect(Unit) {
                revealAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                )
            }

            LaunchedEffect(Unit) {
                val (loadedLayouts, resolvedTarget, decodedDoc) = withContext(Dispatchers.IO) {
                    val all = layoutStore.loadLayouts()
                    val selectedId = layoutStore.loadSelectedLayoutId()
                    val target = all.firstOrNull { it.id == initialLayoutId }
                        ?: all.firstOrNull { it.id == selectedId }
                        ?: all.firstOrNull()
                    val json = target?.let { layoutStore.loadLayoutJson(it.id) }
                    Triple(all, target, ControlEditorCodec.decode(json))
                }
                availableLayouts = loadedLayouts
                if (resolvedTarget != null) {
                    currentLayoutId = resolvedTarget.id
                    currentLayoutName = resolvedTarget.name
                    editorDocument = decodedDoc
                    savedDocument = decodedDoc
                }
            }

            val isUnsavedDialogOpen = pendingUnsavedAction != null
            BackHandler(enabled = isUnsavedDialogOpen && !isDismissingEditor) {
                pendingUnsavedAction = null
            }

            BackHandler(enabled = isBgColorPickerOpen && !isUnsavedDialogOpen && !isDismissingEditor) {
                isBgColorPickerOpen = false
            }

            BackHandler(
                enabled = isSettingsDialogOpen &&
                    !isBgColorPickerOpen &&
                    !isUnsavedDialogOpen &&
                    !isDismissingEditor,
            ) {
                isSettingsDialogOpen = false
            }

            BackHandler(
                enabled = editingElementId != null &&
                    !isUnsavedDialogOpen &&
                    !isSettingsDialogOpen &&
                    !isBgColorPickerOpen &&
                    !isDismissingEditor,
            ) {
                editingElementId = null
            }

            BackHandler(
                enabled = isLayoutDialogOpen &&
                    !isUnsavedDialogOpen &&
                    !isSettingsDialogOpen &&
                    !isBgColorPickerOpen &&
                    editingElementId == null &&
                    !isDismissingEditor,
            ) {
                isLayoutDialogOpen = false
            }

            BackHandler(
                enabled = !isToolboxExpanded &&
                    !isLayoutDialogOpen &&
                    !isSettingsDialogOpen &&
                    !isBgColorPickerOpen &&
                    !isUnsavedDialogOpen &&
                    editingElementId == null &&
                    !isDismissingEditor,
            ) {
                attemptExitEditor()
            }

            val editingButton = remember(editorDocument.buttons, editingElementId) {
                editingElementId?.let { targetId ->
                    editorDocument.buttons.firstOrNull { it.id == targetId }
                }
            }
            val editingDPad = remember(editorDocument.dpads, editingElementId) {
                editingElementId?.let { targetId ->
                    editorDocument.dpads.firstOrNull { it.id == targetId }
                }
            }
            val editingJoystick = remember(editorDocument.joysticks, editingElementId) {
                editingElementId?.let { targetId ->
                    editorDocument.joysticks.firstOrNull { it.id == targetId }
                }
            }

            DomreiLauncherTheme(accentColor = accentColor) {
                val isAnyDialogOpen = !isDismissingEditor && (
                    isLayoutDialogOpen ||
                        isSettingsDialogOpen ||
                        isBgColorPickerOpen ||
                        isUnsavedDialogOpen ||
                        editingButton != null ||
                        editingDPad != null ||
                        editingJoystick != null
                    )
                val dialogBlurProgress = remember { Animatable(0f) }
                LaunchedEffect(isAnyDialogOpen) {
                    dialogBlurProgress.animateTo(
                        targetValue = if (isAnyDialogOpen) 1f else 0f,
                        animationSpec = tween(
                            durationMillis = if (isAnyDialogOpen) 150 else 125,
                            easing = SmoothTabSwitchEasing,
                        ),
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                ) {
                    val density = LocalDensity.current
                    val panelBlurScale = 0.25f
                    val editorBlurRadiusPx = remember(density) {
                        with(density) { 20.dp.toPx() * panelBlurScale }.coerceAtLeast(1f)
                    }
                    val editorBlurEffect = remember(editorBlurRadiusPx) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            BlurEffect(
                                renderEffect = null,
                                radiusX = editorBlurRadiusPx,
                                radiusY = editorBlurRadiusPx,
                                edgeTreatment = TileMode.Clamp,
                            )
                        } else {
                            null
                        }
                    }
                    val blurWidthInt = remember(maxWidth, density) {
                        ceil(with(density) { maxWidth.toPx() } * panelBlurScale)
                            .toInt()
                            .coerceAtLeast(1)
                    }
                    val blurHeightInt = remember(maxHeight, density) {
                        ceil(with(density) { maxHeight.toPx() } * panelBlurScale)
                            .toInt()
                            .coerceAtLeast(1)
                    }

                    val blurredControlsLayer = rememberGraphicsLayer()
                    var controlsBackdropTick by remember { mutableIntStateOf(0) }

                    val dialogSceneLayer = rememberGraphicsLayer()
                    val dialogBlurredSceneLayer = rememberGraphicsLayer()
                    val dialogBlurRecordedSize = remember { IntArray(2) }
                    val dialogBlurRecordedBg = remember { arrayOfNulls<BackgroundSource>(1) }
                    val dialogBlurCaptured = remember { BooleanArray(1) }
                    val showDialogBlurOverlay by remember {
                        derivedStateOf { isAnyDialogOpen || dialogBlurProgress.value > 0.002f }
                    }
                    LaunchedEffect(showDialogBlurOverlay) {
                        if (!showDialogBlurOverlay) {
                            dialogBlurCaptured[0] = false
                            dialogBlurRecordedBg[0] = null
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val a = revealAlpha.value
                                val s = 0.96f + 0.04f * a
                                alpha = a
                                scaleX = s
                                scaleY = s
                            }
                            .then(
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && editorBlurEffect != null) {
                                    Modifier.drawWithContent {
                                        if (showDialogBlurOverlay &&
                                            (!dialogBlurCaptured[0] ||
                                                dialogBlurRecordedSize[0] != blurWidthInt ||
                                                dialogBlurRecordedSize[1] != blurHeightInt ||
                                                dialogBlurRecordedBg[0] != editorSettings.backgroundSource)
                                        ) {
                                            dialogSceneLayer.record {
                                                this@drawWithContent.drawContent()
                                            }
                                            drawLayer(dialogSceneLayer)
                                            dialogBlurredSceneLayer.clip = true
                                            if (dialogBlurredSceneLayer.renderEffect != editorBlurEffect) {
                                                dialogBlurredSceneLayer.renderEffect = editorBlurEffect
                                            }
                                            dialogBlurRecordedSize[0] = blurWidthInt
                                            dialogBlurRecordedSize[1] = blurHeightInt
                                            dialogBlurRecordedBg[0] = editorSettings.backgroundSource
                                            dialogBlurredSceneLayer.record(
                                                size = IntSize(blurWidthInt, blurHeightInt),
                                            ) {
                                                scale(
                                                    scaleX = panelBlurScale,
                                                    scaleY = panelBlurScale,
                                                    pivot = Offset.Zero,
                                                ) {
                                                    drawLayer(dialogSceneLayer)
                                                }
                                            }
                                            dialogBlurCaptured[0] = true
                                        } else {
                                            this@drawWithContent.drawContent()
                                        }
                                    }
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        ControlEditorCanvas(
                            document = editorDocument,
                            selectedElementId = selectedElementId,
                            isOverlayModalOpen = isLayoutDialogOpen ||
                                isSettingsDialogOpen ||
                                isBgColorPickerOpen ||
                                isUnsavedDialogOpen ||
                                editingElementId != null ||
                                isToolboxExpanded,
                            onSelectElement = { selectedElementId = it },
                            onUpdateButton = { updated ->
                                editorDocument = editorDocument.copy(
                                    buttons = editorDocument.buttons.map {
                                        if (it.id == updated.id) updated else it
                                    },
                                )
                            },
                            onUpdateDPad = { updated ->
                                editorDocument = editorDocument.copy(
                                    dpads = editorDocument.dpads.map {
                                        if (it.id == updated.id) updated else it
                                    },
                                )
                            },
                            onUpdateJoystick = { updated ->
                                editorDocument = editorDocument.copy(
                                    joysticks = editorDocument.joysticks.map {
                                        if (it.id == updated.id) updated else it
                                    },
                                )
                            },
                            onCloneSelected = { targetId ->
                                val (nextDoc, clonedId) = ControlEditorMath.cloneElement(
                                    document = editorDocument,
                                    targetId = targetId,
                                    idSeed = System.currentTimeMillis(),
                                )
                                editorDocument = nextDoc
                                if (clonedId != null) {
                                    selectedElementId = clonedId
                                }
                            },
                            onOpenProperties = { targetId -> editingElementId = targetId },
                            onRemoveSelected = { targetId ->
                                editorDocument = editorDocument.copy(
                                    buttons = editorDocument.buttons.filterNot { it.id == targetId },
                                    dpads = editorDocument.dpads.filterNot { it.id == targetId },
                                    joysticks = editorDocument.joysticks.filterNot { it.id == targetId },
                                )
                                if (selectedElementId == targetId) {
                                    selectedElementId = null
                                }
                                if (editingElementId == targetId) {
                                    editingElementId = null
                                }
                            },
                            backgroundConfig = BackgroundConfig(source = editorSettings.backgroundSource),
                            snapEnabled = editorSettings.snapEnabled,
                            snapDistanceDp = editorSettings.snapDistanceDp,
                            snapSpacingDp = editorSettings.snapSpacingDp,
                            blurredControlsLayer = blurredControlsLayer,
                            blurredBackdropScale = panelBlurScale,
                            controlsBlurEffect = editorBlurEffect,
                            blurWidthInt = blurWidthInt,
                            blurHeightInt = blurHeightInt,
                            backdropFrameTick = { controlsBackdropTick },
                            onBackdropUpdated = {
                                controlsBackdropTick = (controlsBackdropTick + 1) and 0x7FFF_FFFF
                            },
                        )

                        ControlToolboxOverlay(
                            layoutName = currentLayoutName,
                            anchor = toolboxAnchor,
                            onAnchorCommit = { nextAnchor ->
                                toolboxAnchor = nextAnchor
                                saveToolboxAnchor(nextAnchor)
                            },
                            onExpandedChange = { isToolboxExpanded = it },
                            onSaveClick = { saveCurrentLayout() },
                            onExitClick = ::attemptExitEditor,
                            onLayoutClick = {
                                scope.launch {
                                    availableLayouts = withContext(Dispatchers.IO) {
                                        layoutStore.loadLayouts()
                                    }
                                    isLayoutDialogOpen = true
                                }
                            },
                            onSettingsClick = { isSettingsDialogOpen = true },
                            onAddButtonClick = {
                                val nextBtn = ControlEditorMath.createNewButton(
                                    existingButtons = editorDocument.buttons,
                                    idSeed = System.currentTimeMillis(),
                                )
                                editorDocument = editorDocument.copy(
                                    buttons = editorDocument.buttons + nextBtn,
                                )
                                selectedElementId = nextBtn.id
                            },
                            onAddDPadClick = {
                                val nextDPad = ControlEditorMath.createNewDPad(
                                    existingDPads = editorDocument.dpads,
                                    idSeed = System.currentTimeMillis(),
                                )
                                editorDocument = editorDocument.copy(
                                    dpads = editorDocument.dpads + nextDPad,
                                )
                                selectedElementId = nextDPad.id
                            },
                            onAddJoystickClick = {
                                val nextJoystick = ControlEditorMath.createNewJoystick(
                                    existingJoysticks = editorDocument.joysticks,
                                    idSeed = System.currentTimeMillis(),
                                )
                                editorDocument = editorDocument.copy(
                                    joysticks = editorDocument.joysticks + nextJoystick,
                                )
                                selectedElementId = nextJoystick.id
                            },
                            blurredBackdropLayer = blurredControlsLayer,
                            blurredBackdropScale = panelBlurScale,
                            backdropFrameTick = { controlsBackdropTick },
                        )
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && showDialogBlurOverlay) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = dialogBlurProgress.value },
                        ) {
                            if (dialogBlurCaptured[0]) {
                                val invScale = 1f / panelBlurScale
                                scale(scaleX = invScale, scaleY = invScale, pivot = Offset.Zero) {
                                    drawLayer(dialogBlurredSceneLayer)
                                }
                            }
                        }
                    }

                    ControlLayoutPickerDialog(
                        visible = isLayoutDialogOpen && !isDismissingEditor,
                        layouts = availableLayouts,
                        selectedLayoutId = currentLayoutId,
                        onDismiss = { isLayoutDialogOpen = false },
                        onSelectLayout = ::attemptSwitchLayout,
                    )

                    EditorSettingsDialog(
                        visible = isSettingsDialogOpen && !isBgColorPickerOpen && !isDismissingEditor,
                        settings = editorSettings,
                        onDismiss = { isSettingsDialogOpen = false },
                        onPickColorClick = { isBgColorPickerOpen = true },
                        onPickMediaClick = {
                            mediaPickerLauncher.launch(arrayOf("image/*", "video/*"))
                        },
                        onSnapEnabledChange = { enabled ->
                            editorSettings = editorSettings.copy(snapEnabled = enabled)
                            editorPreferences.saveSnapEnabled(enabled)
                        },
                        onSnapDistanceChange = { distanceDp ->
                            editorSettings = editorSettings.copy(snapDistanceDp = distanceDp)
                            editorPreferences.saveSnapDistanceDp(distanceDp)
                        },
                        onSnapSpacingChange = { spacingDp ->
                            editorSettings = editorSettings.copy(snapSpacingDp = spacingDp)
                            editorPreferences.saveSnapSpacingDp(spacingDp)
                        },
                    )

                    EditorBackgroundColorPickerDialog(
                        visible = isBgColorPickerOpen && !isDismissingEditor,
                        initialColor = (editorSettings.backgroundSource as? BackgroundSource.SolidColor)?.color
                            ?: Color.Black,
                        onDismiss = { isBgColorPickerOpen = false },
                        onApply = { pickedColor ->
                            val nextSource = BackgroundSource.SolidColor(pickedColor)
                            editorSettings = editorSettings.copy(backgroundSource = nextSource)
                            editorPreferences.saveBackgroundColor(pickedColor)
                            isBgColorPickerOpen = false
                        },
                    )

                    ControlElementPropertiesDialog(
                        button = editingButton,
                        dpad = editingDPad,
                        joystick = editingJoystick,
                        onDismiss = { editingElementId = null },
                        onSaveButton = { updated ->
                            editorDocument = editorDocument.copy(
                                buttons = editorDocument.buttons.map {
                                    if (it.id == updated.id) updated else it
                                },
                            )
                            editingElementId = null
                        },
                        onSaveDPad = { updated ->
                            editorDocument = editorDocument.copy(
                                dpads = editorDocument.dpads.map {
                                    if (it.id == updated.id) updated else it
                                },
                            )
                            editingElementId = null
                        },
                        onSaveJoystick = { updated ->
                            editorDocument = editorDocument.copy(
                                joysticks = editorDocument.joysticks.map {
                                    if (it.id == updated.id) updated else it
                                },
                            )
                            editingElementId = null
                        },
                    )

                    UnsavedChangesConfirmDialog(
                        pendingAction = if (isDismissingEditor) null else pendingUnsavedAction,
                        layoutName = currentLayoutName,
                        onCancel = { pendingUnsavedAction = null },
                        onDiscardAction = { action ->
                            pendingUnsavedAction = null
                            when (action) {
                                PendingUnsavedAction.ExitEditor -> exitEditorImmediately()
                                is PendingUnsavedAction.SwitchLayout -> switchToLayoutImmediately(action.target)
                            }
                        },
                        onSaveAndProceed = { action ->
                            pendingUnsavedAction = null
                            saveCurrentLayout {
                                when (action) {
                                    PendingUnsavedAction.ExitEditor -> exitEditorImmediately()
                                    is PendingUnsavedAction.SwitchLayout -> switchToLayoutImmediately(action.target)
                                }
                            }
                        },
                    )
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBarsImmersive()
        }
    }

    override fun finish() {
        super.finish()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    private fun loadSavedToolboxAnchor(): ToolboxAnchor {
        val prefs = getSharedPreferences(PREFS_EDITOR, MODE_PRIVATE)
        val edgeName = prefs.getString(KEY_TOOLBOX_EDGE, ToolboxEdge.LEFT.name)
        val edge = ToolboxEdge.entries.firstOrNull { it.name == edgeName } ?: ToolboxEdge.LEFT
        val fraction = prefs.getFloat(KEY_TOOLBOX_FRACTION, 0.5f)
        return ToolboxAnchor(
            edge = edge,
            edgeFraction = ControlToolboxDockMath.clampFraction(fraction),
        )
    }

    private fun saveToolboxAnchor(anchor: ToolboxAnchor) {
        getSharedPreferences(PREFS_EDITOR, MODE_PRIVATE)
            .edit()
            .putString(KEY_TOOLBOX_EDGE, anchor.edge.name)
            .putFloat(KEY_TOOLBOX_FRACTION, ControlToolboxDockMath.clampFraction(anchor.edgeFraction))
            .apply()
    }

    companion object {
        private const val PREFS_EDITOR = "domrei_control_editor_preferences"
        private const val KEY_TOOLBOX_EDGE = "toolbox_edge"
        private const val KEY_TOOLBOX_FRACTION = "toolbox_fraction"
        const val EXTRA_LAYOUT_ID = "extra_control_layout_id"
        const val EXTRA_LAYOUT_NAME = "extra_control_layout_name"

        fun createIntent(context: Context, layout: ControlLayout): Intent {
            return Intent(context, ControlLayoutEditorActivity::class.java).apply {
                putExtra(EXTRA_LAYOUT_ID, layout.id)
                putExtra(EXTRA_LAYOUT_NAME, layout.name)
            }
        }
    }
}

@Composable
private fun ControlLayoutPickerDialog(
    visible: Boolean,
    layouts: List<ControlLayout>,
    selectedLayoutId: String,
    onDismiss: () -> Unit,
    onSelectLayout: (ControlLayout) -> Unit,
) {
    val colors = LauncherTheme.colors
    val modalShape = DomreiUiTheme.shapes.container

    FullScreenBlurDialog(
        visible = visible,
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .width(340.dp)
                .clip(modalShape)
                .background(colors.dialogSurface)
                .border(1.dp, colors.borderModal, modalShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_controls_layout_title),
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )

            if (layouts.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_controls_none),
                    color = colors.textSubtle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(
                        items = layouts,
                        key = { it.id },
                    ) { layout ->
                        val isSelected = layout.id == selectedLayoutId
                        DomreiDropdownOption(
                            selected = isSelected,
                            onClick = { onSelectLayout(layout) },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = layout.name,
                                    color = if (isSelected) colors.accent else colors.textPrimary,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isSelected) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_check),
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DomreiButton(
                    text = stringResource(R.string.nav_close),
                    variant = DomreiButtonVariant.SUBTLE,
                    leadingContent = {
                        DomreiActionButtonIcon(iconRes = R.drawable.ic_cancel, size = 13.dp)
                    },
                    onClick = onDismiss,
                )
            }
        }
    }
}

private sealed interface PendingUnsavedAction {
    data object ExitEditor : PendingUnsavedAction
    data class SwitchLayout(val target: ControlLayout) : PendingUnsavedAction
}

@Composable
private fun UnsavedChangesConfirmDialog(
    pendingAction: PendingUnsavedAction?,
    layoutName: String,
    onCancel: () -> Unit,
    onDiscardAction: (PendingUnsavedAction) -> Unit,
    onSaveAndProceed: (PendingUnsavedAction) -> Unit,
) {
    val colors = LauncherTheme.colors
    val modalShape = DomreiUiTheme.shapes.container
    var displayedAction by remember { mutableStateOf<PendingUnsavedAction>(PendingUnsavedAction.ExitEditor) }
    if (pendingAction != null) {
        displayedAction = pendingAction
    }
    val isSwitch = displayedAction is PendingUnsavedAction.SwitchLayout

    FullScreenBlurDialog(
        visible = pendingAction != null,
        onDismiss = onCancel,
    ) {
        Column(
            modifier = Modifier
                .width(360.dp)
                .clip(modalShape)
                .background(colors.dialogSurface)
                .border(1.dp, colors.borderModal, modalShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.editor_unsaved_exit_title),
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                text = stringResource(
                    if (isSwitch) {
                        R.string.editor_unsaved_switch_message
                    } else {
                        R.string.editor_unsaved_exit_message
                    },
                    layoutName,
                ),
                color = colors.textSubtle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DomreiButton(
                    text = stringResource(R.string.action_cancel),
                    variant = DomreiButtonVariant.SUBTLE,
                    leadingContent = {
                        DomreiActionButtonIcon(iconRes = R.drawable.ic_cancel, size = 13.dp)
                    },
                    onClick = onCancel,
                )
                DomreiButton(
                    text = stringResource(
                        if (isSwitch) R.string.action_switch else R.string.editor_toolbox_exit,
                    ),
                    variant = DomreiButtonVariant.DANGER,
                    leadingContent = {
                        DomreiActionButtonIcon(
                            iconRes = if (isSwitch) R.drawable.ic_toolbox_layout else R.drawable.ic_toolbox_exit,
                            size = 13.dp,
                        )
                    },
                    onClick = { onDiscardAction(displayedAction) },
                )
                DomreiButton(
                    text = stringResource(R.string.action_save),
                    variant = DomreiButtonVariant.PRIMARY,
                    leadingContent = {
                        DomreiActionButtonIcon(iconRes = R.drawable.ic_toolbox_save, size = 13.dp)
                    },
                    onClick = { onSaveAndProceed(displayedAction) },
                )
            }
        }
    }
}

@Composable
private fun EditorSettingsDialog(
    visible: Boolean,
    settings: ControlEditorSettings,
    onDismiss: () -> Unit,
    onPickColorClick: () -> Unit,
    onPickMediaClick: () -> Unit,
    onSnapEnabledChange: (Boolean) -> Unit,
    onSnapDistanceChange: (Float) -> Unit,
    onSnapSpacingChange: (Float) -> Unit,
) {
    val colors = LauncherTheme.colors
    val shapes = DomreiUiTheme.shapes
    val modalShape = shapes.container
    val bgSource = settings.backgroundSource
    val solidColor = (bgSource as? BackgroundSource.SolidColor)?.color
    val modeLabel = when (bgSource) {
        is BackgroundSource.SolidColor -> stringResource(R.string.editor_settings_mode_color)
        is BackgroundSource.Image -> stringResource(R.string.editor_settings_mode_image)
        is BackgroundSource.Gif -> stringResource(R.string.editor_settings_mode_gif)
        is BackgroundSource.Video -> stringResource(R.string.editor_settings_mode_video)
        is BackgroundSource.MinecraftSunset -> stringResource(R.string.settings_bg_default_name)
    }

    FullScreenBlurDialog(
        visible = visible,
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .clip(modalShape)
                .background(colors.dialogSurface)
                .border(1.dp, colors.borderModal, modalShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.editor_settings_title),
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .clip(shapes.container)
                    .background(colors.surfaceCard)
                    .border(1.dp, colors.borderSubtle, shapes.container)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.editor_settings_background_label),
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (solidColor != null) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(solidColor)
                                        .border(1.dp, colors.borderButtonStrong, CircleShape),
                                )
                            }
                            Text(
                                text = modeLabel,
                                color = colors.textSubtle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            )
                        }
                    }

                    DomreiButton(
                        text = stringResource(R.string.editor_settings_background_color),
                        variant = DomreiButtonVariant.SECONDARY,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        fontSize = 11.sp,
                        onClick = onPickColorClick,
                    )
                    DomreiButton(
                        text = stringResource(R.string.editor_settings_background_media),
                        variant = DomreiButtonVariant.SECONDARY,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        fontSize = 11.sp,
                        onClick = onPickMediaClick,
                    )
                }

                DomreiDivider()

                DomreiSwitchRow(
                    title = stringResource(R.string.editor_settings_snap_label),
                    checked = settings.snapEnabled,
                    onCheckedChange = onSnapEnabledChange,
                    framed = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )

                DomreiDivider()

                DomreiLabeledSlider(
                    title = stringResource(R.string.editor_settings_snap_distance_label),
                    valueLabel = "${settings.snapDistanceDp.roundToInt()} dp",
                    value = settings.snapDistanceDp,
                    onValueChange = { onSnapDistanceChange(it.roundToInt().toFloat()) },
                    valueRange = ControlEditorPreferences.MIN_SNAP_DISTANCE_DP..
                        ControlEditorPreferences.MAX_SNAP_DISTANCE_DP,
                    steps = 33,
                    enabled = settings.snapEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )

                DomreiDivider()

                DomreiLabeledSlider(
                    title = stringResource(R.string.editor_settings_snap_spacing_label),
                    valueLabel = "${settings.snapSpacingDp.roundToInt()} dp",
                    value = settings.snapSpacingDp,
                    onValueChange = { onSnapSpacingChange(it.roundToInt().toFloat()) },
                    valueRange = ControlEditorPreferences.MIN_SNAP_SPACING_DP..
                        ControlEditorPreferences.MAX_SNAP_SPACING_DP,
                    steps = 23,
                    enabled = settings.snapEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DomreiButton(
                    text = stringResource(R.string.nav_close),
                    variant = DomreiButtonVariant.SUBTLE,
                    leadingContent = {
                        DomreiActionButtonIcon(iconRes = R.drawable.ic_cancel, size = 13.dp)
                    },
                    onClick = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun EditorBackgroundColorPickerDialog(
    visible: Boolean,
    initialColor: Color,
    onDismiss: () -> Unit,
    onApply: (Color) -> Unit,
) {
    var isPickerKeyboardActive by remember { mutableStateOf(false) }

    FullScreenBlurDialog(
        visible = visible,
        isKeyboardActive = isPickerKeyboardActive,
        onDismiss = onDismiss,
    ) {
        AccentColorPickerDialogContent(
            initialColor = initialColor,
            title = stringResource(R.string.editor_settings_pick_color_title),
            onFocusChange = { isPickerKeyboardActive = it },
            onCancel = onDismiss,
            onApply = onApply,
        )
    }
}
