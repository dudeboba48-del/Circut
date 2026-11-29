package com.example.engine

import com.example.model.*

object CircuitPresets {

    data class PresetEntry(
        val id: String,
        val shortLabel: String,
        val prompt: String,
        val project: CircuitProject
    )

    val all: List<PresetEntry> by lazy {
        listOf(
            PresetEntry(
                id = "jfet_preamp",
                shortLabel = "Guitar Preamp",
                prompt = "Design a 9V Clean JFET Guitar Preamp using a J201/2N5457 JFET gain stage, 1M input pulldown, 100nF coupling caps, 22uF source bypass, 10k drain resistor, output volume pot, 1N4007 reverse-polarity protection, and 1/4-inch input/output jacks on an 830-pt breadboard and 5x7 cm perfboard.",
                project = CircuitValidator.validateCircuit(buildGuitarPreamp())
            ),
            PresetEntry(
                id = "cmoy_amp",
                shortLabel = "Headphone Amp",
                prompt = "Build a 9V CMoy Hi-Fi Headphone Amplifier around an OPA2134/NE5532 DIP-8 op-amp with a resistor-divider virtual ground (+4.5V VREF), 470uF rail capacitors, 100nF input coupling, 10k/100k feedback gain network, stereo jacks, and dual-gang volume pot.",
                project = CircuitValidator.validateCircuit(buildCmoyAmp())
            ),
            PresetEntry(
                id = "apc_synth",
                shortLabel = "555 Synth",
                prompt = "Create a 9V Atari Punk Console stepped-tone synthesizer using an NE555/NE556 timer architecture with pitch and step-width potentiometers, 100nF timing capacitors, 10uF output coupling cap, status LED, and audio output jack.",
                project = CircuitValidator.validateCircuit(build555Synth())
            ),
            PresetEntry(
                id = "lm7805_psu",
                shortLabel = "5V Regulator",
                prompt = "Design a 12V-to-5V 1A Regulated Bench Power Supply using a 2-pin screw terminal block, 1N4007 protection diode, 470uF input reservoir capacitor, LM7805 TO-220 voltage regulator, 100nF ceramic decoupling, 10uF output cap, and green power LED with 330R resistor.",
                project = CircuitValidator.validateCircuit(buildRegulatedPsu())
            )
        )
    }

