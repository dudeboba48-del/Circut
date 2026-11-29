package com.example.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.CircuitPresets
import com.example.engine.GeminiCircuitRepository
import com.example.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "WorkbenchVM"
private const val PREFS_NAME = "circuitforge_progress"

class WorkbenchViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = GeminiCircuitRepository()
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _activeProject = MutableStateFlow(CircuitPresets.all.first().project)
    val activeProject: StateFlow<CircuitProject> = _activeProject.asStateFlow()

    private val _promptText = MutableStateFlow(CircuitPresets.all.first().prompt)
    val promptText: StateFlow<String> = _promptText.asStateFlow()

    private val _isPromptDrawerExpanded = MutableStateFlow(false)
    val isPromptDrawerExpanded: StateFlow<Boolean> = _isPromptDrawerExpanded.asStateFlow()

    private val _generatorState = MutableStateFlow<GeneratorUiState>(GeneratorUiState.Idle)
    val generatorState: StateFlow<GeneratorUiState> = _generatorState.asStateFlow()

    private val _activeTab = MutableStateFlow(WorkbenchTab.STEP_GUIDE)
    val activeTab: StateFlow<WorkbenchTab> = _activeTab.asStateFlow()

    // Step Guide state
    private val _buildPhase = MutableStateFlow(BuildPhase.BREADBOARD)
    val buildPhase: StateFlow<BuildPhase> = _buildPhase.asStateFlow()

    private val _stepIndex = MutableStateFlow(0)
    val stepIndex: StateFlow<Int> = _stepIndex.asStateFlow()

    private val _flipPerfboardBottom = MutableStateFlow(false)
    val flipPerfboardBottom: StateFlow<Boolean> = _flipPerfboardBottom.asStateFlow()

    // 3D Viewer state
    private val _viewerIsPerfboard = MutableStateFlow(false)
    val viewerIsPerfboard: StateFlow<Boolean> = _viewerIsPerfboard.asStateFlow()

    private val _explodeFactor = MutableStateFlow(0f)
    val explodeFactor: StateFlow<Float> = _explodeFactor.asStateFlow()

    private val _selectedComponentId = MutableStateFlow<String?>(null)
    val selectedComponentId: StateFlow<String?> = _selectedComponentId.asStateFlow()

    // Simulation parameters
    private val _simParams = MutableStateFlow(defaultParamMap(CircuitPresets.all.first().project))
    val simParams: StateFlow<Map<String, Float>> = _simParams.asStateFlow()

    // Schematic & Shop search
    private val _pinSearchQuery = MutableStateFlow("")
    val pinSearchQuery: StateFlow<String> = _pinSearchQuery.asStateFlow()

    // Network offline/online indicator
    private val _isOnline = MutableStateFlow(checkCurrentlyOnline(application))
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val connectivityManager =
        application.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
        }
        override fun onLost(network: Network) {
            _isOnline.value = checkCurrentlyOnline(getApplication())
        }
    }

    init {
        loadSavedStepProgress(_activeProject.value.projectMeta.id, _buildPhase.value)
        try {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(req, networkCallback)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to register network callback", e)
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
    }

    fun updatePrompt(newText: String) {
        _promptText.value = newText
    }

    fun appendPromptText(extra: String) {
        val current = _promptText.value
        _promptText.value = if (current.isBlank()) extra else "$current\n\n$extra"
    }

    fun togglePromptDrawer() {
        _isPromptDrawerExpanded.value = !_isPromptDrawerExpanded.value
    }

    fun setPromptDrawerExpanded(expanded: Boolean) {
        _isPromptDrawerExpanded.value = expanded
    }

    fun selectTab(tab: WorkbenchTab) {
        _activeTab.value = tab
    }

    fun loadPreset(entry: CircuitPresets.PresetEntry) {
        _promptText.value = entry.prompt
        applyNewProject(entry.project)
        _generatorState.value = GeneratorUiState.Success("Loaded preset: ${entry.project.projectMeta.title}")
        _isPromptDrawerExpanded.value = false
    }

    fun generateCircuitWithAi() {
        val prompt = _promptText.value.trim()
        if (prompt.isEmpty()) {
            _generatorState.value = GeneratorUiState.Error("Enter an electronics circuit prompt first.")
            return
        }
        viewModelScope.launch {
            _generatorState.value = GeneratorUiState.Loading
            try {
                val generated = repo.generateCircuitFromPrompt(prompt)
                applyNewProject(generated)
                _generatorState.value = GeneratorUiState.Success(
                    "Generated & ERC-verified: ${generated.projectMeta.title}"
                )
                _isPromptDrawerExpanded.value = false
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Circuit generation timed out", e)
                _generatorState.value = GeneratorUiState.Error(
                    "Generation timed out after 60s. Check your connection and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini circuit generation failed", e)
                _generatorState.value = GeneratorUiState.Error(
                    e.localizedMessage ?: "Failed to generate circuit."
                )
            }
        }
    }

    fun clearGeneratorStatus() {
        _generatorState.value = GeneratorUiState.Idle
    }

    private fun applyNewProject(project: CircuitProject) {
        _activeProject.value = project
        _selectedComponentId.value = null
        _simParams.value = defaultParamMap(project)
        _pinSearchQuery.value = ""
        loadSavedStepProgress(project.projectMeta.id, _buildPhase.value)
    }

    // --- Step Guide Controls ---
    fun setBuildPhase(phase: BuildPhase) {
        _buildPhase.value = phase
        loadSavedStepProgress(_activeProject.value.projectMeta.id, phase)
    }

    fun toggleFlipPerfboardBottom() {
        _flipPerfboardBottom.value = !_flipPerfboardBottom.value
    }

    fun getBuildSteps(project: CircuitProject = _activeProject.value, phase: BuildPhase = _buildPhase.value): List<BuildStep> {
        val isPerf = phase == BuildPhase.PERFBOARD
        // Order: sockets & board passives/actives -> offboard -> socketed ICs
        val orderedComponents = project.components.sortedBy { comp ->
            when {
                comp.mountType == "socketed" -> 3
                comp.mountType == "offboard" -> 2
                comp.category == "socket" -> 0
                else -> 1
            }
        }

        val compSteps = orderedComponents.map { comp ->
            val coords = comp.pins.map { if (isPerf) it.perfCoord else it.coord }
            val polarityAlerts = comp.pins.mapNotNull { p ->
                p.polarity?.let { "${p.pin}: $it" }
            }.joinToString(" • ").ifBlank { null }

            val actionVerb = if (comp.mountType == "socketed") "Seat ${comp.id} into socket" else "Place ${comp.id}"
            BuildStep.PlaceComponent(
                component = comp,
                isPerfboard = isPerf,
                stepTitle = "$actionVerb — ${comp.name} (${comp.value})",
                subtitle = "${comp.packageType.replace('_', ' ').uppercase()} • ${coords.joinToString(", ")}",
                tip = comp.description,
                polarityAlert = polarityAlerts,
                highlightCoords = coords
            )
        }

        val wiringSteps = if (!isPerf) {
            project.jumperWires.map { wire ->
                BuildStep.PlaceWire(
                    wire = wire,
                    stepTitle = "Wire ${wire.id} (${wire.colorName}) — Net ${wire.net}",
                    subtitle = "${wire.startCoord}  →  ${wire.endCoord}",
                    tip = wire.kidTip,
                    highlightCoords = listOf(wire.startCoord, wire.endCoord)
                )
            }
        } else {
            project.perfboardTraces.map { trace ->
                val kind = if (trace.type == TraceType.SOLDER_BRIDGE) "Solder Bridge" else "Wire Jumper"
                BuildStep.PlaceTrace(
                    trace = trace,
                    stepTitle = "$kind ${trace.id} — Net ${trace.net}",
                    subtitle = "${trace.startPerf}  →  ${trace.endPerf}",
                    tip = trace.note,
                    polarityAlert = if (trace.type == TraceType.SOLDER_BRIDGE) {
                        "Tip: Flip to Bottom Copper View to verify pad bridge routing."
                    } else null,
                    highlightCoords = listOf(trace.startPerf, trace.endPerf)
                )
            }
        }

        return compSteps + wiringSteps
    }

    fun nextStep() {
        val total = getBuildSteps().size
        if (total == 0) return
        val next = (_stepIndex.value + 1).coerceAtMost(total - 1)
        _stepIndex.value = next
        saveStepProgress(next)
    }

    fun prevStep() {
        val prev = (_stepIndex.value - 1).coerceAtLeast(0)
        _stepIndex.value = prev
        saveStepProgress(prev)
    }

    fun restartSteps() {
        _stepIndex.value = 0
        saveStepProgress(0)
    }

    private fun progressKey(projectId: String, phase: BuildPhase): String =
        "step_${projectId}_${phase.name}"

    private fun saveStepProgress(index: Int) {
        val key = progressKey(_activeProject.value.projectMeta.id, _buildPhase.value)
        prefs.edit().putInt(key, index).apply()
    }

    private fun loadSavedStepProgress(projectId: String, phase: BuildPhase) {
        val total = getBuildSteps(_activeProject.value, phase).size
        val saved = prefs.getInt(progressKey(projectId, phase), 0)
        _stepIndex.value = if (total > 0) saved.coerceIn(0, total - 1) else 0
    }

    // --- 3D Viewer Controls ---
    fun setViewerPerfboard(isPerf: Boolean) {
        _viewerIsPerfboard.value = isPerf
    }

    fun setExplodeFactor(factor: Float) {
        _explodeFactor.value = factor.coerceIn(0f, 1f)
    }

    fun selectComponent(componentId: String?) {
        _selectedComponentId.value = componentId
    }

    // --- Simulation Controls ---
    fun updateSimParam(key: String, value: Float) {
        _simParams.value = _simParams.value.toMutableMap().apply { put(key, value) }
    }

    // --- Schematic & Shop Search ---
    fun updatePinSearch(query: String) {
        _pinSearchQuery.value = query
    }

    private fun defaultParamMap(project: CircuitProject): Map<String, Float> {
        return project.simulationProfile.params.associate { it.key to it.defaultValue }
    }

    private fun checkCurrentlyOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
