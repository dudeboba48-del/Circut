package com.example.ui.tabs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.*

private data class Vec3(val x: Float, val y: Float, val z: Float)

private data class RenderQuad(
    val pts: List<Offset>,
    val depth: Float,
    val fill: Color,
    val stroke: Color? = null,
    val componentId: String? = null,
    val label: String? = null
)

private data class HitBox(
    val componentId: String,
    val minX: Float,
    val minY: Float,
    val maxX: Float,
    val maxY: Float,
    val depth: Float
)

@Composable
fun Viewer3DTab(
    project: CircuitProject,
    isPerfboard: Boolean,
    explodeFactor: Float,
    selectedComponentId: String?,
    onSetPerfboard: (Boolean) -> Unit,
    onSetExplodeFactor: (Float) -> Unit,
    onSelectComponent: (String?) -> Unit,
    onExportGlb: (Boolean) -> Unit,
    onExportUsdz: (Boolean) -> Unit,
    onExportStl: (Boolean) -> Unit,
    onExportScad: () -> Unit,
    modifier: Modifier = Modifier
) {
    var yawDeg by remember { mutableFloatStateOf(-34f) }
    var pitchDeg by remember { mutableFloatStateOf(36f) }
    var zoom by remember { mutableFloatStateOf(1.0f) }
    val hitBoxes = remember { mutableStateListOf<HitBox>() }
    val textMeasurer = rememberTextMeasurer()

    val selectedComponent = project.components.find { it.id == selectedComponentId }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- Board Mode Toggle & Zoom Controls ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !isPerfboard,
                onClick = { onSetPerfboard(false) },
                label = { Text("Breadboard 3D") },
                leadingIcon = { Icon(Icons.Outlined.GridOn, null, Modifier.size(16.dp)) },
                modifier = Modifier.testTag("view3d_breadboard_toggle")
            )
            FilterChip(
                selected = isPerfboard,
                onClick = { onSetPerfboard(true) },
                label = { Text("5x7 Perfboard 3D") },
                leadingIcon = { Icon(Icons.Outlined.DeveloperBoard, null, Modifier.size(16.dp)) },
                modifier = Modifier.testTag("view3d_perfboard_toggle")
            )
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = { zoom = (zoom + 0.18f).coerceAtMost(2.2f) },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom In", tint = InkPrimary)
            }
            IconButton(
                onClick = { zoom = (zoom - 0.18f).coerceAtLeast(0.6f) },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom Out", tint = InkPrimary)
            }
            IconButton(
                onClick = { yawDeg = -34f; pitchDeg = 36f; zoom = 1.0f },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Reset Camera", tint = TraceCyan)
            }
        }

        // --- Interactive 3D Viewport ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF060A12))
                .border(1.dp, ForgeSurfaceBorder, RoundedCornerShape(16.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        yawDeg = (yawDeg + dragAmount.x * 0.45f) % 360f
                        pitchDeg = (pitchDeg + dragAmount.y * 0.35f).coerceIn(10f, 82f)
                    }
                }
                .pointerInput(project, isPerfboard, explodeFactor) {
                    detectTapGestures { tapOffset ->
                        val hit = hitBoxes
                            .filter {
                                tapOffset.x in it.minX..it.maxX &&
                                    tapOffset.y in it.minY..it.maxY
                            }
                            .minByOrNull { it.depth }
                        onSelectComponent(hit?.componentId)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                hitBoxes.clear()
                draw3DCircuitScene(
                    project = project,
                    isPerfboard = isPerfboard,
                    yawDeg = yawDeg,
                    pitchDeg = pitchDeg,
                    zoom = zoom,
                    explodeFactor = explodeFactor,
                    selectedId = selectedComponentId,
                    outHitBoxes = hitBoxes,
                    textMeasurer = textMeasurer
                )
            }

            // Orbit / Tap hint badge
            Surface(
                color = ForgeSurface.copy(alpha = 0.82f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = "Drag to Orbit • Tap Part to Inspect",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // --- Exploded View Slider ---
        Card(
            colors = CardDefaults.cardColors(containerColor = ForgeSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Layers, contentDescription = null, tint = CopperAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Exploded View", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                    }
                    Text("${(explodeFactor * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = CopperAmber)
                }
                Slider(
                    value = explodeFactor,
                    onValueChange = onSetExplodeFactor,
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("exploded_view_slider")
                )
            }
        }

        // --- Click-to-Inspect Pin & Net Card ---
        if (selectedComponent != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = ForgeSurfaceElevated),
                border = androidx.compose.foundation.BorderStroke(1.dp, TraceCyan.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inspector_card")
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
                        Text(
                            text = "${selectedComponent.id}: ${selectedComponent.name} (${selectedComponent.value})",
                            style = MaterialTheme.typography.titleMedium,
                            color = TraceCyan
                        )
                        IconButton(onClick = { onSelectComponent(null) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Inspector", tint = InkSecondary)
                        }
                    }
                    Text(selectedComponent.description, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    HorizontalDivider(color = ForgeSurfaceBorder)
                    selectedComponent.pins.forEach { pin ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Pin ${pin.pin}${pin.polarity?.let { " ($it)" } ?: ""}",
                                style = MaterialTheme.typography.labelMedium,
                                color = InkPrimary
                            )
                            Text(
                                text = "Net: ${pin.net}  •  BB: ${pin.coord}  •  PCB: ${pin.perfCoord}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PcbEmeraldBright
                            )
                        }
                    }
                }
            }
        }

        // --- 3D Binary & Parametric CAD Exports ---
        Card(
            colors = CardDefaults.cardColors(containerColor = ForgeSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("3D CAD & AR Exports", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onExportGlb(isPerfboard) },
                        modifier = Modifier.height(44.dp).testTag("export_glb_button")
                    ) { Text(".GLB (glTF 2.0)") }

                    FilledTonalButton(
                        onClick = { onExportUsdz(isPerfboard) },
                        modifier = Modifier.height(44.dp).testTag("export_usdz_button")
                    ) { Text(".USDZ (AR)") }

                    FilledTonalButton(
                        onClick = { onExportStl(isPerfboard) },
                        modifier = Modifier.height(44.dp).testTag("export_stl_button")
                    ) { Text(".STL (Mesh)") }

                    OutlinedButton(
                        onClick = onExportScad,
                        modifier = Modifier.height(44.dp).testTag("export_scad_button")
                    ) { Text(".SCAD (OpenSCAD)") }
                }
            }
        }
    }
}

