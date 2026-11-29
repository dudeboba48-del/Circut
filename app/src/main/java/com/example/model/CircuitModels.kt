package com.example.model

import androidx.compose.ui.graphics.Color
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

enum class WorkbenchTab(val label: String) {
    STEP_GUIDE("Step Guide"),
    VIEW_3D("3D Model"),
    TONE_ERC("Tone & ERC"),
    SCHEMATIC_SHOP("Schematic & Shop")
}

enum class BuildPhase(val title: String) {
    BREADBOARD("Phase 1: 830-Pt Breadboard"),
    PERFBOARD("Phase 2: 5x7 cm Perfboard")
}

enum class TraceType {
    SOLDER_BRIDGE,
    WIRE_JUMPER
}

data class ProjectMeta(
    val id: String,
    val title: String,
    val summary: String,
    val supplyVoltage: String,
    val partCount: Int,
    val wireCount: Int,
    val expansionNotes: String
)

data class PinSpec(
    val pin: String,
    val net: String,
    val coord: String,
    val perfCoord: String,
    val polarity: String? = null
)

data class CircuitComponent(
    val id: String,
    val name: String,
    val value: String,
    val packageType: String,
    val category: String,
    val mountType: String,
    val description: String,
    val purchaseKeyword: String,
    val estimatedPrice: Double,
    val pins: List<PinSpec>
)

data class JumperWire(
    val id: String,
    val startCoord: String,
    val endCoord: String,
    val net: String,
    val colorName: String,
    val colorHex: String,
    val kidTip: String
)

data class PerfboardTrace(
    val id: String,
    val type: TraceType,
    val startPerf: String,
    val endPerf: String,
    val net: String,
    val colorHex: String,
    val note: String
)

data class BomItem(
    val partName: String,
    val value: String,
    val quantity: Int,
    val componentIds: List<String>,
    val purchaseKeyword: String,
    val estimatedUnitPrice: Double,
    val copyString: String
)

data class DcProbePoint(
    val net: String,
    val expectedVoltage: String,
    val notes: String
)

data class SimParam(
    val key: String,
    val label: String,
    val min: Float,
    val max: Float,
    val defaultValue: Float,
    val unit: String
)

data class SimulationProfile(
    val topology: String, // "PREAMP", "HEADPHONE_AMP", "SYNTH_555", "REGULATOR"
    val supplyRailV: Float,
    val clippingThresholdV: Float,
    val baseGainDb: Float,
    val baseCutoffHz: Float,
    val highPassHz: Float,
    val params: List<SimParam>,
    val dcOperatingPoints: List<DcProbePoint>
)

data class ErcIssue(
    val board: String, // "Breadboard" or "Perfboard"
    val severity: String, // "REPAIRED", "PASS", "WARN"
    val message: String
)

data class ErcReport(
    val breadboardPassed: Boolean,
    val perfboardPassed: Boolean,
    val breadboardCollisionCount: Int,
    val perfboardCollisionCount: Int,
    val repairedCount: Int,
    val totalNets: Int,
    val connectedNets: Int,
    val issues: List<ErcIssue>
)

data class CircuitProject(
    val projectMeta: ProjectMeta,
    val components: List<CircuitComponent>,
    val jumperWires: List<JumperWire>,
    val perfboardTraces: List<PerfboardTrace>,
    val bomItems: List<BomItem>,
    val simulationProfile: SimulationProfile,
    val ercReport: ErcReport? = null
)

sealed interface BuildStep {
    val stepTitle: String
    val subtitle: String
    val tip: String
    val polarityAlert: String?
    val highlightCoords: List<String>

    data class PlaceComponent(
        val component: CircuitComponent,
        val isPerfboard: Boolean,
        override val stepTitle: String,
        override val subtitle: String,
        override val tip: String,
        override val polarityAlert: String?,
        override val highlightCoords: List<String>
    ) : BuildStep

