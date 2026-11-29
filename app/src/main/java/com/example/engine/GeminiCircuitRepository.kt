package com.example.engine

import android.util.Log
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiCircuitRepo"

class GeminiCircuitRepository {

    private val circuitSchema by lazy {
        val pinSchema = Schema.obj(
            properties = mapOf(
                "pin" to Schema.string("Pin name or number, e.g. 1, 2, A, K, G, D, S, TIP"),
                "net" to Schema.string("Electrical net name, e.g. VCC, GND, SIG_IN, SIG_OUT"),
                "coord" to Schema.string("830-pt MB-102 breadboard hole (A1-J63, TOP_+_5, TOP_-_5, BOT_+_5, BOT_-_5, or OFFBOARD_1..8)"),
                "perfCoord" to Schema.string("24x18 perfboard pad A1-R24 or OFFBOARD_1..8"),
                "polarity" to Schema.string("Optional polarity note like +, -, Cathode, Pin 1 Notch", nullable = true)
            ),
            optionalProperties = listOf("polarity")
        )

        val componentSchema = Schema.obj(
            properties = mapOf(
                "id" to Schema.string("Short part designator like R1, C1, D1, U1, Q1, VR1, J1"),
                "name" to Schema.string("Human-readable component name"),
                "value" to Schema.string("Component value like 10k, 100nF, 22uF, 1N4007, NE555P"),
                "packageType" to Schema.enumeration(
                    values = listOf(
                        "resistor", "capacitor_ceramic", "capacitor_film", "capacitor_electrolytic",
                        "diode", "led", "ic_dip8", "ic_dip14", "dip_socket_8", "dip_socket_14",
                        "transistor_to92", "regulator_to220", "potentiometer", "jack", "switch",
                        "terminal_block", "pin_header"
                    ),
                    description = "Physical package type for 2D/3D mesh rendering"
                ),
                "category" to Schema.enumeration(
                    values = listOf("resistor", "capacitor", "diode", "ic", "socket", "transistor", "potentiometer", "connector", "power"),
                    description = "Electrical category"
                ),
                "mountType" to Schema.enumeration(
                    values = listOf("board", "socketed", "offboard"),
                    description = "Mount location"
                ),
                "description" to Schema.string("Concise role of this part in the circuit"),
                "purchaseKeyword" to Schema.string("Specific keyword for buying this part"),
                "estimatedPrice" to Schema.double("Estimated unit price in USD"),
                "pins" to Schema.array(pinSchema, "Ordered component pins")
            )
        )

        val wireSchema = Schema.obj(
            properties = mapOf(
                "id" to Schema.string("Wire ID like W1, W2"),
                "startCoord" to Schema.string("Start breadboard hole"),
                "endCoord" to Schema.string("End breadboard hole"),
                "net" to Schema.string("Connected net name"),
                "colorName" to Schema.string("Wire insulation color name"),
                "colorHex" to Schema.string("Hex color like #EF4444 or #38BDF8"),
                "kidTip" to Schema.string("Beginner-friendly instruction for placing this wire")
            )
        )

        val traceSchema = Schema.obj(
            properties = mapOf(
                "id" to Schema.string("Trace ID like T1, T2"),
                "type" to Schema.enumeration(listOf("solder_bridge", "wire_jumper")),
                "startPerf" to Schema.string("Start perfboard pad A1-R24"),
                "endPerf" to Schema.string("End perfboard pad A1-R24"),
                "net" to Schema.string("Net name"),
                "colorHex" to Schema.string("Hex color like #F59E0B or #38BDF8"),
                "note" to Schema.string("Soldering or jumper routing tip")
            )
        )

        val dcPointSchema = Schema.obj(
            properties = mapOf(
                "net" to Schema.string("Net name"),
                "expectedVoltage" to Schema.string("Expected DC multimeter reading e.g. +4.50 V"),
                "notes" to Schema.string("Probe reference explanation")
            )
        )

        Schema.obj(
            properties = mapOf(
                "projectMeta" to Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string("Short project title"),
                        "summary" to Schema.string("Clear 1-2 sentence technical overview"),
                        "supplyVoltage" to Schema.string("Power supply voltage e.g. 9V DC"),
                        "expansionNotes" to Schema.string("Mod and expansion ideas")
                    )
                ),
                "components" to Schema.array(componentSchema, "All circuit components"),
                "jumperWires" to Schema.array(wireSchema, "Breadboard jumper wires"),
                "perfboardTraces" to Schema.array(traceSchema, "Perfboard solder bridges and wire jumpers"),
                "simulation" to Schema.obj(
                    properties = mapOf(
                        "topology" to Schema.enumeration(listOf("PREAMP", "HEADPHONE_AMP", "SYNTH_555", "REGULATOR")),
                        "supplyRailV" to Schema.double("Supply rail voltage in Volts"),
                        "clippingThresholdV" to Schema.double("Headroom peak clipping voltage"),
                        "baseGainDb" to Schema.double("Nominal passband gain in dB"),
                        "baseCutoffHz" to Schema.double("Nominal upper -3dB cutoff Hz"),
                        "highPassHz" to Schema.double("Nominal lower -3dB cutoff Hz"),
                        "dcOperatingPoints" to Schema.array(dcPointSchema, "Expected DC voltages")
                    )
                )
            )
        )
    }

    private val model by lazy {
        val config = generationConfig {
            responseMimeType = "application/json"
            responseSchema = circuitSchema
        }
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = config
        )
    }

    suspend fun generateCircuitFromPrompt(userPrompt: String): CircuitProject {
        val systemInstruction = """
            You are a senior hardware & PCB engineer designing an educational, electrically complete circuit for an 830-point MB-102 breadboard AND a 24x18 (A1-R24, 5x7 cm) perfboard.
            Rules:
            1. Use real, beginner-friendly through-hole parts (resistors, film/ceramic/electrolytic caps, 1N4007/1N4148 diodes, DIP-8 sockets + ICs like TL072/NE555/LM386, TO-92 transistors, TO-220 regulators, screw terminals, and off-board pots/jacks).
            2. Place all breadboard pins on valid holes: A1..E63 (top 5-hole terminal strips), F1..J63 (bottom 5-hole terminal strips), TOP_+_c / TOP_-_c / BOT_+_c / BOT_-_c, or OFFBOARD_1..OFFBOARD_8 for panel pots/jacks.
            3. Keep different nets in separate breadboard columns (or top vs bottom across the center trench) so there are zero shorts.
            4. Place all perfboard pins on valid pads A1..R24 (rows A..R, columns 1..24) or OFFBOARD_1..OFFBOARD_8.
            5. Include complete jumperWires and perfboardTraces connecting every multi-pin net cleanly.
            6. Provide realistic DC operating point probe voltages and simulation topology metrics.
            
            User Hardware Specification:
            $userPrompt
        """.trimIndent()

        val response = withTimeout(60_000L) {
            model.generateContent(systemInstruction)
        }
        val rawJson = response.text ?: throw IllegalStateException("Gemini returned an empty response.")
        val parsed = parseProjectJson(rawJson, userPrompt)
        return CircuitValidator.validateCircuit(parsed)
    }

    private fun parseProjectJson(jsonStr: String, userPrompt: String): CircuitProject {
        val root = JSONObject(jsonStr)
        val metaObj = root.getJSONObject("projectMeta")
        val title = metaObj.getString("title")
        val summary = metaObj.getString("summary")
        val supplyVoltage = metaObj.getString("supplyVoltage")
        val expansionNotes = metaObj.optString("expansionNotes", "")

        val compArr = root.getJSONArray("components")
        val components = (0 until compArr.length()).map { i ->
            val c = compArr.getJSONObject(i)
            val pinsArr = c.getJSONArray("pins")
            val pins = (0 until pinsArr.length()).map { j ->
                val p = pinsArr.getJSONObject(j)
                PinSpec(
                    pin = p.getString("pin"),
                    net = p.getString("net"),
                    coord = p.getString("coord"),
                    perfCoord = p.getString("perfCoord"),
                    polarity = if (p.isNull("polarity")) null else p.optString("polarity", "").ifBlank { null }
                )
            }
            CircuitComponent(
                id = c.getString("id"),
                name = c.getString("name"),
                value = c.getString("value"),
                packageType = c.getString("packageType"),
                category = c.getString("category"),
                mountType = c.getString("mountType"),
                description = c.getString("description"),
                purchaseKeyword = c.getString("purchaseKeyword"),
                estimatedPrice = c.optDouble("estimatedPrice", 0.25),
                pins = pins
            )
        }

        val wireArr = root.optJSONArray("jumperWires") ?: JSONArray()
        val wires = (0 until wireArr.length()).map { i ->
            val w = wireArr.getJSONObject(i)
            JumperWire(
                id = w.getString("id"),
                startCoord = w.getString("startCoord"),
                endCoord = w.getString("endCoord"),
                net = w.getString("net"),
                colorName = w.optString("colorName", "Cyan"),
                colorHex = w.optString("colorHex", "#38BDF8"),
                kidTip = w.optString("kidTip", "Route jumper cleanly flat against the board.")
            )
        }

        val traceArr = root.optJSONArray("perfboardTraces") ?: JSONArray()
        val traces = (0 until traceArr.length()).map { i ->
            val t = traceArr.getJSONObject(i)
            val typeStr = t.optString("type", "solder_bridge")
            PerfboardTrace(
                id = t.getString("id"),
                type = if (typeStr == "wire_jumper") TraceType.WIRE_JUMPER else TraceType.SOLDER_BRIDGE,
                startPerf = t.getString("startPerf"),
                endPerf = t.getString("endPerf"),
                net = t.getString("net"),
                colorHex = t.optString("colorHex", "#F59E0B"),
                note = t.optString("note", "Connect net pads.")
            )
        }

        val simObj = root.optJSONObject("simulation")
        val topology = simObj?.optString("topology", "PREAMP") ?: "PREAMP"
        val supplyRailV = (simObj?.optDouble("supplyRailV", 9.0) ?: 9.0).toFloat()
        val clipV = (simObj?.optDouble("clippingThresholdV", 4.0) ?: 4.0).toFloat()
        val baseGain = (simObj?.optDouble("baseGainDb", 14.0) ?: 14.0).toFloat()
        val baseCutoff = (simObj?.optDouble("baseCutoffHz", 10000.0) ?: 10000.0).toFloat()
        val hpHz = (simObj?.optDouble("highPassHz", 30.0) ?: 30.0).toFloat()
        val dcArr = simObj?.optJSONArray("dcOperatingPoints") ?: JSONArray()
        val dcPoints = (0 until dcArr.length()).map { i ->
            val d = dcArr.getJSONObject(i)
            DcProbePoint(
                net = d.getString("net"),
                expectedVoltage = d.getString("expectedVoltage"),
                notes = d.optString("notes", "")
            )
        }

        val simParams = when (topology) {
            "REGULATOR" -> listOf(
                SimParam("tone", "Cap Filtering", 0.2f, 1.0f, 0.85f, "%"),
                SimParam("vin_mv", "Input Ripple", 50f, 800f, 300f, "mV"),
                SimParam("freq_hz", "Ripple Freq", 60f, 240f, 120f, "Hz")
            )
            "SYNTH_555" -> listOf(
                SimParam("gain", "Pitch Sweep", 0.1f, 1.0f, 0.55f, "%"),
                SimParam("tone", "Pulse Width", 0.1f, 1.0f, 0.65f, "%"),
                SimParam("level", "Output Level", 0.1f, 1.0f, 0.75f, "%"),
                SimParam("freq_hz", "Carrier Freq", 110f, 1760f, 440f, "Hz")
            )
            else -> listOf(
                SimParam("gain", "Stage Gain", 0.1f, 1.0f, 0.6f, "%"),
                SimParam("tone", "Tone Cutoff", 0.1f, 1.0f, 0.7f, "%"),
                SimParam("level", "Master Volume", 0.1f, 1.0f, 0.8f, "%"),
                SimParam("vin_mv", "Input Signal", 40f, 600f, 160f, "mV"),
                SimParam("freq_hz", "Test Tone", 60f, 3000f, 440f, "Hz")
            )
        }

        val projectId = "ai_${userPrompt.hashCode().toUInt()}"
        return CircuitProject(
            projectMeta = ProjectMeta(
                id = projectId,
                title = title,
                summary = summary,
                supplyVoltage = supplyVoltage,
                partCount = components.size,
                wireCount = wires.size,
                expansionNotes = expansionNotes
            ),
            components = components,
            jumperWires = wires,
            perfboardTraces = traces,
            bomItems = CircuitPresets.buildBomFromComponents(components),
            simulationProfile = SimulationProfile(
                topology = topology,
                supplyRailV = supplyRailV,
                clippingThresholdV = clipV,
                baseGainDb = baseGain,
                baseCutoffHz = baseCutoff,
                highPassHz = hpHz,
                params = simParams,
                dcOperatingPoints = dcPoints
            )
        )
    }
}