    private fun buildGuitarPreamp(): CircuitProject {
        val components = listOf(
            CircuitComponent(
                id = "J_PWR", name = "9V DC Terminal", value = "9V DC", packageType = "terminal_block",
                category = "power", mountType = "board",
                description = "2-pin screw terminal for 9V battery or center-negative DC supply.",
                purchaseKeyword = "2 pin 2.54mm PCB screw terminal block", estimatedPrice = 0.45,
                pins = listOf(
                    PinSpec("+", "VCC_RAW", "A3", "B2", "+"),
                    PinSpec("-", "GND", "A4", "C2", "-")
                )
            ),
            CircuitComponent(
                id = "D1", name = "Protection Diode", value = "1N4007", packageType = "diode",
                category = "diode", mountType = "board",
                description = "Series reverse-polarity protection diode feeding the +9V rail.",
                purchaseKeyword = "1N4007 rectifier diode DO-41", estimatedPrice = 0.10,
                pins = listOf(
                    PinSpec("A", "VCC_RAW", "B3", "B4", "Anode"),
                    PinSpec("K", "VCC", "B7", "B8", "Cathode Band")
                )
            ),
            CircuitComponent(
                id = "C_PWR", name = "Rail Reservoir Cap", value = "100uF", packageType = "capacitor_electrolytic",
                category = "capacitor", mountType = "board",
                description = "Filters supply ripple on the regulated +9V bus.",
                purchaseKeyword = "100uF 25V radial electrolytic capacitor", estimatedPrice = 0.18,
                pins = listOf(
                    PinSpec("+", "VCC", "C7", "C8", "+"),
                    PinSpec("-", "GND", "C9", "C10", "-")
                )
            ),
            CircuitComponent(
                id = "J_IN", name = "Input Guitar Jack", value = "6.35mm TS", packageType = "jack",
                category = "connector", mountType = "offboard",
                description = "1/4-inch mono instrument input jack mounted off-board.",
                purchaseKeyword = "6.35mm mono 1/4 inch guitar jack socket", estimatedPrice = 1.40,
                pins = listOf(
                    PinSpec("TIP", "SIG_IN", "OFFBOARD_1", "OFFBOARD_1", "Signal"),
                    PinSpec("SLEEVE", "GND", "OFFBOARD_2", "OFFBOARD_2", "GND")
                )
            ),
            CircuitComponent(
                id = "R1", name = "Input Pulldown", value = "1M", packageType = "resistor",
                category = "resistor", mountType = "board",
                description = "Prevents switch pop and sets 1M guitar pickup load impedance.",
                purchaseKeyword = "1M ohm 1/4W metal film resistor", estimatedPrice = 0.05,
                pins = listOf(
                    PinSpec("1", "SIG_IN", "D12", "E4", null),
                    PinSpec("2", "GND", "D15", "E8", null)
                )
            ),
            CircuitComponent(
                id = "C1", name = "Input Coupling Cap", value = "100nF", packageType = "capacitor_film",
                category = "capacitor", mountType = "board",
                description = "DC-blocking film capacitor passing guitar signal to JFET gate.",
                purchaseKeyword = "100nF 0.1uF 63V box film capacitor", estimatedPrice = 0.22,
                pins = listOf(
                    PinSpec("1", "SIG_IN", "E12", "G4", null),
                    PinSpec("2", "JFET_G", "E18", "G8", null)
                )
            ),
            CircuitComponent(
                id = "R2", name = "Gate Bias Resistor", value = "1M", packageType = "resistor",
                category = "resistor", mountType = "board",
                description = "References JFET gate to ground for self-biased Class-A operation.",
                purchaseKeyword = "1M ohm 1/4W metal film resistor", estimatedPrice = 0.05,
                pins = listOf(
                    PinSpec("1", "JFET_G", "D18", "H8", null),
                    PinSpec("2", "GND", "D21", "H12", null)
                )
            ),
            CircuitComponent(
                id = "Q1", name = "JFET Gain Transistor", value = "2N5457", packageType = "transistor_to92",
                category = "transistor", mountType = "board",
                description = "Low-noise N-channel JFET providing warm tube-like harmonic gain.",
                purchaseKeyword = "2N5457 N-channel JFET TO-92", estimatedPrice = 0.65,
                pins = listOf(
                    PinSpec("D", "JFET_D", "C24", "J10", "Drain"),
                    PinSpec("S", "JFET_S", "C25", "K10", "Source"),
                    PinSpec("G", "JFET_G", "C26", "L10", "Gate")
                )
            ),
            CircuitComponent(
                id = "R3", name = "Drain Load Resistor", value = "10k", packageType = "resistor",
                category = "resistor", mountType = "board",
                description = "Sets voltage gain and drain headroom (~5.1V DC resting).",
                purchaseKeyword = "10k ohm 1/4W 1% metal film resistor", estimatedPrice = 0.05,
                pins = listOf(
                    PinSpec("1", "VCC", "B24", "I14", null),
                    PinSpec("2", "JFET_D", "D24", "J14", null)
                )
            ),
            CircuitComponent(
                id = "R4", name = "Source Bias Resistor", value = "2.2k", packageType = "resistor",
                category = "resistor", mountType = "board",
                description = "Establishes JFET source bias current and clean headroom.",
                purchaseKeyword = "2.2k ohm 1/4W 1% metal film resistor", estimatedPrice = 0.05,
                pins = listOf(
                    PinSpec("1", "JFET_S", "D25", "K14", null),
                    PinSpec("2", "GND", "D29", "K18", null)
                )
            ),
            CircuitComponent(
                id = "C2", name = "Source Bypass Cap", value = "22uF", packageType = "capacitor_electrolytic",
                category = "capacitor", mountType = "board",
                description = "Boosts AC gain across audio frequencies while keeping DC bias stable.",
                purchaseKeyword = "22uF 25V radial electrolytic capacitor", estimatedPrice = 0.16,
                pins = listOf(
                    PinSpec("+", "JFET_S", "E25", "M14", "+"),
                    PinSpec("-", "GND", "E29", "M18", "-")
                )
            ),
            CircuitComponent(
                id = "C3", name = "Output Coupling Cap", value = "100nF", packageType = "capacitor_film",
                category = "capacitor", mountType = "board",
                description = "Blocks +5V DC drain voltage from reaching output volume pot.",
                purchaseKeyword = "100nF 0.1uF 63V WIMA film capacitor", estimatedPrice = 0.25,
                pins = listOf(
                    PinSpec("1", "JFET_D", "E24", "J16", null),
                    PinSpec("2", "PRE_OUT", "E33", "J20", null)
                )
            ),
            CircuitComponent(
                id = "VR1", name = "Master Volume Pot", value = "100k A", packageType = "potentiometer",
                category = "potentiometer", mountType = "offboard",
                description = "Audio-taper output level potentiometer mounted on chassis.",
                purchaseKeyword = "100k audio log potentiometer 16mm alpha", estimatedPrice = 1.25,
                pins = listOf(
                    PinSpec("3", "PRE_OUT", "OFFBOARD_3", "OFFBOARD_3", "CW"),
                    PinSpec("2", "SIG_OUT", "OFFBOARD_4", "OFFBOARD_4", "Wiper"),
                    PinSpec("1", "GND", "OFFBOARD_5", "OFFBOARD_5", "CCW")
                )
            ),
            CircuitComponent(
                id = "J_OUT", name = "Output Amp Jack", value = "6.35mm TS", packageType = "jack",
                category = "connector", mountType = "offboard",
                description = "1/4-inch output jack feeding guitar amplifier or audio interface.",
                purchaseKeyword = "6.35mm mono 1/4 inch guitar jack socket", estimatedPrice = 1.40,
                pins = listOf(
                    PinSpec("TIP", "SIG_OUT", "OFFBOARD_6", "OFFBOARD_6", "Signal"),
                    PinSpec("SLEEVE", "GND", "OFFBOARD_7", "OFFBOARD_7", "GND")
                )
            ),
            CircuitComponent(
                id = "LED1", name = "Power Status LED", value = "3mm Emerald", packageType = "led",
                category = "diode", mountType = "board",
                description = "Indicates active +9V power on the preamp board.",
                purchaseKeyword = "3mm green diffused LED", estimatedPrice = 0.12,
                pins = listOf(
                    PinSpec("A", "LED_A", "G7", "O6", "+ Long"),
                    PinSpec("K", "GND", "G8", "O8", "- Flat")
                )
            ),
            CircuitComponent(
                id = "R5", name = "LED Current Limiter", value = "4.7k", packageType = "resistor",
                category = "resistor", mountType = "board",
                description = "Limits indicator LED current to ~1.5mA to save battery life.",
                purchaseKeyword = "4.7k ohm 1/4W resistor", estimatedPrice = 0.05,
                pins = listOf(
                    PinSpec("1", "VCC", "H7", "P6", null),
                    PinSpec("2", "LED_A", "H4", "P4", null)
                )
            )
        )

        val wires = listOf(
            JumperWire("W1", "A7", "TOP_+_7", "VCC", "Red", "#EF4444", "Connect diode cathode strip to the top +9V power rail."),
            JumperWire("W2", "TOP_+_24", "A24", "VCC", "Red", "#EF4444", "Feed +9V from power rail down to R3 drain resistor."),
            JumperWire("W3", "A9", "TOP_-_9", "GND", "Black", "#334155", "Tie power capacitor negative pin to top Ground rail."),
            JumperWire("W4", "A4", "TOP_-_4", "GND", "Black", "#334155", "Connect DC terminal negative to top Ground rail."),
            JumperWire("W5", "A15", "TOP_-_15", "GND", "Black", "#334155", "Ground R1 pulldown resistor."),
            JumperWire("W6", "A21", "TOP_-_21", "GND", "Black", "#334155", "Ground R2 gate bias resistor."),
            JumperWire("W7", "A29", "TOP_-_29", "GND", "Black", "#334155", "Ground JFET source resistor & bypass cap."),
            JumperWire("W8", "B18", "B26", "JFET_G", "Yellow", "#EAB308", "Link input coupling cap & R2 directly to Q1 Gate (col 26)."),
            JumperWire("W9", "OFFBOARD_1", "C12", "SIG_IN", "Cyan", "#38BDF8", "Run guitar input jack TIP wire to input strip col 12."),
            JumperWire("W10", "OFFBOARD_2", "TOP_-_11", "GND", "Black", "#334155", "Ground input jack SLEEVE to top Ground rail."),
            JumperWire("W11", "C33", "OFFBOARD_3", "PRE_OUT", "Amber", "#F59E0B", "Send coupled preamp output to Volume Pot lug 3."),
            JumperWire("W12", "OFFBOARD_4", "OFFBOARD_6", "SIG_OUT", "Green", "#10B981", "Connect Volume Pot wiper (lug 2) to Output Jack TIP."),
            JumperWire("W13", "OFFBOARD_5", "TOP_-_35", "GND", "Black", "#334155", "Ground Volume Pot lug 1."),
            JumperWire("W14", "OFFBOARD_7", "TOP_-_38", "GND", "Black", "#334155", "Ground Output Jack SLEEVE."),
            JumperWire("W15", "J7", "TOP_+_10", "VCC", "Red", "#EF4444", "Supply +9V to LED current limiter R5 (note LED1/R5 orientation).")
        )

        val traces = listOf(
            PerfboardTrace("T1", TraceType.SOLDER_BRIDGE, "B2", "B4", "VCC_RAW", "#F59E0B", "Bridge DC+ pad B2 to Diode D1 anode B4."),
            PerfboardTrace("T2", TraceType.SOLDER_BRIDGE, "B8", "C8", "VCC", "#F59E0B", "Bridge D1 cathode B8 to C_PWR+ C8."),
            PerfboardTrace("T3", TraceType.WIRE_JUMPER, "C8", "I14", "VCC", "#EF4444", "Insulated +9V jumper from C_PWR+ to R3 drain resistor."),
            PerfboardTrace("T4", TraceType.WIRE_JUMPER, "I14", "P6", "VCC", "#EF4444", "Feed +9V to LED resistor R5."),
            PerfboardTrace("T5", TraceType.SOLDER_BRIDGE, "P4", "O6", "LED_A", "#F59E0B", "Link R5 to LED1 anode."),
            PerfboardTrace("T6", TraceType.SOLDER_BRIDGE, "E4", "G4", "SIG_IN", "#F59E0B", "Connect R1 input pulldown to C1 coupling cap."),
            PerfboardTrace("T7", TraceType.SOLDER_BRIDGE, "G8", "H8", "JFET_G", "#F59E0B", "Bridge C1 output to R2 gate resistor."),
            PerfboardTrace("T8", TraceType.WIRE_JUMPER, "H8", "L10", "JFET_G", "#EAB308", "Route gate net to Q1 Gate pad L10."),
            PerfboardTrace("T9", TraceType.SOLDER_BRIDGE, "J10", "J14", "JFET_D", "#F59E0B", "Connect Q1 Drain to R3 load resistor."),
            PerfboardTrace("T10", TraceType.SOLDER_BRIDGE, "J14", "J16", "JFET_D", "#F59E0B", "Continue Drain net to C3 output coupling cap."),
            PerfboardTrace("T11", TraceType.SOLDER_BRIDGE, "K10", "K14", "JFET_S", "#F59E0B", "Bridge Q1 Source to R4 source resistor."),
            PerfboardTrace("T12", TraceType.SOLDER_BRIDGE, "K14", "M14", "JFET_S", "#F59E0B", "Connect source node to C2 bypass cap positive."),
            PerfboardTrace("T13", TraceType.WIRE_JUMPER, "C2", "C10", "GND", "#334155", "Ground bus jumper from DC- to reservoir cap."),
            PerfboardTrace("T14", TraceType.WIRE_JUMPER, "C10", "E8", "GND", "#334155", "Continue ground bus to R1."),
            PerfboardTrace("T15", TraceType.WIRE_JUMPER, "E8", "H12", "GND", "#334155", "Ground R2."),
            PerfboardTrace("T16", TraceType.WIRE_JUMPER, "H12", "K18", "GND", "#334155", "Ground R4 & C2."),
            PerfboardTrace("T17", TraceType.WIRE_JUMPER, "K18", "M18", "GND", "#334155", "Join C2 negative to ground bus."),
            PerfboardTrace("T18", TraceType.WIRE_JUMPER, "M18", "O8", "GND", "#334155", "Ground LED1 cathode.")
        )

        val sim = SimulationProfile(
            topology = "PREAMP",
            supplyRailV = 9.0f,
            clippingThresholdV = 4.2f,
            baseGainDb = 16.5f,
            baseCutoffHz = 8500f,
            highPassHz = 32f,
            params = listOf(
                SimParam("gain", "Drive / Bias", 0.1f, 1.0f, 0.55f, "%"),
                SimParam("tone", "High Roll-Off", 0.1f, 1.0f, 0.72f, "%"),
                SimParam("level", "Master Volume", 0.1f, 1.0f, 0.80f, "%"),
                SimParam("vin_mv", "Pickup Input", 40f, 600f, 180f, "mV"),
                SimParam("freq_hz", "Test Tone", 82f, 2000f, 440f, "Hz")
            ),
            dcOperatingPoints = listOf(
                DcProbePoint("VCC_RAW", "+9.00 V", "Direct battery / DC jack input"),
                DcProbePoint("VCC", "+8.35 V", "After 1N4007 silicon drop (~0.65V)"),
                DcProbePoint("JFET_G", "0.00 V", "Self-biased gate via 1M pulldown"),
                DcProbePoint("JFET_S", "+1.42 V", "Source bias voltage across 2.2k"),
                DcProbePoint("JFET_D", "+5.15 V", "Optimal Class-A drain resting point"),
                DcProbePoint("SIG_OUT", "0.00 V DC", "AC-coupled clean guitar output")
            )
        )

        return CircuitProject(
            projectMeta = ProjectMeta(
                id = "jfet_preamp",
                title = "Clean JFET Guitar Preamp",
                summary = "Low-noise 9V Class-A 2N5457 JFET instrument preamp with 1M input impedance, warm harmonic headroom, reverse-polarity protection, and master volume.",
                supplyVoltage = "9V DC",
                partCount = components.size,
                wireCount = wires.size,
                expansionNotes = "Swap R4 (2.2k) for a 5k trimpot to dial exact drain voltage to 4.5V, or add a 470pF bright cap across Volume Pot lugs 2-3."
            ),
            components = components,
            jumperWires = wires,
            perfboardTraces = traces,
            bomItems = buildBomFromComponents(components),
            simulationProfile = sim
        )
    }

