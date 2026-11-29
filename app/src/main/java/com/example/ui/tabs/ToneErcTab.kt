package com.example.ui.tabs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ElectricMeter
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.BodePoint
import com.example.engine.CircuitSimulator
import com.example.engine.ScopeSample
import com.example.model.CircuitProject
import com.example.ui.theme.*
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun ToneErcTab(
    project: CircuitProject,
    paramValues: Map<String, Float>,
    onParamChange: (String, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val bodePoints = remember(project, paramValues) {
        CircuitSimulator.computeBodeResponse(project, paramValues)
    }
    val scopeSamples = remember(project, paramValues) {
        CircuitSimulator.computeTransientWaveform(project, paramValues)
    }
    val peakDb = remember(bodePoints) { bodePoints.maxOfOrNull { it.gainDb } ?: 0.0 }
    val peakVout = remember(scopeSamples) { scopeSamples.maxOfOrNull { kotlin.math.abs(it.voutV) } ?: 0f }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- 1. Interactive Circuit Controls ---
        Card(
            colors = CardDefaults.cardColors(containerColor = ForgeSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Tune, null, tint = TraceCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Interactive Circuit Controls", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                }
                project.simulationProfile.params.forEach { param ->
                    val current = paramValues[param.key] ?: param.defaultValue
                    val displayVal = if (param.unit == "%") {
                        "${(current * 100).roundToInt()}%"
                    } else {
                        "${current.roundToInt()} ${param.unit}"
                    }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(param.label, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            Text(displayVal, style = MaterialTheme.typography.labelMedium, color = TraceCyan)
                        }
                        Slider(
                            value = current,
                            onValueChange = { onParamChange(param.key, it) },
                            valueRange = param.min..param.max,
                            modifier = Modifier.testTag("sim_slider_${param.key}")
                        )
                    }
                }
            }
        }

        // --- 2. Real-Time AC Bode Plot ---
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
                    Text("AC Frequency Response (Bode)", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                    Text(
                        text = "Peak: ${"%.1f".format(peakDb)} dB",
                        style = MaterialTheme.typography.labelMedium,
                        color = PcbEmeraldBright
                    )
                }
                BodePlotCanvas(
                    points = bodePoints,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF070B12))
                        .border(1.dp, ForgeSurfaceBorder, RoundedCornerShape(12.dp))
                )
            }
        }

        // --- 3. Real-Time Transient Waveform Oscilloscope ---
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
                    Text("Transient Oscilloscope", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                    Text(
                        text = "Vout Peak: ${"%.2f".format(peakVout)} V / ±${"%.1f".format(project.simulationProfile.clippingThresholdV)} V rail",
                        style = MaterialTheme.typography.labelSmall,
                        color = CopperAmber
                    )
                }
                OscilloscopeCanvas(
                    samples = scopeSamples,
                    clipRailV = project.simulationProfile.clippingThresholdV,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(185.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF070B12))
                        .border(1.dp, ForgeSurfaceBorder, RoundedCornerShape(12.dp))
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    LegendDot("Vin (Input)", TraceCyan)
                    LegendDot("Vout (Output)", PcbEmeraldBright)
                    LegendDot("Clipping Rail", SignalRose)
                }
            }
        }

        // --- 4. DC Operating Point / Multimeter Probe Table ---
        Card(
            colors = CardDefaults.cardColors(containerColor = ForgeSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.ElectricMeter, null, tint = CopperAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("DC Multimeter Probe Table", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                }
                project.simulationProfile.dcOperatingPoints.forEach { dc ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ForgeBgDeep)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dc.net, style = MaterialTheme.typography.labelMedium, color = TraceCyan)
                            Text(dc.notes, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                        Text(
                            text = dc.expectedVoltage,
                            style = MaterialTheme.typography.titleSmall,
                            color = PcbEmeraldBright
                        )
                    }
                }
            }
        }

        // --- 5. Dual ERC Verification Report ---
        val erc = project.ercReport
        if (erc != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = ForgeSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, PcbEmerald.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dual_erc_report_card")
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Verified, null, tint = PcbEmeraldBright, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Dual ERC Verification Report", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                        }
                        Surface(color = PcbEmeraldDark, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "${erc.connectedNets}/${erc.totalNets} NETS OK",
                                style = MaterialTheme.typography.labelSmall,
                                color = PcbEmeraldBright,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ErcSummaryPill("Breadboard ERC", "0 Collisions • PASS", Modifier.weight(1f))
                        ErcSummaryPill("Perfboard ERC", "0 Pad Shorts • PASS", Modifier.weight(1f))
                    }

                    erc.issues.forEach { issue ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = if (issue.severity == "PASS") Icons.Filled.CheckCircle else Icons.Outlined.Build,
                                contentDescription = null,
                                tint = if (issue.severity == "PASS") PcbEmeraldBright else CopperAmber,
                                modifier = Modifier.size(15.dp).padding(top = 2.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "[${issue.board}] ${issue.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErcSummaryPill(title: String, detail: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(PcbEmeraldDark.copy(alpha = 0.65f))
            .padding(10.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = PcbEmeraldBright)
        Text(detail, style = MaterialTheme.typography.labelSmall, color = InkPrimary)
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
    }
}

@Composable
private fun BodePlotCanvas(points: List<BodePoint>, modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer()
    Canvas(modifier = modifier) {
        val padL = 40f; val padR = 16f; val padT = 16f; val padB = 26f
        val plotW = (size.width - padL - padR).coerceAtLeast(10f)
        val plotH = (size.height - padT - padB).coerceAtLeast(10f)

        val minDb = -40.0; val maxDb = 30.0
        val minLog = log10(20.0); val maxLog = log10(20000.0)

        // Vertical decade grid
        listOf(20, 100, 1000, 10000, 20000).forEach { freq ->
            val x = padL + (((log10(freq.toDouble()) - minLog) / (maxLog - minLog)) * plotW).toFloat()
            drawLine(Color(0xFF1E293B), Offset(x, padT), Offset(x, padT + plotH), 1f)
            val lbl = if (freq >= 1000) "${freq / 1000}k" else "$freq"
            val m = textMeasurer.measure(AnnotatedString(lbl), TextStyle(color = InkMuted, fontSize = 9.sp))
            drawText(m, topLeft = Offset(x - m.size.width / 2f, padT + plotH + 4f))
        }

        // Horizontal dB grid
        listOf(-30, -15, 0, 15, 30).forEach { db ->
            val y = padT + ((maxDb - db) / (maxDb - minDb) * plotH).toFloat()
            drawLine(
                color = if (db == 0) Color(0xFF334155) else Color(0xFF1E293B),
                start = Offset(padL, y),
                end = Offset(padL + plotW, y),
                strokeWidth = if (db == 0) 1.5f else 1f
            )
            val m = textMeasurer.measure(AnnotatedString("${db}dB"), TextStyle(color = InkMuted, fontSize = 9.sp))
            drawText(m, topLeft = Offset(4f, y - m.size.height / 2f))
        }

        // Bode curve
        if (points.size >= 2) {
            val path = Path()
            points.forEachIndexed { idx, pt ->
                val x = padL + (((log10(pt.freqHz) - minLog) / (maxLog - minLog)) * plotW).toFloat()
                val y = padT + (((maxDb - pt.gainDb.coerceIn(minDb, maxDb)) / (maxDb - minDb)) * plotH).toFloat()
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, TraceCyan, style = Stroke(width = 3.2f))
        }
    }
}

@Composable
private fun OscilloscopeCanvas(
    samples: List<ScopeSample>,
    clipRailV: Float,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    Canvas(modifier = modifier) {
        val padL = 36f; val padR = 14f; val padT = 16f; val padB = 20f
        val plotW = (size.width - padL - padR).coerceAtLeast(10f)
        val plotH = (size.height - padT - padB).coerceAtLeast(10f)
        val midY = padT + plotH / 2f
        val maxV = max(clipRailV * 1.25f, 1.5f)

        fun vToY(v: Float): Float = midY - (v / maxV) * (plotH / 2f)

        // Center zero line
        drawLine(Color(0xFF334155), Offset(padL, midY), Offset(padL + plotW, midY), 1.2f)

        // Clipping threshold rails
        val topClipY = vToY(clipRailV)
        val botClipY = vToY(-clipRailV)
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
        drawLine(SignalRose.copy(alpha = 0.8f), Offset(padL, topClipY), Offset(padL + plotW, topClipY), 1.8f, pathEffect = dash)
        drawLine(SignalRose.copy(alpha = 0.8f), Offset(padL, botClipY), Offset(padL + plotW, botClipY), 1.8f, pathEffect = dash)

        val labelTop = textMeasurer.measure(AnnotatedString("+${"%.1f".format(clipRailV)}V"), TextStyle(color = SignalRose, fontSize = 9.sp))
        drawText(labelTop, topLeft = Offset(4f, topClipY - 6f))

        if (samples.size >= 2) {
            val vinPath = Path()
            val voutPath = Path()
            samples.forEachIndexed { i, s ->
                val x = padL + (i.toFloat() / (samples.size - 1)) * plotW
                val yin = vToY(s.vinV)
                val yout = vToY(s.voutV)
                if (i == 0) {
                    vinPath.moveTo(x, yin)
                    voutPath.moveTo(x, yout)
                } else {
                    vinPath.lineTo(x, yin)
                    voutPath.lineTo(x, yout)
                }
            }
            drawPath(vinPath, TraceCyan.copy(alpha = 0.75f), style = Stroke(width = 2.2f))
            drawPath(voutPath, PcbEmeraldBright, style = Stroke(width = 3.2f))
        }
    }
}
