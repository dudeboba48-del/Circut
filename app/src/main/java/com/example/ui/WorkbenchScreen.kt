package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.engine.ExportGenerators
import com.example.model.WorkbenchTab
import com.example.ui.components.WorkbenchTopSection
import com.example.ui.tabs.SchematicShopTab
import com.example.ui.tabs.StepGuideTab
import com.example.ui.tabs.ToneErcTab
import com.example.ui.tabs.Viewer3DTab
import com.example.ui.theme.*
import kotlinx.coroutines.launch

private enum class ExportPayloadType {
    GLB, USDZ, STL, SCAD, NET, CIR
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkbenchScreen(
    vm: WorkbenchViewModel = viewModel()
) {
    val project by vm.activeProject.collectAsStateWithLifecycle()
    val promptText by vm.promptText.collectAsStateWithLifecycle()
    val isPromptExpanded by vm.isPromptDrawerExpanded.collectAsStateWithLifecycle()
    val generatorState by vm.generatorState.collectAsStateWithLifecycle()
    val activeTab by vm.activeTab.collectAsStateWithLifecycle()
    val buildPhase by vm.buildPhase.collectAsStateWithLifecycle()
    val stepIndex by vm.stepIndex.collectAsStateWithLifecycle()
    val flipPerfboardBottom by vm.flipPerfboardBottom.collectAsStateWithLifecycle()
    val viewerIsPerfboard by vm.viewerIsPerfboard.collectAsStateWithLifecycle()
    val explodeFactor by vm.explodeFactor.collectAsStateWithLifecycle()
    val selectedComponentId by vm.selectedComponentId.collectAsStateWithLifecycle()
    val simParams by vm.simParams.collectAsStateWithLifecycle()
    val pinSearchQuery by vm.pinSearchQuery.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showExportSheet by remember { mutableStateOf(false) }
    var pendingExportBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingExportLabel by remember { mutableStateOf("") }

    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? ->
        val bytes = pendingExportBytes
        if (uri != null && bytes != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                }
                scope.launch {
                    snackbarHostState.showSnackbar("Saved $pendingExportLabel (${bytes.size} bytes)")
                }
            } catch (e: Exception) {
                scope.launch {
                    snackbarHostState.showSnackbar("Export failed: ${e.localizedMessage}")
                }
            }
        }
        pendingExportBytes = null
    }

    fun triggerExport(type: ExportPayloadType, isPerfboard: Boolean = viewerIsPerfboard) {
        val slug = project.projectMeta.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val (filename, bytes) = when (type) {
            ExportPayloadType.GLB -> "${slug}.glb" to ExportGenerators.generateGlb(project, isPerfboard)
            ExportPayloadType.USDZ -> "${slug}.usdz" to ExportGenerators.generateUsdz(project, isPerfboard)
            ExportPayloadType.STL -> "${slug}.stl" to ExportGenerators.generateBinaryStl(project, isPerfboard)
            ExportPayloadType.SCAD -> "${slug}.scad" to ExportGenerators.generateOpenScad(project).toByteArray()
            ExportPayloadType.NET -> "${slug}.net" to ExportGenerators.generateNetlistSchedule(project).toByteArray()
            ExportPayloadType.CIR -> "${slug}.cir" to ExportGenerators.generateSpiceNetlist(project).toByteArray()
        }
        pendingExportBytes = bytes
        pendingExportLabel = filename
        saveDocumentLauncher.launch(filename)
    }

    // Predictive / BackHandler support for drawer, sheet, and secondary tabs
    BackHandler(enabled = showExportSheet || isPromptExpanded || activeTab != WorkbenchTab.STEP_GUIDE) {
        when {
            showExportSheet -> showExportSheet = false
            isPromptExpanded -> vm.setPromptDrawerExpanded(false)
            activeTab != WorkbenchTab.STEP_GUIDE -> vm.selectTab(WorkbenchTab.STEP_GUIDE)
        }
    }

    val steps = remember(project, buildPhase) { vm.getBuildSteps(project, buildPhase) }

    Scaffold(
        containerColor = ForgeBgDeep,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            WorkbenchTopSection(
                project = project,
                activeTab = activeTab,
                isOnline = isOnline,
                isPromptExpanded = isPromptExpanded,
                promptText = promptText,
                generatorState = generatorState,
                onSelectTab = vm::selectTab,
                onTogglePromptDrawer = vm::togglePromptDrawer,
                onPromptChange = vm::updatePrompt,
                onAppendPrompt = vm::appendPromptText,
                onSelectPreset = vm::loadPreset,
                onGenerateClick = vm::generateCircuitWithAi,
                onOpenExportSheet = { showExportSheet = true },
                onDismissStatus = vm::clearGeneratorStatus
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(ForgeBgDeep)
        ) {
            when (activeTab) {
                WorkbenchTab.STEP_GUIDE -> StepGuideTab(
                    project = project,
                    phase = buildPhase,
                    steps = steps,
                    stepIndex = stepIndex,
                    flipPerfboardBottom = flipPerfboardBottom,
                    onSelectPhase = vm::setBuildPhase,
                    onToggleFlipBottom = vm::toggleFlipPerfboardBottom,
                    onPrevStep = vm::prevStep,
                    onNextStep = vm::nextStep,
                    onRestart = vm::restartSteps
                )

                WorkbenchTab.VIEW_3D -> Viewer3DTab(
                    project = project,
                    isPerfboard = viewerIsPerfboard,
                    explodeFactor = explodeFactor,
                    selectedComponentId = selectedComponentId,
                    onSetPerfboard = vm::setViewerPerfboard,
                    onSetExplodeFactor = vm::setExplodeFactor,
                    onSelectComponent = vm::selectComponent,
                    onExportGlb = { perf -> triggerExport(ExportPayloadType.GLB, perf) },
                    onExportUsdz = { perf -> triggerExport(ExportPayloadType.USDZ, perf) },
                    onExportStl = { perf -> triggerExport(ExportPayloadType.STL, perf) },
                    onExportScad = { triggerExport(ExportPayloadType.SCAD, true) }
                )

                WorkbenchTab.TONE_ERC -> ToneErcTab(
                    project = project,
                    paramValues = simParams,
                    onParamChange = vm::updateSimParam
                )

                WorkbenchTab.SCHEMATIC_SHOP -> SchematicShopTab(
                    project = project,
                    searchQuery = pinSearchQuery,
                    onSearchChange = vm::updatePinSearch,
                    onExportNet = { triggerExport(ExportPayloadType.NET) },
                    onExportCir = { triggerExport(ExportPayloadType.CIR) }
                )
            }
        }
    }

    if (showExportSheet) {
        ModalBottomSheet(
            onDismissRequest = { showExportSheet = false },
            containerColor = ForgeSurface,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Export Circuit Bundle", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                Text(
                    text = "Save verified 3D CAD meshes, SPICE netlists, or pin schedules directly to your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                HorizontalDivider(color = ForgeSurfaceBorder)

                ExportOptionRow("glTF 2.0 3D Binary (.GLB)", "Full color 3D meshes in meters") {
                    showExportSheet = false; triggerExport(ExportPayloadType.GLB)
                }
                ExportOptionRow("AR Quick Look (.USDZ)", "USD scene with mm-to-meters scale") {
                    showExportSheet = false; triggerExport(ExportPayloadType.USDZ)
                }
                ExportOptionRow("3D Print Mesh (.STL)", "Binary triangle mesh for CAD/slicers") {
                    showExportSheet = false; triggerExport(ExportPayloadType.STL)
                }
                ExportOptionRow("OpenSCAD Source (.SCAD)", "Editable parametric hardware script") {
                    showExportSheet = false; triggerExport(ExportPayloadType.SCAD)
                }
                ExportOptionRow("SPICE Simulation (.CIR)", "ngspice / LTspice deck with .ac & .tran") {
                    showExportSheet = false; triggerExport(ExportPayloadType.CIR)
                }
                ExportOptionRow("Pin-to-Pin Netlist (.NET)", "Machine-readable net & pad map") {
                    showExportSheet = false; triggerExport(ExportPayloadType.NET)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun ExportOptionRow(title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = ForgeSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("sheet_export_${title.take(6).lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
            Icon(Icons.Outlined.FileDownload, contentDescription = title, tint = TraceCyan)
        }
    }
}