private fun DrawScope.draw3DCircuitScene(
    project: CircuitProject,
    isPerfboard: Boolean,
    yawDeg: Float,
    pitchDeg: Float,
    zoom: Float,
    explodeFactor: Float,
    selectedId: String?,
    outHitBoxes: MutableList<HitBox>,
    textMeasurer: TextMeasurer
) {
    val yaw = Math.toRadians(yawDeg.toDouble()).toFloat()
    val pitch = Math.toRadians(pitchDeg.toDouble()).toFloat()
    val cosY = cos(yaw); val sinY = sin(yaw)
    val cosP = cos(pitch); val sinP = sin(pitch)

    val worldW = if (isPerfboard) 70f else 160f
    val worldD = if (isPerfboard) 50f else 54f
    val cx = worldW / 2f
    val cz = worldD / 2f

    val camScale = (min(size.width, size.height) / (if (isPerfboard) 90f else 175f)) * zoom
    val screenCenter = Offset(size.width / 2f, size.height * 0.58f)

    fun projectPoint(v: Vec3): Pair<Offset, Float> {
        val x = v.x - cx
        val y = v.y
        val z = v.z - cz

        val x1 = x * cosY - z * sinY
        val z1 = x * sinY + z * cosY

        val y2 = y * cosP - z1 * sinP
        val z2 = y * sinP + z1 * cosP

        val persp = 420f / (420f - z2)
        val sx = screenCenter.x + x1 * camScale * persp
        val sy = screenCenter.y - y2 * camScale * persp
        return Offset(sx, sy) to z2
    }

    // Subtle Isometric Reference Grid
    val gridSpan = if (isPerfboard) 50f else 95f
    val step = 12f
    var g = -gridSpan
    while (g <= gridSpan) {
        val (a, _) = projectPoint(Vec3(cx + g, -1f, cz - gridSpan))
        val (b, _) = projectPoint(Vec3(cx + g, -1f, cz + gridSpan))
        drawLine(Color(0xFF141E30), a, b, strokeWidth = 1f)
        val (c, _) = projectPoint(Vec3(cx - gridSpan, -1f, cz + g))
        val (d, _) = projectPoint(Vec3(cx + gridSpan, -1f, cz + g))
        drawLine(Color(0xFF141E30), c, d, strokeWidth = 1f)
        g += step
    }

    val quads = mutableListOf<RenderQuad>()

    fun addBox3D(
        x: Float, y: Float, z: Float,
        w: Float, h: Float, d: Float,
        baseColor: Color,
        strokeColor: Color? = Color.Black.copy(alpha = 0.25f),
        compId: String? = null,
        label: String? = null
    ) {
        val p0 = Vec3(x, y, z)
        val p1 = Vec3(x + w, y, z)
        val p2 = Vec3(x + w, y, z + d)
        val p3 = Vec3(x, y, z + d)
        val p4 = Vec3(x, y + h, z)
        val p5 = Vec3(x + w, y + h, z)
        val p6 = Vec3(x + w, y + h, z + d)
        val p7 = Vec3(x, y + h, z + d)

        val proj = listOf(p0, p1, p2, p3, p4, p5, p6, p7).map { projectPoint(it) }
        if (compId != null) {
            val xs = proj.map { it.first.x }
            val ys = proj.map { it.first.y }
            val avgDepth = proj.map { it.second }.average().toFloat()
            outHitBoxes.add(HitBox(compId, xs.min(), ys.min(), xs.max(), ys.max(), avgDepth))
        }

        val faces = listOf(
            listOf(4, 5, 6, 7) to 1.05f, // Top (brightest)
            listOf(0, 1, 2, 3) to 0.55f, // Bottom
            listOf(0, 1, 5, 4) to 0.85f, // Front
            listOf(2, 3, 7, 6) to 0.72f, // Back
            listOf(1, 2, 6, 5) to 0.92f, // Right
            listOf(3, 0, 4, 7) to 0.68f  // Left
        )
        faces.forEachIndexed { idx, (indices, shade) ->
            val pts = indices.map { proj[it].first }
            val depth = indices.map { proj[it].second }.average().toFloat()
            val shaded = Color(
                red = (baseColor.red * shade).coerceIn(0f, 1f),
                green = (baseColor.green * shade).coerceIn(0f, 1f),
                blue = (baseColor.blue * shade).coerceIn(0f, 1f),
                alpha = baseColor.alpha
            )
            quads.add(
                RenderQuad(
                    pts = pts,
                    depth = depth,
                    fill = shaded,
                    stroke = strokeColor,
                    componentId = compId,
                    label = if (idx == 0) label else null
                )
            )
        }
    }

    // --- 1. Base Substrate ---
    val boardHeight = if (isPerfboard) 2.0f else 8.5f
    val boardColor = if (isPerfboard) Color(0xFF0E543A) else Color(0xFFE5E2D8)
    addBox3D(0f, 0f, 0f, worldW, boardHeight, worldD, boardColor)

    // Board surface details (rails/trench or copper pads)
    if (!isPerfboard) {
        // Red & blue power rail stripes + center trench
        addBox3D(2f, boardHeight + 0.05f, 3f, worldW - 4f, 0.2f, 1.0f, Color(0xFFEF4444), null)
        addBox3D(2f, boardHeight + 0.05f, worldD - 4f, worldW - 4f, 0.2f, 1.0f, Color(0xFF3B82F6), null)
        addBox3D(2f, boardHeight - 0.6f, worldD / 2f - 1.5f, worldW - 4f, 0.7f, 3.0f, Color(0xFFC6C2B6), null)
    } else {
        // Copper solder bridges on bottom/top
        project.perfboardTraces.forEach { trace ->
            val pa = CoordUtils.parsePerfCoord(trace.startPerf)
            val pb = CoordUtils.parsePerfCoord(trace.endPerf)
            if (!pa.isOffboard && !pb.isOffboard) {
                val ax = pa.col * 2.54f + 4.5f
                val az = pa.row * 2.54f + 2.2f
                val bx = pb.col * 2.54f + 4.5f
                val bz = pb.row * 2.54f + 2.2f
                val tColor = if (trace.type == TraceType.SOLDER_BRIDGE) Color(0xFFF59E0B) else CoordUtils.parseHexColor(trace.colorHex)
                val yOff = if (trace.type == TraceType.SOLDER_BRIDGE) -0.4f else boardHeight + 1.5f + explodeFactor * 10f
                val (pA, _) = projectPoint(Vec3(ax, yOff, az))
                val (pB, _) = projectPoint(Vec3(bx, yOff, bz))
                drawLine(tColor, pA, pB, strokeWidth = 3f)
            }
        }
    }

    // --- 2. 3D Components ---
    fun compAnchor(pin: PinSpec): Pair<Float, Float> {
        return if (isPerfboard) {
            val p = CoordUtils.parsePerfCoord(pin.perfCoord)
            if (p.isOffboard) (p.col * 2.54f + 4.5f) to (worldD + 11f)
            else (p.col * 2.54f + 4.5f) to (p.row * 2.54f + 2.2f)
        } else {
            val b = CoordUtils.parseBreadboardCoord(pin.coord)
            if (b.isOffboard) (b.col * 2.54f + 2.5f) to (worldD + 12f)
            else (b.col * 2.54f + 2.5f) to (b.row * 3.4f + 3.5f)
        }
    }

    project.components.forEachIndexed { idx, comp ->
        val pts = comp.pins.map { compAnchor(it) }
        val minX = pts.minOfOrNull { it.first } ?: 15f
        val maxX = pts.maxOfOrNull { it.first } ?: (minX + 5f)
        val minZ = pts.minOfOrNull { it.second } ?: 15f
        val maxZ = pts.maxOfOrNull { it.second } ?: (minZ + 5f)
        val w = max(3.6f, maxX - minX + 2.2f)
        val d = max(3.2f, maxZ - minZ + 2.2f)
        val h = when (comp.packageType.lowercase()) {
            "capacitor_electrolytic" -> 11f
            "regulator_to220" -> 14f
            "potentiometer" -> 12f
            "terminal_block" -> 9f
            "ic_dip8", "ic_dip14" -> 4.5f
            "led" -> 7.5f
            else -> 3.6f
        }
        val lift = explodeFactor * (14f + (idx % 3) * 5f + if (comp.mountType == "socketed") 10f else 0f)
        val baseY = boardHeight + 1.2f + lift
        val isSelected = comp.id == selectedId

        // Alignment guide line during Exploded View
        if (explodeFactor > 0.04f) {
            val (botPt, _) = projectPoint(Vec3((minX + maxX) / 2f, boardHeight, (minZ + maxZ) / 2f))
            val (topPt, _) = projectPoint(Vec3((minX + maxX) / 2f, baseY, (minZ + maxZ) / 2f))
            drawLine(
                Color(0xFF475569),
                botPt,
                topPt,
                strokeWidth = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))
            )
        }

        val bodyColor = when {
            isSelected -> HighlightYellow
            comp.packageType == "resistor" -> Color(0xFFD6BA8A)
            comp.packageType == "capacitor_electrolytic" -> Color(0xFF1D4ED8)
            comp.packageType == "capacitor_film" -> Color(0xFFDC2626)
            comp.packageType == "capacitor_ceramic" -> Color(0xFFD97706)
            comp.packageType == "led" -> Color(0xFF10B981)
            comp.packageType.contains("ic") || comp.packageType.contains("socket") -> Color(0xFF1E293B)
            comp.packageType == "regulator_to220" -> Color(0xFF334155)
            comp.packageType == "terminal_block" -> Color(0xFF0284C7)
            else -> Color(0xFF475569)
        }

        addBox3D(
            x = minX - 1.1f,
            y = baseY,
            z = minZ - 1.1f,
            w = w,
            h = h,
            d = d,
            baseColor = bodyColor,
            strokeColor = if (isSelected) HighlightYellow else Color.Black.copy(alpha = 0.35f),
            compId = comp.id,
            label = comp.id
        )

        // Resistor 3D color bands
        if (comp.packageType == "resistor") {
            val bands = ResistorColorCalculator.get4Bands(comp.value)
            bands.forEachIndexed { bi, bCol ->
                val bx = (minX - 1.1f) + w * (0.18f + bi * 0.2f)
                addBox3D(bx, baseY + 0.1f, minZ - 1.15f, w * 0.08f, h + 0.1f, d + 0.1f, bCol, null)
            }
        }

        // TO-220 silver metal heatsink tab
        if (comp.packageType == "regulator_to220") {
            addBox3D(minX - 1.0f, baseY + h, minZ - 1.0f, w - 0.2f, 5.5f, 1.0f, Color(0xFFCBD5E1))
        }
    }

    // --- Depth-sort & draw all 3D polygons ---
    quads.sortBy { it.depth }
    quads.forEach { q ->
        val path = Path().apply {
            moveTo(q.pts[0].x, q.pts[0].y)
            for (i in 1 until q.pts.size) lineTo(q.pts[i].x, q.pts[i].y)
            close()
        }
        drawPath(path, q.fill)
        q.stroke?.let { st ->
            drawPath(path, st, style = Stroke(width = if (q.componentId == selectedId) 2.2f else 1f))
        }
        q.label?.let { lbl ->
            val center = Offset(q.pts.map { it.x }.average().toFloat(), q.pts.map { it.y }.average().toFloat())
            val res = textMeasurer.measure(
                AnnotatedString(lbl),
                TextStyle(color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            )
            drawText(res, topLeft = Offset(center.x - res.size.width / 2f, center.y - res.size.height / 2f))
        }
    }

    // --- 3. 3D Parabolic Jumper Wires (Breadboard mode) ---
    if (!isPerfboard) {
        project.jumperWires.forEach { wire ->
            val a = CoordUtils.parseBreadboardCoord(wire.startCoord)
            val b = CoordUtils.parseBreadboardCoord(wire.endCoord)
            val ax = a.col * 2.54f + 2.5f
            val az = if (a.isOffboard) worldD + 12f else a.row * 3.4f + 3.5f
            val bx = b.col * 2.54f + 2.5f
            val bz = if (b.isOffboard) worldD + 12f else b.row * 3.4f + 3.5f
            val wCol = CoordUtils.parseHexColor(wire.colorHex)
            val liftY = boardHeight + explodeFactor * 16f
            val midY = liftY + 11f
            val (p0, _) = projectPoint(Vec3(ax, liftY, az))
            val (pMid, _) = projectPoint(Vec3((ax + bx) / 2f, midY, (az + bz) / 2f))
            val (p1, _) = projectPoint(Vec3(bx, liftY, bz))

            val curve = Path().apply {
                moveTo(p0.x, p0.y)
                quadraticTo(pMid.x, pMid.y, p1.x, p1.y)
            }
            drawPath(curve, wCol, style = Stroke(width = 3.2f))
        }
    }
}
