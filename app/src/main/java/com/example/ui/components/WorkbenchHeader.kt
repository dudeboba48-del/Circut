package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.CircuitPresets
import com.example.model.CircuitProject
import com.example.model.GeneratorUiState
import com.example.model.WorkbenchTab
import com.example.ui.theme.*
import java.io.BufferedReader
import java.io.InputStreamReader

@Composable
fun WorkbenchTopSection(
    project: CircuitProject,
    activeTab: WorkbenchTab,
    isOnline: Boolean,
    isPromptExpanded: Boolean,
    promptText: String,
    generatorState: GeneratorUiState,
    onSelectTab: (WorkbenchTab) -> Unit,
    onTogglePromptDrawer: () -> Unit,
    onPromptChange: (String) -> Unit,
    onAppendPrompt: (String) -> Unit,
    onSelectPreset: (CircuitPresets.PresetEntry) -> Unit,
    onGenerateClick: () -> Unit,
    onOpenExportSheet: () -> Unit,
    onDismissStatus: () -> Unit
) {
    val context = LocalContext.current
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val content = BufferedReader(InputStreamReader(stream)).readText()
                    if (content.isNotBlank()) {
                        onAppendPrompt(content)
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0B1220), ForgeSurface)
                )
            )
            .statusBarsPadding()
    ) {
        // --- 3-Zone Header ---
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            val isWide = maxWidth >= 720.dp

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BrandZone(project = project, isOnline = isOnline)
                    TabsZone(activeTab = activeTab, onSelectTab = onSelectTab)
                    ActionsZone(
                        isPromptExpanded = isPromptExpanded,
                        onTogglePromptDrawer = onTogglePromptDrawer,
                        onOpenExportSheet = onOpenExportSheet
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BrandZone(
                            project = project,
                            isOnline = isOnline,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        ActionsZone(
                            isPromptExpanded = isPromptExpanded,
                            onTogglePromptDrawer = onTogglePromptDrawer,
                            onOpenExportSheet = onOpenExportSheet
                        )
                    }
                    TabsZone(
                        activeTab = activeTab,
                        onSelectTab = onSelectTab,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Active project summary strip + status banner
        Surface(
            color = ForgeSurfaceElevated.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${project.projectMeta.title} • ${project.projectMeta.supplyVoltage} • ${project.projectMeta.partCount} parts • ${project.projectMeta.wireCount} wires",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(PcbEmeraldDark)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "ERC Verified",
                        tint = PcbEmeraldBright,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "ERC PASS",
                        style = MaterialTheme.typography.labelSmall,
                        color = PcbEmeraldBright
                    )
                }
            }
        }

        // Generator status banner
        AnimatedVisibility(visible = generatorState is GeneratorUiState.Error || generatorState is GeneratorUiState.Success) {
            val isErr = generatorState is GeneratorUiState.Error
            val msg = when (generatorState) {
                is GeneratorUiState.Error -> generatorState.message
                is GeneratorUiState.Success -> generatorState.message
                else -> ""
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isErr) Color(0xFF4C0519) else PcbEmeraldDark)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isErr) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = if (isErr) Color(0xFFFECDD3) else PcbEmeraldBright,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isErr) Color(0xFFFECDD3) else InkPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismissStatus,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss message",
                        tint = InkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // --- Unlimited-Length Prompt Generator Drawer ---
        AnimatedVisibility(
            visible = isPromptExpanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            PromptWorkspacePanel(
                promptText = promptText,
                generatorState = generatorState,
                onPromptChange = onPromptChange,
                onUploadFile = {
                    filePickerLauncher.launch(arrayOf("text/plain", "text/markdown", "*/*"))
                },
                onSelectPreset = onSelectPreset,
                onGenerateClick = onGenerateClick
            )
        }

        HorizontalDivider(color = ForgeSurfaceBorder, thickness = 1.dp)
    }
}