    data class PlaceWire(
        val wire: JumperWire,
        override val stepTitle: String,
        override val subtitle: String,
        override val tip: String,
        override val polarityAlert: String? = null,
        override val highlightCoords: List<String>
    ) : BuildStep

    data class PlaceTrace(
        val trace: PerfboardTrace,
        override val stepTitle: String,
        override val subtitle: String,
        override val tip: String,
        override val polarityAlert: String? = null,
        override val highlightCoords: List<String>
    ) : BuildStep
}

sealed interface GeneratorUiState {
    data object Idle : GeneratorUiState
    data object Loading : GeneratorUiState
    data class Success(val message: String) : GeneratorUiState
    data class Error(val message: String) : GeneratorUiState
}

/**
 * Coordinate parsing helpers for 830-pt MB-102 Breadboard and 24x18 Perfboard (A1-R24).
 */
object CoordUtils {
    // 830-pt Breadboard rows: TOP_+, TOP_-, A..E, F..J, BOT_+, BOT_-
    // Columns: 1..63 (power rails span groups across 1..60)
    data class BbPos(val row: Int, val col: Int, val stripKey: String, val isOffboard: Boolean = false)
    data class PerfPos(val row: Int, val col: Int, val isOffboard: Boolean = false)

    fun parseBreadboardCoord(coord: String): BbPos {
        val clean = coord.trim().uppercase()
        if (clean.startsWith("OFFBOARD")) {
            val idx = clean.substringAfter("_", "1").toIntOrNull() ?: 1
            return BbPos(row = 15, col = (idx * 6).coerceIn(3, 60), stripKey = clean, isOffboard = true)
        }
        if (clean.startsWith("TOP_+")) {
            val col = clean.substringAfterLast("_").toIntOrNull()?.coerceIn(2, 60) ?: 4
            return BbPos(row = 0, col = col, stripKey = "RAIL_TOP_PLUS")
        }
        if (clean.startsWith("TOP_-")) {
            val col = clean.substringAfterLast("_").toIntOrNull()?.coerceIn(2, 60) ?: 4
            return BbPos(row = 1, col = col, stripKey = "RAIL_TOP_MINUS")
        }
        if (clean.startsWith("BOT_+")) {
            val col = clean.substringAfterLast("_").toIntOrNull()?.coerceIn(2, 60) ?: 4
            return BbPos(row = 12, col = col, stripKey = "RAIL_BOT_PLUS")
        }
        if (clean.startsWith("BOT_-")) {
            val col = clean.substringAfterLast("_").toIntOrNull()?.coerceIn(2, 60) ?: 4
            return BbPos(row = 13, col = col, stripKey = "RAIL_BOT_MINUS")
        }
        val match = Regex("^([A-J])(\\d{1,2})$").find(clean)
        if (match != null) {
            val letter = match.groupValues[1][0]
            val col = match.groupValues[2].toInt().coerceIn(1, 63)
            return if (letter in 'A'..'E') {
                val r = 2 + ('E' - letter) // E=2, D=3, C=4, B=5, A=6 -> actually A top (2), E near trench (6)
                val rowIdx = 2 + (letter - 'A') // A=2 .. E=6
                BbPos(row = rowIdx, col = col, stripKey = "T_$col")
            } else {
                val rowIdx = 7 + (letter - 'F') // F=7 .. J=11
                BbPos(row = rowIdx, col = col, stripKey = "B_$col")
            }
        }
        return BbPos(row = 4, col = 10, stripKey = "T_10")
    }

    fun formatBreadboardCoord(row: Int, col: Int): String {
        val c = col.coerceIn(1, 63)
        return when (row) {
            0 -> "TOP_+_$c"
            1 -> "TOP_-_$c"
            in 2..6 -> "${'A' + (row - 2)}$c"
            in 7..11 -> "${'F' + (row - 7)}$c"
            12 -> "BOT_+_$c"
            13 -> "BOT_-_$c"
            else -> "OFFBOARD_$c"
        }
    }