    private fun buildCmoyAmp(): CircuitProject {
        val components = listOf(
            CircuitComponent(
                id = "J_PWR", name = "9V Battery Terminal", value = "9V DC", packageType = "terminal_block",
                category = "power", mountType = "board",
                description = "9V battery snap / DC power terminal.",
                purchaseKeyword = "2 pin 2.54mm PCB screw terminal block", estimatedPrice = 0.45,
                pins = listOf(PinSpec("+", "VCC", "A3", "B2", "+"), PinSpec("-", "VEE", "A4", "C2", "-"))
            ),
            CircuitComponent(
                id = "R_VG1", name = "Virtual GND Top", value = "4.7k", packageType = "resistor",
                category = "resistor", mountType = "board",
                description = "Upper resistor of +/-4.5V virtual ground rail splitter.",
                purchaseKeyword = "4.7k ohm 1% metal film resistor", estimatedPrice = 0.05,
                pins = listOf(PinSpec("1", "VCC", "B6", "B6", null), PinSpec("2", "VGND", "B10", "B10", null))
            ),
            CircuitComponent(
                id = "R_VG2", name = "Virtual GND Bottom", value = "4.7k", packageType = "resistor",
                category = "resistor", mountType = "board",
                description = "Lower resistor of +/-4.5V virtual ground rail splitter.",
                purchaseKeyword = "4.7k ohm 1% metal film resistor", estimatedPrice = 0.05,
                pins = listOf(PinSpec("1", "VGND", "C10", "C10", null), PinSpec("2", "VEE", "C14", "C14", null))
            ),
            CircuitComponent(
                id = "C_VG1", name = "Rail Cap Plus", value = "470uF", packageType = "capacitor_electrolytic",
                category = "capacitor", mountType = "board",
                description = "Stabilizes +4.5V half-rail against bass transients.",
                purchaseKeyword = "470uF 25V low ESR electrolytic capacitor", estimatedPrice = 0.35,
                pins = listOf(PinSpec("+", "VCC", "D6", "D6", "+"), PinSpec("-", "VGND", "D10", "D10", "-"))
            ),
            CircuitComponent(
                id = "C_VG2", name = "Rail Cap Minus", value = "470uF", packageType = "capacitor_electrolytic",
                category = "capacitor", mountType = "board",
                description = "Stabilizes -4.5V half-rail against headphone load current.",
                purchaseKeyword = "470uF 25V low ESR electrolytic capacitor", estimatedPrice = 0.35,
                pins = listOf(PinSpec("+", "VGND", "E10", "E10", "+"), PinSpec("-", "VEE", "E14", "E14", "-"))
            ),
            CircuitComponent(
                id = "SOCK1", name = "DIP-8 IC Socket", value = "8-Pin Machined", packageType = "dip_socket_8",
                category = "socket", mountType = "board",
                description = "Protects op-amp from solder heat and enables op-amp rolling.",
                purchaseKeyword = "8 pin DIP IC socket machined", estimatedPrice = 0.30,
                pins = listOf(
                    PinSpec("1", "OUT_L", "E22", "I10", "Pin 1 Notch"),
                    PinSpec("2", "INV_L", "E23", "I11", null),
                    PinSpec("3", "NONINV_L", "E24", "I12", null),
                    PinSpec("4", "VEE", "E25", "I13", "V-"),
                    PinSpec("5", "NONINV_R", "F25", "L13", null),
                    PinSpec("6", "INV_R", "F24", "L12", null),
                    PinSpec("7", "OUT_R", "F23", "L11", null),
                    PinSpec("8", "VCC", "F22", "L10", "V+")
                )
            ),
            CircuitComponent(
                id = "U1", name = "Dual Hi-Fi Op-Amp", value = "OPA2134", packageType = "ic_dip8",
                category = "ic", mountType = "socketed",
                description = "Ultra-low distortion FET-input dual audio op-amp (drops into SOCK1).",
                purchaseKeyword = "OPA2134PA DIP-8 dual audio op amp", estimatedPrice = 4.20,
                pins = listOf(
                    PinSpec("1", "OUT_L", "D22", "I10", "Notch"),
                    PinSpec("4", "VEE", "D25", "I13", "V-"),
                    PinSpec("8", "VCC", "G22", "L10", "V+")
                )
            ),
            CircuitComponent(
                id = "C_IN_L", name = "Input Cap Left", value = "100nF", packageType = "capacitor_film",
                category = "capacitor", mountType = "board",
                description = "Blocks DC offset at left audio input.",
                purchaseKeyword = "100nF WIMA MKS2 film capacitor", estimatedPrice = 0.25,
                pins = listOf(PinSpec("1", "IN_L", "B18", "G6", null), PinSpec("2", "NONINV_L", "B24", "G12", null))
            ),
            CircuitComponent(
                id = "R_G_L", name = "Feedback R3 Left", value = "1k", packageType = "resistor",
                category = "resistor", mountType = "board",
                description = "Sets non-inverting gain Av = 1 + (10k/1k) = 11x.",
                purchaseKeyword = "1k ohm 1% metal film resistor", estimatedPrice = 0.05,
                pins = listOf(PinSpec("1", "INV_L", "C23", "H11", null), PinSpec("2", "VGND", "C20", "H8", null))
            ),
            CircuitComponent(
                id = "R_FB_L", name = "Feedback R4 Left", value = "10k", packageType = "resistor",
                category = "resistor", mountType = "board",
                description = "Feedback loop resistor from Out_L to Inv_L.",
                purchaseKeyword = "10k ohm 1% metal film resistor", estimatedPrice = 0.05,
                pins = listOf(PinSpec("1", "OUT_L", "D22", "I8", null), PinSpec("2", "INV_L", "D23", "I9", null))
            ),
            CircuitComponent(
                id = "J_IN", name = "Stereo Input Jack", value = "3.5mm TRS", packageType = "jack",
                category = "connector", mountType = "offboard",
                description = "3.5mm stereo line-in jack.",
                purchaseKeyword = "3.5mm stereo TRS audio jack panel mount", estimatedPrice = 1.10,
                pins = listOf(
                    PinSpec("TIP", "IN_L", "OFFBOARD_1", "OFFBOARD_1", "Left"),
                    PinSpec("SLEEVE", "VGND", "OFFBOARD_2", "OFFBOARD_2", "VGND")
                )
            ),
            CircuitComponent(
                id = "VR1", name = "Stereo Volume Pot", value = "10k Dual", packageType = "potentiometer",
                category = "potentiometer", mountType = "offboard",
                description = "Dual-gang 10k logarithmic volume control.",
                purchaseKeyword = "10k dual gang stereo audio pot", estimatedPrice = 1.60,
                pins = listOf(
                    PinSpec("3", "OUT_L", "OFFBOARD_3", "OFFBOARD_3", "CW"),
                    PinSpec("2", "HP_L", "OFFBOARD_4", "OFFBOARD_4", "Wiper"),
                    PinSpec("1", "VGND", "OFFBOARD_5", "OFFBOARD_5", "CCW")
                )
            ),
            CircuitComponent(
                id = "J_OUT", name = "Headphone Jack", value = "3.5mm TRS", packageType = "jack",
                category = "connector", mountType = "offboard",
                description = "3.5mm stereo headphone output jack.",
                purchaseKeyword = "3.5mm stereo TRS audio jack panel mount", estimatedPrice = 1.10,
                pins = listOf(
                    PinSpec("TIP", "HP_L", "OFFBOARD_6", "OFFBOARD_6", "Phones L"),
                    PinSpec("SLEEVE", "VGND", "OFFBOARD_7", "OFFBOARD_7", "VGND")
                )
            )
        )

        val wires = listOf(
            JumperWire("W1", "A3", "TOP_+_3", "VCC", "Red", "#EF4444", "Connect +9V terminal to top + rail."),
            JumperWire("W2", "A4", "TOP_-_4", "VEE", "Black", "#334155", "Connect battery - terminal to top - rail."),
            JumperWire("W3", "G22", "BOT_+_22", "VCC", "Red", "#EF4444", "Supply +9V to Op-Amp Pin 8."),
            JumperWire("W4", "TOP_+_22", "BOT_+_22", "VCC", "Red", "#EF4444", "Bridge top + rail to bottom + rail."),
            JumperWire("W5", "E25", "TOP_-_25", "VEE", "Black", "#334155", "Connect Op-Amp Pin 4 to V- rail."),
            JumperWire("W6", "A10", "BOT_-_10", "VGND", "Green", "#10B981", "Route Virtual Ground (+4.5V) to bottom ground bus."),
            JumperWire("W7", "OFFBOARD_1", "B18", "IN_L", "Cyan", "#38BDF8", "Audio input signal to C_IN_L.")
        )

        val traces = listOf(
            PerfboardTrace("T1", TraceType.SOLDER_BRIDGE, "B2", "B6", "VCC", "#EF4444", "VCC from terminal to R_VG1."),
            PerfboardTrace("T2", TraceType.SOLDER_BRIDGE, "B10", "C10", "VGND", "#10B981", "Join virtual ground divider midpoint."),
            PerfboardTrace("T3", TraceType.SOLDER_BRIDGE, "D10", "E10", "VGND", "#10B981", "Tie rail caps to VGND."),
            PerfboardTrace("T4", TraceType.WIRE_JUMPER, "D6", "L10", "VCC", "#EF4444", "Route VCC to op-amp Pin 8."),
            PerfboardTrace("T5", TraceType.WIRE_JUMPER, "E14", "I13", "VEE", "#334155", "Route VEE to op-amp Pin 4.")
        )

        val sim = SimulationProfile(
            topology = "HEADPHONE_AMP",
            supplyRailV = 9.0f,
            clippingThresholdV = 3.8f,
            baseGainDb = 20.8f,
            baseCutoffHz = 18500f,
            highPassHz = 18f,
            params = listOf(
                SimParam("gain", "Loop Gain", 0.2f, 1.0f, 0.65f, "%"),
                SimParam("tone", "Bandwidth", 0.2f, 1.0f, 0.90f, "%"),
                SimParam("level", "Volume", 0.1f, 1.0f, 0.75f, "%"),
                SimParam("vin_mv", "Line Input", 50f, 500f, 200f, "mV"),
                SimParam("freq_hz", "Test Sine", 40f, 5000f, 1000f, "Hz")
            ),
            dcOperatingPoints = listOf(
                DcProbePoint("VCC", "+9.00 V", "Positive rail relative to VEE"),
                DcProbePoint("VGND", "+4.50 V", "Balanced virtual ground midpoint"),
                DcProbePoint("OUT_L", "+4.50 V", "0.00V relative to VGND"),
                DcProbePoint("VEE", "0.00 V", "Battery negative reference")
            )
        )

        return CircuitProject(
            projectMeta = ProjectMeta(
                id = "cmoy_amp",
                title = "CMoy Hi-Fi Headphone Amp",
                summary = "Audiophile pocket headphone amplifier using an OPA2134 DIP-8 op-amp, dual 470uF virtual ground rail splitter, and 11x clean gain.",
                supplyVoltage = "9V (+/-4.5V Split)",
                partCount = components.size,
                wireCount = wires.size,
                expansionNotes = "Replace R_G_L (1k) with 2.2k for sensitive IEMs (5.5x gain) to lower noise floor."
            ),
            components = components,
            jumperWires = wires,
            perfboardTraces = traces,
            bomItems = buildBomFromComponents(components),
            simulationProfile = sim
        )
    }