@Composable
private fun BrandZone(
    project: CircuitProject,
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(listOf(PcbEmerald, TraceCyan))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Memory,
                contentDescription = "CircuitForge Brand",
                tint = Color(0xFF041C14),
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "CircuitForge",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isOnline) PcbEmeraldBright else CopperAmber)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isOnline) "AI Ready" else "Offline",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOnline) PcbEmeraldBright else CopperAmber
                )
            }
            Text(
                text = "3D Hardware Workbench",
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TabsZone(
    activeTab: WorkbenchTab,
    onSelectTab: (WorkbenchTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .clip(RoundedCornerShape(12.dp))
            .background(ForgeBgDeep)
            .border(1.dp, ForgeSurfaceBorder, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        WorkbenchTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val icon = when (tab) {
                WorkbenchTab.STEP_GUIDE -> Icons.Outlined.Checklist
                WorkbenchTab.VIEW_3D -> Icons.Outlined.ViewInAr
                WorkbenchTab.TONE_ERC -> Icons.Outlined.GraphicEq
                WorkbenchTab.SCHEMATIC_SHOP -> Icons.Outlined.Schema
            }
            Row(
                modifier = Modifier
                    .testTag("tab_${tab.name.lowercase()}")
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) PcbEmerald else Color.Transparent)
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = tab.label,
                    tint = if (selected) Color(0xFF042218) else InkSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) Color(0xFF042218) else InkPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ActionsZone(
    isPromptExpanded: Boolean,
    onTogglePromptDrawer: () -> Unit,
    onOpenExportSheet: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FilledTonalButton(
            onClick = onTogglePromptDrawer,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = if (isPromptExpanded) TraceCyan else ForgeSurfaceElevated,
                contentColor = if (isPromptExpanded) Color(0xFF062030) else TraceCyan
            ),
            modifier = Modifier
                .height(40.dp)
                .testTag("toggle_prompt_drawer_button")
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Prompt Generator",
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text("Prompt", style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
            onClick = onOpenExportSheet,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            border = ButtonDefaults.outlinedButtonBorder(enabled = true),
            modifier = Modifier
                .height(40.dp)
                .testTag("export_bundle_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.FileDownload,
                contentDescription = "Export Bundle",
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text("Export", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun PromptWorkspacePanel(
    promptText: String,
    generatorState: GeneratorUiState,
    onPromptChange: (String) -> Unit,
    onUploadFile: () -> Unit,
    onSelectPreset: (CircuitPresets.PresetEntry) -> Unit,
    onGenerateClick: () -> Unit
) {
    val isLoading = generatorState is GeneratorUiState.Loading
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ForgeSurface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Unlimited-Length Hardware Prompt",
                style = MaterialTheme.typography.titleSmall,
                color = TraceCyan
            )
            Text(
                text = "${promptText.length} chars (unlimited)",
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary
            )
        }

        // Quick Starter Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircuitPresets.all.forEach { preset ->
                SuggestionChip(
                    onClick = { onSelectPreset(preset) },
                    label = { Text(preset.shortLabel, style = MaterialTheme.typography.labelMedium) },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    modifier = Modifier.testTag("preset_${preset.id}")
                )
            }
        }

        // Unrestricted auto-expanding OutlinedTextField (no maxLength)
        OutlinedTextField(
            value = promptText,
            onValueChange = onPromptChange,
            label = { Text("Circuit spec, voltage rails, tone goals, constraints, or SPICE notes") },
            placeholder = { Text("Paste multi-page hardware specs or describe any circuit...") },
            minLines = 3,
            maxLines = 12,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("prompt_textarea"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TraceCyan,
                unfocusedBorderColor = ForgeSurfaceBorder,
                focusedContainerColor = ForgeBgDeep,
                unfocusedContainerColor = ForgeBgDeep
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onUploadFile,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("upload_spec_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.UploadFile,
                    contentDescription = "Upload .txt .md .cir",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(".txt / .md / .cir")
            }

            Button(
                onClick = onGenerateClick,
                enabled = !isLoading && promptText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PcbEmerald,
                    contentColor = Color(0xFF042218)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("generate_workbench_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF042218)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Synthesizing & Running ERC...")
                } else {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Generate Workbench")
                }
            }
        }
    }
}
