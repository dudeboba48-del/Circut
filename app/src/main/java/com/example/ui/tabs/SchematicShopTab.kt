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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CircuitComponent
import com.example.model.CircuitProject
import com.example.ui.theme.*
import kotlin.math.max

@Composable
fun SchematicShopTab(
    project: CircuitProject,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onExportNet: () -> Unit,
    onExportCir: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var copiedBanner by remember { mutableStateOf<String?>(null) }
    var schemZoom by remember { mutableFloatStateOf(1f) }
    var schemPan by remember { mutableStateOf(Offset.Zero) }
    val textMeasurer = rememberTextMeasurer()

    val filteredPinRows = remember(project, searchQuery) {
        val q = searchQuery.trim().lowercase()
        project.components.flatMap { comp ->
            comp.pins.map { pin -> Triple(comp, pin, "${comp.id} ${comp.name} ${pin.net} ${pin.coord} ${pin.perfCoord}".lowercase()) }
        }.filter { (_, _, hay) -> q.isEmpty() || hay.contains(q) }
    }

    val totalBomCost = remember(project) {
        project.bomItems.sumOf { it.estimatedUnitPrice * it.quantity }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- 1. Auto-Drawn Vector Schematic ---
        Card(
            colors = CardDefaults.cardColors(containerColor = ForgeSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-Drawn Circuit Schematic", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                    TextButton(onClick = { schemZoom = 1f; schemPan = Offset.Zero }) {
                        Text("Reset Zoom")
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF07111E))
                        .border(1.dp, TraceCyanMuted, RoundedCornerShape(12.dp))
                        .pointerInput(project) {
                            detectTransformGestures { _, panChange, zoomChange, _ ->
                                schemZoom = (schemZoom * zoomChange).coerceIn(0.75f, 2.8f)
                                schemPan = Offset(
                                    (schemPan.x + panChange.x).coerceIn(-600f, 600f),
                                    (schemPan.y + panChange.y).coerceIn(-400f, 400f)
                                )
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawAutoSchematic(
                            project = project,
                            zoom = schemZoom,
                            pan = schemPan,
                            textMeasurer = textMeasurer
                        )
                    }
                }

                // Expansion & off-board wiring summary
                if (project.projectMeta.expansionNotes.isNotBlank()) {
                    Text(
                        text = "Build & Mod Notes: ${project.projectMeta.expansionNotes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
            }
        }

        // --- 2. Netlist & SPICE Exports ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onExportNet,
                modifier = Modifier.weight(1f).height(48.dp).testTag("export_net_button")
            ) {
                Icon(Icons.Outlined.Description, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export .NET")
            }
            FilledTonalButton(
                onClick = onExportCir,
                modifier = Modifier.weight(1f).height(48.dp).testTag("export_cir_button")
            ) {
                Icon(Icons.Outlined.Code, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export SPICE .CIR")
            }
        }

        // --- 3. Searchable Pin-to-Pin Schedule ---
        Card(
            colors = CardDefaults.cardColors(containerColor = ForgeSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Pin-to-Pin Wiring Schedule", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Filter by part ID, net, BB hole, or PCB pad...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_schedule_search")
                )

                filteredPinRows.take(30).forEach { (comp, pin, _) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ForgeBgDeep)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${comp.id}.${pin.pin}",
                            style = MaterialTheme.typography.labelMedium,
                            color = HighlightYellow,
                            modifier = Modifier.width(84.dp)
                        )
                        Text(
                            text = pin.net,
                            style = MaterialTheme.typography.labelMedium,
                            color = TraceCyan,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "BB:${pin.coord} | PCB:${pin.perfCoord}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PcbEmeraldBright
                        )
                    }
                }
            }
        }

        // --- 4. Bill of Materials (BOM) Table ---
        Card(
            colors = CardDefaults.cardColors(containerColor = ForgeSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Bill of Materials (BOM)", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                    Text(
                        text = "Est. Total: $${"%.2f".format(totalBomCost)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = PcbEmeraldBright
                    )
                }

                copiedBanner?.let {
                    Text(
                        text = "Copied: $it",
                        style = MaterialTheme.typography.labelSmall,
                        color = PcbEmeraldBright
                    )
                }

                project.bomItems.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ForgeBgDeep)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${item.quantity}x ${item.partName} (${item.value})",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary
                            )
                            Text(
                                text = "${item.componentIds.joinToString(", ")} • ${item.purchaseKeyword}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(item.copyString))
                                copiedBanner = item.copyString
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("copy_bom_$idx")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Copy ${item.partName} search string",
                                tint = TraceCyan
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawAutoSchematic(
    project: CircuitProject,
    zoom: Float,
    pan: Offset,
    textMeasurer: TextMeasurer
) {
    // Blueprint Grid
    val grid = 24f * zoom
    var gx = pan.x % grid
    while (gx < size.width) {
        drawLine(Color(0xFF0E1D33), Offset(gx, 0f), Offset(gx, size.height), 1f)
        gx += grid
    }
    var gy = pan.y % grid
    while (gy < size.height) {
        drawLine(Color(0xFF0E1D33), Offset(0f, gy), Offset(size.width, gy), 1f)
        gy += grid
    }

    val vccY = 38f * zoom + pan.y
    val gndY = size.height - 34f * zoom + pan.y
    val leftX = 36f * zoom + pan.x
    val stepX = (86f * zoom).coerceAtLeast(52f)
    val rightX = leftX + max(project.components.size, 4) * stepX

    // VCC & GND Buses
    drawLine(Color(0xFFEF4444), Offset(leftX, vccY), Offset(rightX, vccY), 2.5f)
    drawSchemText(textMeasurer, "VCC (${project.projectMeta.supplyVoltage})", Offset(leftX, vccY - 16f), Color(0xFFEF4444), 10f)

    drawLine(Color(0xFF64748B), Offset(leftX, gndY), Offset(rightX, gndY), 2.5f)
    drawSchemText(textMeasurer, "GND (0V)", Offset(leftX, gndY + 6f), Color(0xFF94A3B8), 10f)

    val midY = (vccY + gndY) / 2f

    // Draw each component left-to-right with IEEE symbols & net flags
    project.components.forEachIndexed { idx, comp ->
        val cx = leftX + 46f * zoom + idx * stepX
        val cy = when (comp.category.lowercase()) {
            "power", "diode" -> midY - 38f * zoom
            "ic", "transistor", "socket" -> midY
            else -> midY + (if (idx % 2 == 0) -14f else 22f) * zoom
        }

        drawSchemSymbol(comp, Offset(cx, cy), zoom, textMeasurer)

        // Vertical net drop wires to VCC / GND if pin matches
        val hasVcc = comp.pins.any { it.net.uppercase().let { n -> n.contains("VCC") || n.contains("V5") || n.contains("VIN") } }
        val hasGnd = comp.pins.any { it.net.uppercase().let { n -> n.contains("GND") || n.contains("VEE") } }

        if (hasVcc) {
            drawLine(Color(0xFFEF4444).copy(alpha = 0.7f), Offset(cx, cy - 18f * zoom), Offset(cx, vccY), 1.6f)
            drawCircle(Color(0xFFEF4444), 3.5f, Offset(cx, vccY))
        }
        if (hasGnd) {
            drawLine(Color(0xFF94A3B8).copy(alpha = 0.7f), Offset(cx, cy + 18f * zoom), Offset(cx, gndY), 1.6f)
            drawCircle(Color(0xFF94A3B8), 3.5f, Offset(cx, gndY))
        }

        // Signal bus link between consecutive stages
        if (idx < project.components.size - 1) {
            val nextX = cx + stepX
            drawLine(TraceCyan.copy(alpha = 0.55f), Offset(cx + 18f * zoom, cy), Offset(nextX - 18f * zoom, midY), 1.6f)
        }

        // Net flag pill on first non-power pin
        val sigNet = comp.pins.firstOrNull { !it.net.equals("GND", true) && !it.net.equals("VCC", true) }?.net
        if (sigNet != null) {
            drawSchemText(textMeasurer, sigNet, Offset(cx - 18f, cy + 22f * zoom), TraceCyan, 8.5f)
        }
    }
}

private fun DrawScope.drawSchemSymbol(
    comp: CircuitComponent,
    center: Offset,
    zoom: Float,
    textMeasurer: TextMeasurer
) {
    val s = 14f * zoom
    when (comp.category.lowercase()) {
        "resistor" -> {
            // IEEE zig-zag resistor
            val p = Path().apply {
                moveTo(center.x - s * 1.3f, center.y)
                lineTo(center.x - s * 0.8f, center.y)
                lineTo(center.x - s * 0.55f, center.y - s * 0.45f)
                lineTo(center.x - s * 0.15f, center.y + s * 0.45f)
                lineTo(center.x + s * 0.25f, center.y - s * 0.45f)
                lineTo(center.x + s * 0.65f, center.y + s * 0.45f)
                lineTo(center.x + s * 0.85f, center.y)
                lineTo(center.x + s * 1.3f, center.y)
            }
            drawPath(p, CopperAmber, style = Stroke(width = 2.4f))
        }
        "capacitor" -> {
            // Parallel plate capacitor
            drawLine(TraceCyan, Offset(center.x - s, center.y), Offset(center.x - s * 0.2f, center.y), 2.2f)
            drawLine(TraceCyan, Offset(center.x + s * 0.2f, center.y), Offset(center.x + s, center.y), 2.2f)
            drawLine(TraceCyan, Offset(center.x - s * 0.2f, center.y - s * 0.7f), Offset(center.x - s * 0.2f, center.y + s * 0.7f), 2.6f)
            drawLine(TraceCyan, Offset(center.x + s * 0.2f, center.y - s * 0.7f), Offset(center.x + s * 0.2f, center.y + s * 0.7f), 2.6f)
        }
        "diode" -> {
            val tri = Path().apply {
                moveTo(center.x - s * 0.5f, center.y - s * 0.55f)
                lineTo(center.x - s * 0.5f, center.y + s * 0.55f)
                lineTo(center.x + s * 0.4f, center.y)
                close()
            }
            drawPath(tri, PcbEmeraldBright, style = Stroke(width = 2.2f))
            drawLine(PcbEmeraldBright, Offset(center.x + s * 0.45f, center.y - s * 0.55f), Offset(center.x + s * 0.45f, center.y + s * 0.55f), 2.4f)
        }
        "ic", "transistor" -> {
            val tri = Path().apply {
                moveTo(center.x - s * 0.8f, center.y - s * 0.85f)
                lineTo(center.x - s * 0.8f, center.y + s * 0.85f)
                lineTo(center.x + s * 0.9f, center.y)
                close()
            }
            drawPath(tri, Color(0xFF1E293B))
            drawPath(tri, HighlightYellow, style = Stroke(width = 2.2f))
        }
        else -> {
            drawRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(center.x - s * 0.8f, center.y - s * 0.6f),
                size = Size(s * 1.6f, s * 1.2f)
            )
            drawRect(
                color = PcbEmerald,
                topLeft = Offset(center.x - s * 0.8f, center.y - s * 0.6f),
                size = Size(s * 1.6f, s * 1.2f),
                style = Stroke(width = 2f)
            )
        }
    }

    drawSchemText(textMeasurer, comp.id, Offset(center.x - 12f, center.y - s * 1.45f), HighlightYellow, 9.5f)
    drawSchemText(textMeasurer, comp.value, Offset(center.x - 16f, center.y + s * 0.85f), InkPrimary, 8.5f)
}

private fun DrawScope.drawSchemText(
    textMeasurer: TextMeasurer,
    text: String,
    topLeft: Offset,
    color: Color,
    sizeSp: Float
) {
    val res = textMeasurer.measure(
        AnnotatedString(text),
        TextStyle(color = color, fontSize = sizeSp.sp, fontWeight = FontWeight.SemiBold)
    )
    drawText(res, topLeft = topLeft)
}
