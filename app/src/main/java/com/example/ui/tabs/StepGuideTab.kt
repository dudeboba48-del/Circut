package com.example.ui.tabs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.max
import kotlin.math.min

@Composable
fun StepGuideTab(
    project: CircuitProject,
    phase: BuildPhase,
    steps: List<BuildStep>,
    stepIndex: Int,
    flipPerfboardBottom: Boolean,
    onSelectPhase: (BuildPhase) -> Unit,
    onToggleFlipBottom: () -> Unit,
    onPrevStep: () -> Unit,
    onNextStep: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStep = steps.getOrNull(stepIndex)
    val totalSteps = steps.size.coerceAtLeast(1)
    val progress = ((stepIndex + 1).toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f)
    val textMeasurer = rememberTextMeasurer()

    var zoom by remember(phase) { mutableFloatStateOf(1f) }
    var pan by remember(phase) { mutableStateOf(Offset.Zero) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- Phase Selector & Flip Toggle ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BuildPhase.entries.forEach { p ->
                val selected = p == phase
                FilterChip(
                    selected = selected,
                    onClick = { onSelectPhase(p) },
                    label = {
                        Text(
                            text = if (p == BuildPhase.BREADBOARD) "1. Breadboard" else "2. 5x7 Perfboard",
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (p == BuildPhase.BREADBOARD) Icons.Outlined.GridOn else Icons.Outlined.DeveloperBoard,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("phase_${p.name.lowercase()}")
                )
            }

            Spacer(Modifier.weight(1f))

            if (phase == BuildPhase.PERFBOARD) {
                FilledTonalButton(
                    onClick = onToggleFlipBottom,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("flip_perfboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Flip,
                        contentDescription = "Flip to Bottom View",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (flipPerfboardBottom) "Bottom Copper" else "Flip Bottom",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        // --- Step Progress Bar ---
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Atomic Step ${stepIndex + 1} of $totalSteps",
                    style = MaterialTheme.typography.labelLarge,
                    color = HighlightYellow
                )
                Text(
                    text = "${(progress * 100).toInt()}% Complete",
                    style = MaterialTheme.typography.labelMedium,
                    color = PcbEmeraldBright
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = PcbEmerald,
                trackColor = ForgeSurfaceElevated
            )
        }

        // --- Persistent Physical Board Canvas ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF070B12))
                .border(1.dp, ForgeSurfaceBorder, RoundedCornerShape(16.dp))
                .pointerInput(phase) {
                    detectTransformGestures { _, panChange, zoomChange, _ ->
                        zoom = (zoom * zoomChange).coerceIn(0.85f, 3.2f)
                        pan = Offset(
                            x = (pan.x + panChange.x).coerceIn(-600f, 600f),
                            y = (pan.y + panChange.y).coerceIn(-400f, 400f)
                        )
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (phase == BuildPhase.BREADBOARD) {
                    drawBreadboardWizard(
                        steps = steps,
                        currentStepIndex = stepIndex,
                        zoom = zoom,
                        pan = pan,
                        textMeasurer = textMeasurer
                    )
                } else {
                    drawPerfboardWizard(
                        steps = steps,
                        currentStepIndex = stepIndex,
                        flippedBottom = flipPerfboardBottom,
                        zoom = zoom,
                        pan = pan,
                        textMeasurer = textMeasurer
                    )
                }
            }

            // Zoom reset pill
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (phase == BuildPhase.PERFBOARD && flipPerfboardBottom) {
                    Surface(
                        color = CopperAmber.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "MIRRORED SOLDER SIDE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF2B1700),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Surface(
                    onClick = { zoom = 1f; pan = Offset.Zero },
                    color = ForgeSurfaceElevated.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Reset View",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // --- Active Step Instruction Card ---
        if (activeStep != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = ForgeSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, HighlightYellow.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = activeStep.stepTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = activeStep.subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = TraceCyan
                    )

                    // Coordinate chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeStep.highlightCoords.take(4).forEach { coord ->
                            Surface(
                                color = HighlightYellow.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, HighlightYellow.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = coord,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HighlightYellow,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = activeStep.tip,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )

                    activeStep.polarityAlert?.let { alert ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF451A03))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = "Polarity Alert",
                                tint = HighlightYellow,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Polarity: $alert",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFDE68A)
                            )
                        }
                    }
                }
            }
        }

        // --- Atomic Navigation Controls ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onPrevStep,
                enabled = stepIndex > 0,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("step_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Back")
            }

            Button(
                onClick = onNextStep,
                enabled = stepIndex < totalSteps - 1,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PcbEmerald,
                    contentColor = Color(0xFF042218)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("step_next_button")
            ) {
                Text(if (stepIndex >= totalSteps - 1) "Build Complete!" else "Done — Next Step")
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Step", modifier = Modifier.size(18.dp))
            }

            IconButton(
                onClick = onRestart,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ForgeSurfaceElevated)
                    .testTag("step_restart_button")
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = "Restart Steps", tint = InkPrimary)
            }
        }
    }
}