    private fun build555Synth(): CircuitProject {
        val components = listOf(
            CircuitComponent(
                id = "J_PWR", name = "9V Power Terminal", value = "9V DC", packageType = "terminal_block",
                category = "power", mountType = "board",
                description = "9V battery / bench power input.",
                purchaseKeyword = "2 pin 2.54mm PCB screw terminal block", estimatedPrice = 0.45,
                pins = listOf(PinSpec("+", "VCC", "A3", "B2", "+"), PinSpec("-", "GND", "A4", "C2", "-"))
            ),
            CircuitComponent(
                id = "SOCK1", name = "DIP-8 Timer Socket", value = "8-Pin DIP", packageType = "dip_socket_8",
                category = "socket", mountType = "board",
                description = "8-pin DIP socket for the NE555 astable oscillator.",
                purchaseKeyword = "8 pin DIP IC socket", estimatedPrice = 0.25,
                pins = listOf(
                    PinSpec("1", "GND", "E16", "H10", "GND"),
                    PinSpec("2", "TRIG", "E17", "H11", null),
                    PinSpec("3", "OSC_OUT", "E18", "H12", "Out"),
                    PinSpec("4", "VCC", "E19", "H13", "Reset"),
                    PinSpec("5", "CV", "F19", "K13", "Ctrl"),
                    PinSpec("6", "TRIG", "F18", "K12", "Thresh"),
                    PinSpec("7", "DISCH", "F17", "K11", null),
                    PinSpec("8", "VCC", "F16", "K10", "VCC")
                )
            ),
            CircuitComponent(
                id = "U1", name = "555 Timer IC", value = "NE555P", packageType = "ic_dip8",
                category = "ic", mountType = "socketed",
                description = "Classic astable square/stepped oscillator IC seated in SOCK1.",
                purchaseKeyword = "NE555P DIP-8 timer IC", estimatedPrice = 0.40,
                pins = listOf(
                    PinSpec("1", "GND", "D16", "H10", "Pin 1 Dot"),
                    PinSpec("3", "OSC_OUT", "D18", "H12", "Square Out"),
                    PinSpec("8", "VCC", "G16", "K10", "+9V")
                )
            ),
            CircuitComponent(
                id = "R1", name = "Timing Pullup", value = "1k", packageType = "resistor",
                category = "resistor", mountType = "board",
                description = "Limits discharge pin current on NE555.",
                purchaseKeyword = "1k ohm 1/4W resistor", estimatedPrice = 0.05,
                pins = listOf(PinSpec("1", "VCC", "B16", "E10", null), PinSpec("2", "DISCH", "B17", "E11", null))
            ),
            CircuitComponent(
                id = "VR_PITCH", name = "Pitch Control Pot", value = "100k B", packageType = "potentiometer",
                category = "potentiometer", mountType = "offboard",
                description = "Sweeps oscillation frequency from sub-bass growl to lead chirp.",
                purchaseKeyword = "100k linear B100K potentiometer", estimatedPrice = 1.20,
                pins = listOf(
                    PinSpec("3", "DISCH", "OFFBOARD_1", "OFFBOARD_1", "CW"),
                    PinSpec("2", "TRIG", "OFFBOARD_2", "OFFBOARD_2", "Wiper")
                )
            ),
            CircuitComponent(
                id = "C_TIM", name = "Timing Capacitor", value = "100nF", packageType = "capacitor_ceramic",
                category = "capacitor", mountType = "board",
                description = "Sets core pitch range of the 555 synth oscillator.",
                purchaseKeyword = "100nF 50V ceramic disc capacitor", estimatedPrice = 0.08,
                pins = listOf(PinSpec("1", "TRIG", "C17", "F11", null), PinSpec("2", "GND", "C15", "F9", null))
            ),
            CircuitComponent(
                id = "C_OUT", name = "Audio Output Cap", value = "10uF", packageType = "capacitor_electrolytic",
                category = "capacitor", mountType = "board",
                description = "Removes DC bias before feeding amp or headphones.",
                purchaseKeyword = "10uF 25V electrolytic capacitor", estimatedPrice = 0.14,
                pins = listOf(PinSpec("+", "OSC_OUT", "D22", "H16", "+"), PinSpec("-", "SYNTH_OUT", "D26", "H20", "-"))
            ),
            CircuitComponent(
                id = "VR_VOL", name = "Output Level Pot", value = "10k", packageType = "potentiometer",
                category = "potentiometer", mountType = "offboard",
                description = "Attenuates hot 9Vpp square wave to line/instrument level.",
                purchaseKeyword = "10k linear potentiometer", estimatedPrice = 1.20,
                pins = listOf(
                    PinSpec("3", "SYNTH_OUT", "OFFBOARD_3", "OFFBOARD_3", "In"),
                    PinSpec("2", "JACK_SIG", "OFFBOARD_4", "OFFBOARD_4", "Out"),
                    PinSpec("1", "GND", "OFFBOARD_5", "OFFBOARD_5", "GND")
                )
            ),
            CircuitComponent(
                id = "J_OUT", name = "Synth Audio Jack", value = "3.5mm TS", packageType = "jack",
                category = "connector", mountType = "offboard",
                description = "Audio output jack to mixer or powered speaker.",
                purchaseKeyword = "3.5mm mono audio jack panel mount", estimatedPrice = 0.95,
                pins = listOf(
                    PinSpec("TIP", "JACK_SIG", "OFFBOARD_6", "OFFBOARD_6", "Signal"),
                    PinSpec("SLEEVE", "GND", "OFFBOARD_7", "OFFBOARD_7", "GND")
                )
            )
        )

        val wires = listOf(
            JumperWire("W1", "A3", "TOP_+_3", "VCC", "Red", "#EF4444", "Tie DC+ to top +9V rail."),
            JumperWire("W2", "A4", "TOP_-_4", "GND", "Black", "#334155", "Tie DC- to top Ground rail."),
            JumperWire("W3", "A16", "TOP_-_16", "GND", "Black", "#334155", "Ground NE555 Pin 1."),
            JumperWire("W4", "G16", "BOT_+_16", "VCC", "Red", "#EF4444", "Power NE555 Pin 8."),
            JumperWire("W5", "E18", "G18", "OSC_OUT", "Amber", "#F59E0B", "Route Pin 3 output across trench to C_OUT."),
            JumperWire("W6", "H17", "OFFBOARD_1", "DISCH", "Cyan", "#38BDF8", "Wire Pin 7 Discharge to Pitch Pot.")
        )

        val traces = listOf(
            PerfboardTrace("T1", TraceType.SOLDER_BRIDGE, "H11", "K12", "TRIG", "#F59E0B", "Link Pin 2 Trigger to Pin 6 Threshold."),
            PerfboardTrace("T2", TraceType.SOLDER_BRIDGE, "H12", "H16", "OSC_OUT", "#F59E0B", "Bridge Pin 3 to C_OUT+."),
            PerfboardTrace("T3", TraceType.WIRE_JUMPER, "B2", "K10", "VCC", "#EF4444", "+9V bus to NE555 Pin 8.")
        )

        val sim = SimulationProfile(
            topology = "SYNTH_555",
            supplyRailV = 9.0f,
            clippingThresholdV = 4.5f,
            baseGainDb = 12.0f,
            baseCutoffHz = 6200f,
            highPassHz = 45f,
            params = listOf(
                SimParam("gain", "Pitch Freq", 0.1f, 1.0f, 0.50f, "%"),
                SimParam("tone", "Step Pulse", 0.1f, 1.0f, 0.60f, "%"),
                SimParam("level", "Output Level", 0.1f, 1.0f, 0.70f, "%"),
                SimParam("freq_hz", "Carrier Hz", 110f, 1760f, 330f, "Hz")
            ),
            dcOperatingPoints = listOf(
                DcProbePoint("VCC", "+9.00 V", "Supply rail to NE555 Pin 8 & Pin 4"),
                DcProbePoint("OSC_OUT", "+4.50 V avg", "9Vpp square wave oscillation"),
                DcProbePoint("CV", "+6.00 V", "Internal 2/3 VCC reference on Pin 5"),
                DcProbePoint("SYNTH_OUT", "0.00 V DC", "AC coupled audio output")
            )
        )

        return CircuitProject(
            projectMeta = ProjectMeta(
                id = "apc_synth",
                title = "555 Atari Punk Synth",
                summary = "Stepped-tone square wave synthesizer built on the classic NE555 timer with pitch sweep, AC output coupling, and attenuator.",
                supplyVoltage = "9V DC",
                partCount = components.size,
                wireCount = wires.size,
                expansionNotes = "Add a photoresistor (LDR) in series with VR_PITCH for optical theremin-style hand control."
            ),
            components = components,
            jumperWires = wires,
            perfboardTraces = traces,
            bomItems = buildBomFromComponents(components),
            simulationProfile = sim
        )
    }