    // Perfboard: 18 rows (A..R -> 0..17), 24 cols (1..24 -> 0..23)
    fun parsePerfCoord(coord: String): PerfPos {
        val clean = coord.trim().uppercase()
        if (clean.startsWith("OFFBOARD")) {
            val idx = clean.substringAfter("_", "1").toIntOrNull() ?: 1
            return PerfPos(row = 19, col = (idx * 3).coerceIn(1, 22), isOffboard = true)
        }
        val match = Regex("^([A-R])(\\d{1,2})$").find(clean)
        if (match != null) {
            val row = (match.groupValues[1][0] - 'A').coerceIn(0, 17)
            val col = (match.groupValues[2].toInt() - 1).coerceIn(0, 23)
            return PerfPos(row = row, col = col)
        }
        return PerfPos(row = 8, col = 11)
    }

    fun formatPerfCoord(row: Int, col: Int): String {
        val r = row.coerceIn(0, 17)
        val c = col.coerceIn(0, 23) + 1
        return "${'A' + r}$c"
    }

    fun parseHexColor(hex: String, fallback: Color = Color(0xFF38BDF8)): Color {
        return try {
            val clean = hex.trim().removePrefix("#")
            val value = clean.toLong(16)
            when (clean.length) {
                6 -> Color(0xFF000000L or value)
                8 -> Color(value)
                else -> fallback
            }
        } catch (_: Exception) {
            fallback
        }
    }
}

/**
 * Computes accurate 4-band EIA resistor color bands from resistance value string (e.g. "10k", "4.7k", "1M", "220R").
 */
object ResistorColorCalculator {
    private val digitColors = listOf(
        Color(0xFF18181B), // 0 Black
        Color(0xFF78350F), // 1 Brown
        Color(0xFFDC2626), // 2 Red
        Color(0xFFEA580C), // 3 Orange
        Color(0xFFEAB308), // 4 Yellow
        Color(0xFF16A34A), // 5 Green
        Color(0xFF2563EB), // 6 Blue
        Color(0xFF9333EA), // 7 Violet
        Color(0xFF64748B), // 8 Gray
        Color(0xFFF8FAFC)  // 9 White
    )
    private val gold = Color(0xFFD97706)
    private val silver = Color(0xFF94A3B8)

    fun parseOhms(valueStr: String): Double {
        val s = valueStr.trim().uppercase()
            .replace("OHM", "")
            .replace("Ω", "")
            .replace(" ", "")
        return try {
            when {
                s.endsWith("M") -> s.dropLast(1).toDouble() * 1_000_000.0
                s.endsWith("K") -> s.dropLast(1).toDouble() * 1_000.0
                s.endsWith("R") -> s.dropLast(1).toDouble()
                s.contains("K") -> {
                    val parts = s.split("K")
                    (parts[0] + "." + parts[1]).toDouble() * 1_000.0
                }
                s.contains("R") -> {
                    val parts = s.split("R")
                    (parts[0] + "." + parts[1]).toDouble()
                }
                else -> s.toDouble()
            }
        } catch (_: Exception) {
            10_000.0
        }
    }

    fun get4Bands(valueStr: String): List<Color> {
        val ohms = parseOhms(valueStr).coerceAtLeast(1.0)
        val exp = floor(log10(ohms)).toInt() - 1
        val normalized = (ohms / 10.0.pow(exp)).roundToInt().coerceIn(10, 99)
        val d1 = (normalized / 10).coerceIn(0, 9)
        val d2 = (normalized % 10).coerceIn(0, 9)
        val multColor = when {
            exp == -1 -> gold
            exp == -2 -> silver
            exp in 0..9 -> digitColors[exp]
            else -> digitColors[2]
        }
        return listOf(digitColors[d1], digitColors[d2], multColor, gold)
    }
}