private fun DrawScope.drawBreadboardWizard(
    steps: List<BuildStep>,
    currentStepIndex: Int,
    zoom: Float,
    pan: Offset,
    textMeasurer: TextMeasurer
) {
    val marginX = 28f * zoom
    val marginY = 24f * zoom
    val pitch = ((size.width - marginX * 2f) / 64f).coerceAtLeast(8f * zoom)
    val boardW = pitch * 64f
    val boardH = pitch * 14.5f
    val origin = Offset(
        x = (size.width - boardW) / 2f + pan.x,
        y = 18f + pan.y
    )

    // Breadboard Ivory ABS Chassis
    drawRoundRect(
        color = Color(0xFFE9E7DF),
        topLeft = origin,
        size = Size(boardW, boardH),
        cornerRadius = CornerRadius(12f, 12f)
    )
    // Power rail stripes (+ red, - blue)
    val railTopY = origin.y + pitch * 0.5f
    drawLine(Color(0xFFEF4444), Offset(origin.x + pitch * 2f, railTopY), Offset(origin.x + boardW - pitch * 2f, railTopY), strokeWidth = 2.5f)
    drawLine(Color(0xFF3B82F6), Offset(origin.x + pitch * 2f, railTopY + pitch * 1.4f), Offset(origin.x + boardW - pitch * 2f, railTopY + pitch * 1.4f), strokeWidth = 2.5f)

    val railBotY = origin.y + pitch * 12.2f
    drawLine(Color(0xFFEF4444), Offset(origin.x + pitch * 2f, railBotY), Offset(origin.x + boardW - pitch * 2f, railBotY), strokeWidth = 2.5f)
    drawLine(Color(0xFF3B82F6), Offset(origin.x + pitch * 2f, railBotY + pitch * 1.4f), Offset(origin.x + boardW - pitch * 2f, railBotY + pitch * 1.4f), strokeWidth = 2.5f)

    // Center DIP Trench
    val trenchY = origin.y + pitch * 6.55f
    drawRect(
        color = Color(0xFFD0CEC4),
        topLeft = Offset(origin.x + pitch, trenchY),
        size = Size(boardW - pitch * 2f, pitch * 0.7f)
    )

    fun bbToPoint(coord: String): Offset {
        val p = CoordUtils.parseBreadboardCoord(coord)
        return if (p.isOffboard) {
            val dockY = origin.y + boardH + pitch * 2.2f
            Offset(origin.x + (p.col + 0.5f) * pitch, dockY)
        } else {
            val yRow = when (p.row) {
                0 -> 0.8f
                1 -> 1.7f
                in 2..6 -> 2.6f + (p.row - 2) * 0.82f
                in 7..11 -> 7.6f + (p.row - 7) * 0.82f
                12 -> 12.5f
                else -> 13.4f
            }
            Offset(origin.x + (p.col + 0.5f) * pitch, origin.y + yRow * pitch)
        }
    }

    // Draw 830 Holes
    val holeRadius = (pitch * 0.22f).coerceAtLeast(1.8f)
    for (c in 1..63) {
        val hx = origin.x + (c + 0.5f) * pitch
        for (r in 2..11) {
            val yRow = if (r <= 6) 2.6f + (r - 2) * 0.82f else 7.6f + (r - 7) * 0.82f
            drawCircle(Color(0xFF1E293B), radius = holeRadius, center = Offset(hx, origin.y + yRow * pitch))
        }
        if (c in 2..60 && (c % 6 != 0)) {
            drawCircle(Color(0xFF1E293B), radius = holeRadius, center = Offset(hx, origin.y + 0.8f * pitch))
            drawCircle(Color(0xFF1E293B), radius = holeRadius, center = Offset(hx, origin.y + 1.7f * pitch))
            drawCircle(Color(0xFF1E293B), radius = holeRadius, center = Offset(hx, origin.y + 12.5f * pitch))
            drawCircle(Color(0xFF1E293B), radius = holeRadius, center = Offset(hx, origin.y + 13.4f * pitch))
        }
    }

    // Off-Board Panel Dock at bottom
    val dockTop = origin.y + boardH + pitch * 0.9f
    drawRoundRect(
        color = Color(0xFF162032),
        topLeft = Offset(origin.x, dockTop),
        size = Size(boardW, pitch * 2.8f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawLabel(textMeasurer, "OFF-BOARD PANEL DOCK (POTS & JACKS)", Offset(origin.x + 10f, dockTop + 4f), Color(0xFF94A3B8), 9f)

    // Persistent Physical Rendering of ALL completed steps + current active step
    val visibleSteps = steps.take(currentStepIndex + 1)
    visibleSteps.forEachIndexed { idx, step ->
        val isActive = idx == currentStepIndex
        when (step) {
            is BuildStep.PlaceComponent -> {
                val pts = step.component.pins.map { bbToPoint(it.coord) }
                drawPhysicalComponent2D(
                    comp = step.component,
                    pinOffsets = pts,
                    pitch = pitch,
                    isActive = isActive,
                    textMeasurer = textMeasurer
                )
            }
            is BuildStep.PlaceWire -> {
                val p1 = bbToPoint(step.wire.startCoord)
                val p2 = bbToPoint(step.wire.endCoord)
                val color = CoordUtils.parseHexColor(step.wire.colorHex)
                if (isActive) {
                    drawLine(HighlightYellow, p1, p2, strokeWidth = (pitch * 0.55f).coerceAtLeast(6f))
                }
                drawLine(color, p1, p2, strokeWidth = (pitch * 0.30f).coerceAtLeast(3.5f))
                drawCircle(color, radius = pitch * 0.28f, center = p1)
                drawCircle(color, radius = pitch * 0.28f, center = p2)
            }
            is BuildStep.PlaceTrace -> Unit
        }
    }

    // Active step yellow highlight rings & hole callouts
    steps.getOrNull(currentStepIndex)?.highlightCoords?.forEach { coord ->
        val pt = bbToPoint(coord)
        drawCircle(
            color = HighlightYellow,
            radius = pitch * 0.72f,
            center = pt,
            style = Stroke(width = 3f)
        )
        drawLabel(textMeasurer, coord, Offset(pt.x - 14f, pt.y - pitch * 1.4f), HighlightYellow, 9f)
    }
}

private fun DrawScope.drawPerfboardWizard(
    steps: List<BuildStep>,
    currentStepIndex: Int,
    flippedBottom: Boolean,
    zoom: Float,
    pan: Offset,
    textMeasurer: TextMeasurer
) {
    val pitch = ((size.width - 56f) / 25f).coerceAtLeast(10f) * zoom
    val boardW = pitch * 25f
    val boardH = pitch * 19f
    val origin = Offset((size.width - boardW) / 2f + pan.x, 18f + pan.y)

    // 5x7 cm FR-4 Board
    val boardColor = if (flippedBottom) Color(0xFF0A2E20) else Color(0xFF0F4C36)
    drawRoundRect(
        color = boardColor,
        topLeft = origin,
        size = Size(boardW, boardH),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = Color(0xFF34D399).copy(alpha = 0.45f),
        topLeft = origin,
        size = Size(boardW, boardH),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = 2f)
    )

    fun perfToPoint(coord: String): Offset {
        val p = CoordUtils.parsePerfCoord(coord)
        val col = if (flippedBottom && !p.isOffboard) (23 - p.col) else p.col
        return if (p.isOffboard) {
            Offset(origin.x + (col + 1f) * pitch, origin.y + boardH + pitch * 1.7f)
        } else {
            Offset(origin.x + (col + 1f) * pitch, origin.y + (p.row + 1f) * pitch)
        }
    }

    // 24x18 Copper Pads
    val padR = pitch * 0.28f
    for (r in 0..17) {
        for (c in 0..23) {
            val col = if (flippedBottom) (23 - c) else c
            val center = Offset(origin.x + (col + 1f) * pitch, origin.y + (r + 1f) * pitch)
            drawCircle(Color(0xFFD97706), radius = padR, center = center)
            drawCircle(Color(0xFF07110D), radius = padR * 0.42f, center = center)
        }
    }

    // Off-board dock
    val dockTop = origin.y + boardH + pitch * 0.6f
    drawRoundRect(
        color = Color(0xFF162032),
        topLeft = Offset(origin.x, dockTop),
        size = Size(boardW, pitch * 2.2f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawLabel(textMeasurer, "OFF-BOARD DOCK", Offset(origin.x + 8f, dockTop + 3f), Color(0xFF94A3B8), 9f)

    // Persistent steps
    val visibleSteps = steps.take(currentStepIndex + 1)
    visibleSteps.forEachIndexed { idx, step ->
        val isActive = idx == currentStepIndex
        when (step) {
            is BuildStep.PlaceComponent -> {
                val pts = step.component.pins.map { perfToPoint(it.perfCoord) }
                drawPhysicalComponent2D(
                    comp = step.component,
                    pinOffsets = pts,
                    pitch = pitch * 0.55f,
                    isActive = isActive,
                    textMeasurer = textMeasurer,
                    ghosted = flippedBottom
                )
            }
            is BuildStep.PlaceTrace -> {
                val p1 = perfToPoint(step.trace.startPerf)
                val p2 = perfToPoint(step.trace.endPerf)
                val color = if (step.trace.type == TraceType.SOLDER_BRIDGE) Color(0xFFF59E0B) else CoordUtils.parseHexColor(step.trace.colorHex)
                if (isActive) {
                    drawLine(HighlightYellow, p1, p2, strokeWidth = pitch * 0.52f)
                }
                drawLine(
                    color = color,
                    start = p1,
                    end = p2,
                    strokeWidth = if (step.trace.type == TraceType.SOLDER_BRIDGE) pitch * 0.36f else pitch * 0.22f,
                    pathEffect = if (!flippedBottom && step.trace.type == TraceType.SOLDER_BRIDGE) {
                        PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                    } else null
                )
            }
            is BuildStep.PlaceWire -> Unit
        }
    }

    steps.getOrNull(currentStepIndex)?.highlightCoords?.forEach { coord ->
        val pt = perfToPoint(coord)
        drawCircle(HighlightYellow, radius = pitch * 0.55f, center = pt, style = Stroke(width = 3f))
        drawLabel(textMeasurer, coord, Offset(pt.x - 12f, pt.y - pitch * 0.9f), HighlightYellow, 9f)
    }
}

private fun DrawScope.drawPhysicalComponent2D(
    comp: CircuitComponent,
    pinOffsets: List<Offset>,
    pitch: Float,
    isActive: Boolean,
    textMeasurer: TextMeasurer,
    ghosted: Boolean = false
) {
    if (pinOffsets.isEmpty()) return
    val alpha = if (ghosted) 0.42f else 1.0f
    val minX = pinOffsets.minOf { it.x }
    val maxX = pinOffsets.maxOf { it.x }
    val minY = pinOffsets.minOf { it.y }
    val maxY = pinOffsets.maxOf { it.y }
    val center = Offset((minX + maxX) / 2f, (minY + maxY) / 2f)

    // Draw leads to pins
    if (pinOffsets.size >= 2) {
        pinOffsets.forEach { pt ->
            drawLine(
                color = Color(0xFFCBD5E1).copy(alpha = alpha),
                start = center,
                end = pt,
                strokeWidth = (pitch * 0.16f).coerceAtLeast(2f),
                pathEffect = if (comp.mountType == "offboard") PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null
            )
            drawCircle(Color(0xFFE2E8F0).copy(alpha = alpha), radius = (pitch * 0.22f).coerceAtLeast(2.5f), center = pt)
        }
    }

    when (comp.packageType.lowercase()) {
        "resistor" -> {
            val bodyW = max(pitch * 2.2f, (maxX - minX) * 0.65f)
            val bodyH = max(pitch * 0.95f, 8f)
            val tl = Offset(center.x - bodyW / 2f, center.y - bodyH / 2f)
            drawRoundRect(
                color = Color(0xFFD6BA8A).copy(alpha = alpha),
                topLeft = tl,
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(bodyH * 0.35f, bodyH * 0.35f)
            )
            // Real 4-band color rings from resistor value!
            val bands = ResistorColorCalculator.get4Bands(comp.value)
            bands.forEachIndexed { idx, bandColor ->
                val bx = tl.x + bodyW * (0.18f + idx * 0.20f)
                drawRect(
                    color = bandColor.copy(alpha = alpha),
                    topLeft = Offset(bx, tl.y),
                    size = Size(max(2.5f, bodyW * 0.09f), bodyH)
                )
            }
        }
        "capacitor_electrolytic" -> {
            val r = max(pitch * 0.95f, 9f)
            drawCircle(Color(0xFF1E3A8A).copy(alpha = alpha), radius = r, center = center)
            // White negative '-' stripe on right half
            drawRect(
                color = Color(0xFFF1F5F9).copy(alpha = alpha),
                topLeft = Offset(center.x + r * 0.35f, center.y - r * 0.7f),
                size = Size(r * 0.38f, r * 1.4f)
            )
        }
        "capacitor_ceramic", "capacitor_film" -> {
            val w = max(pitch * 1.6f, 12f)
            val h = max(pitch * 1.1f, 9f)
            val col = if (comp.packageType.contains("film")) Color(0xFFDC2626) else Color(0xFFD97706)
            drawRoundRect(
                color = col.copy(alpha = alpha),
                topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
                size = Size(w, h),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
        "diode" -> {
            val w = max(pitch * 2.0f, 14f)
            val h = max(pitch * 0.85f, 7f)
            val tl = Offset(center.x - w / 2f, center.y - h / 2f)
            drawRoundRect(Color(0xFF18181B).copy(alpha = alpha), tl, Size(w, h), CornerRadius(3f, 3f))
            // Silver cathode band
            drawRect(Color(0xFFE2E8F0).copy(alpha = alpha), Offset(tl.x + w * 0.72f, tl.y), Size(w * 0.16f, h))
        }
        "led" -> {
            val r = max(pitch * 0.8f, 8f)
            drawCircle(Color(0xFF10B981).copy(alpha = alpha), radius = r, center = center)
            drawCircle(Color(0xFF6EE7B7).copy(alpha = alpha), radius = r * 0.45f, center = Offset(center.x - r * 0.2f, center.y - r * 0.2f))
        }
        "dip_socket_8", "dip_socket_14" -> {
            val w = max(pitch * 3.8f, maxX - minX + pitch)
            val h = max(pitch * 2.6f, maxY - minY + pitch * 0.6f)
            drawRect(
                color = Color(0xFF475569).copy(alpha = alpha),
                topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
                size = Size(w, h),
                style = Stroke(width = 3f)
            )
        }
        "ic_dip8", "ic_dip14" -> {
            val w = max(pitch * 3.6f, maxX - minX + pitch * 0.6f)
            val h = max(pitch * 2.4f, maxY - minY + pitch * 0.4f)
            val tl = Offset(center.x - w / 2f, center.y - h / 2f)
            drawRoundRect(Color(0xFF1E293B).copy(alpha = alpha), tl, Size(w, h), CornerRadius(4f, 4f))
            // Pin 1 orientation dot
            drawCircle(Color(0xFFE2E8F0).copy(alpha = alpha), radius = 3.5f, center = Offset(tl.x + 7f, tl.y + 7f))
        }
        "regulator_to220" -> {
            val w = max(pitch * 2.6f, 20f)
            val h = max(pitch * 1.4f, 12f)
            drawRect(Color(0xFF94A3B8).copy(alpha = alpha), Offset(center.x - w / 2f, center.y - h / 2f), Size(w, h * 0.45f))
            drawRect(Color(0xFF1E293B).copy(alpha = alpha), Offset(center.x - w / 2f, center.y - h * 0.05f), Size(w, h * 0.65f))
        }
        "transistor_to92" -> {
            val r = max(pitch * 0.85f, 8f)
            drawCircle(Color(0xFF1E293B).copy(alpha = alpha), radius = r, center = center)
        }
        "potentiometer" -> {
            val r = max(pitch * 1.25f, 11f)
            drawCircle(Color(0xFF334155).copy(alpha = alpha), radius = r, center = center)
            drawCircle(Color(0xFFCBD5E1).copy(alpha = alpha), radius = r * 0.48f, center = center)
        }
        else -> {
            val w = max(pitch * 1.8f, 14f)
            val h = max(pitch * 1.3f, 10f)
            drawRoundRect(Color(0xFF0EA5E9).copy(alpha = alpha), Offset(center.x - w / 2f, center.y - h / 2f), Size(w, h), CornerRadius(4f, 4f))
        }
    }

    if (isActive) {
        drawCircle(HighlightYellow, radius = max(pitch * 1.5f, 16f), center = center, style = Stroke(width = 2.8f))
    }

    // Crisp Part ID Tag (R1, C1, D1, U1...)
    drawLabel(
        textMeasurer = textMeasurer,
        text = comp.id,
        topLeft = Offset(center.x - 10f, center.y - pitch * 1.5f),
        color = if (isActive) HighlightYellow else Color.White.copy(alpha = alpha),
        sizeSp = 9f
    )
}

private fun DrawScope.drawLabel(
    textMeasurer: TextMeasurer,
    text: String,
    topLeft: Offset,
    color: Color,
    sizeSp: Float
) {
    val result = textMeasurer.measure(
        text = AnnotatedString(text),
        style = TextStyle(color = color, fontSize = sizeSp.sp, fontWeight = FontWeight.Bold)
    )
    drawText(result, topLeft = topLeft)
}