    private fun buildRegulatedPsu(): CircuitProject {
        val components = listOf(
            CircuitComponent(
                id = "J_IN", name = "12V Input Terminal", value = "9-15V DC", packageType = "terminal_block",
                category = "power", mountType = "board",
                description = "Unregulated DC wall-wart input terminal.",
                purchaseKeyword = "2 pin 5mm pitch PCB screw terminal block", estimatedPrice = 0.45,
                pins = listOf(PinSpec("+", "VIN_RAW", "A3", "C2", "+"), PinSpec("-", "GND", "A4", "D2", "-"))
            ),
            CircuitComponent(
                id = "D1", name = "Reverse Protection", value = "1N4007", packageType = "diode",
                category = "diode", mountType = "board",
                description = "Blocks accidental reverse-polarity DC plugs.",
                purchaseKeyword = "1N4007 1A rectifier diode", estimatedPrice = 0.10,
                pins = listOf(PinSpec("A", "VIN_RAW", "B3", "C5", "Anode"), PinSpec("K", "VIN", "B8", "C9", "Cathode"))
            ),
            CircuitComponent(
                id = "C1", name = "Input Bulk Cap", value = "470uF", packageType = "capacitor_electrolytic",
                category = "capacitor", mountType = "board",
                description = "Smooths unregulated input ripple before the LM7805.",
                purchaseKeyword = "470uF 25V electrolytic capacitor", estimatedPrice = 0.28,
                pins = listOf(PinSpec("+", "VIN", "C8", "D9", "+"), PinSpec("-", "GND", "C10", "E9", "-"))
            ),
            CircuitComponent(
                id = "U1", name = "5V Linear Regulator", value = "LM7805", packageType = "regulator_to220",
                category = "ic", mountType = "board",
                description = "TO-220 5.0V 1A linear regulator with thermal shutdown.",
                purchaseKeyword = "LM7805 TO-220 5V voltage regulator", estimatedPrice = 0.60,
                pins = listOf(
                    PinSpec("IN", "VIN", "D15", "G12", "Pin 1 Left"),
                    PinSpec("GND", "GND", "D16", "H12", "Pin 2 Center"),
                    PinSpec("OUT", "V5_OUT", "D17", "I12", "Pin 3 Right")
                )
            ),
            CircuitComponent(
                id = "C2", name = "Output Decoupler", value = "100nF", packageType = "capacitor_ceramic",
                category = "capacitor", mountType = "board",
                description = "Prevents high-frequency oscillation on the 5V regulator.",
                purchaseKeyword = "100nF 50V ceramic capacitor", estimatedPrice = 0.08,
                pins = listOf(PinSpec("1", "V5_OUT", "C17", "I15", null), PinSpec("2", "GND", "C19", "H15", null))
            ),
            CircuitComponent(
                id = "C3", name = "Output Load Cap", value = "10uF", packageType = "capacitor_electrolytic",
                category = "capacitor", mountType = "board",
                description = "Improves transient load step response at 5V output.",
                purchaseKeyword = "10uF 25V electrolytic capacitor", estimatedPrice = 0.14,
                pins = listOf(PinSpec("+", "V5_OUT", "E17", "J15", "+"), PinSpec("-", "GND", "E19", "K15", "-"))
            ),
            CircuitComponent(
                id = "R1", name = "LED Ballast Resistor", value = "330R", packageType = "resistor",
                category = "resistor", mountType = "board",
                description = "Sets ~9mA current through 5V power indicator LED.",
                purchaseKeyword = "330 ohm 1/4W resistor", estimatedPrice = 0.05,
                pins = listOf(PinSpec("1", "V5_OUT", "B22", "I18", null), PinSpec("2", "LED_A", "B26", "I21", null))
            ),
            CircuitComponent(
                id = "LED1", name = "5V Power LED", value = "5mm Green", packageType = "led",
                category = "diode", mountType = "board",
                description = "Lights up when regulated 5.00V rail is active.",
                purchaseKeyword = "5mm green LED", estimatedPrice = 0.12,
                pins = listOf(PinSpec("A", "LED_A", "C26", "J21", "+"), PinSpec("K", "GND", "C27", "K21", "-"))
            ),
            CircuitComponent(
                id = "J_OUT", name = "5V Output Terminal", value = "5.0V Out", packageType = "terminal_block",
                category = "connector", mountType = "board",
                description = "Clean regulated 5V DC output screw terminal.",
                purchaseKeyword = "2 pin 5mm pitch PCB screw terminal block", estimatedPrice = 0.45,
                pins = listOf(PinSpec("+", "V5_OUT", "E29", "I23", "+5V"), PinSpec("-", "GND", "E30", "K23", "GND"))
            )
        )

        val wires = listOf(
            JumperWire("W1", "A8", "A15", "VIN", "Amber", "#F59E0B", "Carry protected DC input from D1/C1 to LM7805 Pin 1."),
            JumperWire("W2", "A17", "TOP_+_17", "V5_OUT", "Red", "#EF4444", "Feed regulated +5V to top + rail."),
            JumperWire("W3", "TOP_+_22", "A22", "V5_OUT", "Red", "#EF4444", "Supply +5V to LED resistor R1."),
            JumperWire("W4", "TOP_+_29", "A29", "V5_OUT", "Red", "#EF4444", "Supply +5V to output screw terminal."),
            JumperWire("W5", "A4", "TOP_-_4", "GND", "Black", "#334155", "Connect input ground to top - rail."),
            JumperWire("W6", "A16", "TOP_-_16", "GND", "Black", "#334155", "Ground LM7805 center Pin 2.")
        )

        val traces = listOf(
            PerfboardTrace("T1", TraceType.SOLDER_BRIDGE, "C2", "C5", "VIN_RAW", "#F59E0B", "Bridge DC+ input to D1 anode."),
            PerfboardTrace("T2", TraceType.SOLDER_BRIDGE, "C9", "D9", "VIN", "#F59E0B", "Link D1 cathode to C1+."),
            PerfboardTrace("T3", TraceType.WIRE_JUMPER, "D9", "G12", "VIN", "#F59E0B", "Feed VIN to LM7805 Pin 1."),
            PerfboardTrace("T4", TraceType.SOLDER_BRIDGE, "I12", "I15", "V5_OUT", "#EF4444", "Bridge LM7805 Pin 3 to C2."),
            PerfboardTrace("T5", TraceType.SOLDER_BRIDGE, "I15", "I18", "V5_OUT", "#EF4444", "Continue +5V bus to R1.")
        )

        val sim = SimulationProfile(
            topology = "REGULATOR",
            supplyRailV = 12.0f,
            clippingThresholdV = 5.0f,
            baseGainDb = 0.0f,
            baseCutoffHz = 120f,
            highPassHz = 1f,
            params = listOf(
                SimParam("tone", "Cap Filtering", 0.2f, 1.0f, 0.85f, "%"),
                SimParam("vin_mv", "Input Ripple", 50f, 800f, 350f, "mV"),
                SimParam("freq_hz", "Ripple Freq", 60f, 240f, 120f, "Hz")
            ),
            dcOperatingPoints = listOf(
                DcProbePoint("VIN_RAW", "+12.00 V", "Wall adapter input"),
                DcProbePoint("VIN", "+11.30 V", "After 1N4007 diode drop"),
                DcProbePoint("V5_OUT", "+5.00 V", "Regulated +/-2% output rail"),
                DcProbePoint("LED_A", "+2.05 V", "Green LED forward voltage drop")
            )
        )

        return CircuitProject(
            projectMeta = ProjectMeta(
                id = "lm7805_psu",
                title = "LM7805 5V Regulated PSU",
                summary = "Clean 5.00V linear bench power supply from 9-15V DC with reverse-polarity diode, bulk/ceramic filtering, and status LED.",
                supplyVoltage = "12V -> 5.0V DC",
                partCount = components.size,
                wireCount = wires.size,
                expansionNotes = "Bolt a small TO-220 aluminum heatsink onto U1 if drawing more than 250mA continuously."
            ),
            components = components,
            jumperWires = wires,
            perfboardTraces = traces,
            bomItems = buildBomFromComponents(components),
            simulationProfile = sim
        )
    }

    fun buildBomFromComponents(components: List<CircuitComponent>): List<BomItem> {
        return components.groupBy { "${it.name}|${it.value}|${it.purchaseKeyword}" }
            .values
            .map { group ->
                val first = group.first()
                val ids = group.map { it.id }
                BomItem(
                    partName = first.name,
                    value = first.value,
                    quantity = group.size,
                    componentIds = ids,
                    purchaseKeyword = first.purchaseKeyword,
                    estimatedUnitPrice = first.estimatedPrice,
                    copyString = "${group.size}x ${first.value} ${first.purchaseKeyword}"
                )
            }
    }
}
