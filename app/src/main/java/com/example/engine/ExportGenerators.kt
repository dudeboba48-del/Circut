package com.example.engine

import com.example.model.CircuitComponent
import com.example.model.CircuitProject
import com.example.model.CoordUtils
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Generates real client-side SPICE (.cir), Netlist (.net), OpenSCAD (.scad),
 * Binary STL (.stl), glTF 2.0 Binary (.glb), and AR Quick Look USDZ (.usdz) exports.
 */
object ExportGenerators {

    fun generateSpiceNetlist(project: CircuitProject): String {
        val sb = StringBuilder()
        sb.appendLine("* CircuitForge 3D Workbench - SPICE Netlist")
        sb.appendLine("* Project: ${project.projectMeta.title}")
        sb.appendLine("* Supply: ${project.projectMeta.supplyVoltage}")
        sb.appendLine("* Generated for ngspice / LTspice compatibility")
        sb.appendLine()

        val supplyV = project.simulationProfile.supplyRailV
        sb.appendLine("V_SUPPLY VCC 0 DC $supplyV")
        sb.appendLine("V_SIG SIG_IN 0 SIN(0 0.18 440)")
        sb.appendLine()

        for (comp in project.components) {
            val nets = comp.pins.map { it.net.replace("+", "P").replace("-", "N").replace(" ", "_") }
            when (comp.category.lowercase()) {
                "resistor" -> if (nets.size >= 2) sb.appendLine("${comp.id} ${nets[0]} ${nets[1]} ${comp.value}")
                "capacitor" -> if (nets.size >= 2) sb.appendLine("${comp.id} ${nets[0]} ${nets[1]} ${comp.value}")
                "diode" -> if (nets.size >= 2) sb.appendLine("${comp.id} ${nets[0]} ${nets[1]} D_${comp.value.replace(" ", "_")}")
                "transistor" -> if (nets.size >= 3) sb.appendLine("J_${comp.id} ${nets[0]} ${nets[2]} ${nets[1]} J201")
                "ic" -> sb.appendLine("X_${comp.id} ${nets.joinToString(" ")} ${comp.value.replace(" ", "_")}")
                "potentiometer" -> if (nets.size >= 2) sb.appendLine("R_${comp.id} ${nets[0]} ${nets[1]} ${comp.value.substringBefore(" ")}")
                else -> sb.appendLine("* ${comp.id} (${comp.value}): ${nets.joinToString(" -> ")}")
            }
        }
        sb.appendLine()
        sb.appendLine(".model D_1N4007 D(IS=7.02e-9 RS=0.034 N=1.8)")
        sb.appendLine(".model J201 NJF(VTO=-0.6 BETA=1.6m LAMBDA=2.2m)")
        sb.appendLine(".ac dec 50 20 20k")
        sb.appendLine(".tran 0.05m 10m")
        sb.appendLine(".end")
        return sb.toString()
    }

    fun generateNetlistSchedule(project: CircuitProject): String {
        val sb = StringBuilder()
        sb.appendLine("# CIRCUITFORGE PIN-TO-PIN NETLIST (.NET)")
        sb.appendLine("TITLE: ${project.projectMeta.title}")
        sb.appendLine("SUPPLY: ${project.projectMeta.supplyVoltage}")
        sb.appendLine()
        val byNet = project.components.flatMap { comp ->
            comp.pins.map { pin -> Triple(pin.net, "${comp.id}.${pin.pin}", "${pin.coord} / ${pin.perfCoord}") }
        }.groupBy { it.first }

        byNet.toSortedMap().forEach { (net, entries) ->
            sb.appendLine("NET $net:")
            entries.forEach { (_, ref, coords) ->
                sb.appendLine("  - $ref [$coords]")
            }
        }
        return sb.toString()
    }

    fun generateOpenScad(project: CircuitProject): String {
        val sb = StringBuilder()
        sb.appendLine("// CircuitForge 3D Workbench - Parametric OpenSCAD Model")
        sb.appendLine("// Project: ${project.projectMeta.title}")
        sb.appendLine("pitch = 2.54; // mm standard 0.1 inch grid")
        sb.appendLine("board_w = 70.0;")
        sb.appendLine("board_d = 50.0;")
        sb.appendLine("board_h = 1.6;")
        sb.appendLine()
        sb.appendLine("module perfboard_base() {")
        sb.appendLine("  color([0.06, 0.24, 0.18]) cube([board_w, board_d, board_h]);")
        sb.appendLine("}")
        sb.appendLine()
        sb.appendLine("module part_block(x, y, z, w, d, h, col) {")
        sb.appendLine("  color(col) translate([x, y, z]) cube([w, d, h]);")
        sb.appendLine("}")
        sb.appendLine()
        sb.appendLine("perfboard_base();")
        for (comp in project.components) {
            val box = componentBoxMm(comp, isPerfboard = true)
            sb.appendLine(
                "// ${comp.id}: ${comp.name} (${comp.value})\n" +
                    "part_block(${box.x}, ${box.y}, ${box.z}, ${box.w}, ${box.d}, ${box.h}, [${box.r}, ${box.g}, ${box.b}]);"
            )
        }
        return sb.toString()
    }

    private data class Box3D(
        val x: Float, val y: Float, val z: Float,
        val w: Float, val d: Float, val h: Float,
        val r: Float, val g: Float, val b: Float
    )

    private fun componentBoxMm(comp: CircuitComponent, isPerfboard: Boolean): Box3D {
        val pts = comp.pins.map { pin ->
            if (isPerfboard) {
                val p = CoordUtils.parsePerfCoord(pin.perfCoord)
                (p.col * 2.54f + 4.5f) to (p.row * 2.54f + 2.2f)
            } else {
                val b = CoordUtils.parseBreadboardCoord(pin.coord)
                (b.col * 2.54f + 2.5f) to (b.row * 2.54f + 4.0f)
            }
        }
        val minX = pts.minOfOrNull { it.first } ?: 10f
        val maxX = pts.maxOfOrNull { it.first } ?: (minX + 5f)
        val minY = pts.minOfOrNull { it.second } ?: 10f
        val maxY = pts.maxOfOrNull { it.second } ?: (minY + 5f)

        val w = max(3.6f, maxX - minX + 2.2f)
        val d = max(3.2f, maxY - minY + 2.2f)
        val h = when (comp.packageType.lowercase()) {
            "capacitor_electrolytic" -> 11.0f
            "regulator_to220" -> 14.0f
            "potentiometer" -> 12.5f
            "terminal_block" -> 9.5f
            "ic_dip8", "ic_dip14" -> 4.2f
            "led" -> 7.5f
            else -> 3.4f
        }
        val (r, g, b) = when (comp.category.lowercase()) {
            "resistor" -> Triple(0.84f, 0.72f, 0.52f)
            "capacitor" -> Triple(0.15f, 0.35f, 0.75f)
            "ic", "socket" -> Triple(0.14f, 0.16f, 0.20f)
            "diode" -> Triple(0.22f, 0.22f, 0.26f)
            "transistor" -> Triple(0.18f, 0.20f, 0.24f)
            else -> Triple(0.12f, 0.65f, 0.45f)
        }
        val baseZ = if (isPerfboard) 1.6f else 8.5f
        return Box3D(minX - 1.1f, minY - 1.1f, baseZ, w, d, h, r, g, b)
    }

    private fun buildSceneBoxes(project: CircuitProject, isPerfboard: Boolean): List<Box3D> {
        val list = mutableListOf<Box3D>()
        if (isPerfboard) {
            list.add(Box3D(0f, 0f, 0f, 70f, 50f, 1.6f, 0.06f, 0.28f, 0.20f))
        } else {
            list.add(Box3D(0f, 0f, 0f, 165f, 54f, 8.5f, 0.92f, 0.91f, 0.87f))
        }
        project.components.forEach { list.add(componentBoxMm(it, isPerfboard)) }
        return list
    }

    fun generateBinaryStl(project: CircuitProject, isPerfboard: Boolean): ByteArray {
        val boxes = buildSceneBoxes(project, isPerfboard)
        val triCount = boxes.size * 12
        val buf = ByteBuffer.allocate(84 + triCount * 50).order(ByteOrder.LITTLE_ENDIAN)
        val header = "CircuitForge 3D Binary STL - ${project.projectMeta.title}".toByteArray(StandardCharsets.US_ASCII)
        val header80 = ByteArray(80)
        System.arraycopy(header, 0, header80, 0, min(80, header.size))
        buf.put(header80)
        buf.putInt(triCount)

        for (b in boxes) {
            val x0 = b.x; val x1 = b.x + b.w
            val y0 = b.y; val y1 = b.y + b.d
            val z0 = b.z; val z1 = b.z + b.h
            val faces = listOf(
                // Normal, v0, v1, v2, v3
                Pair(floatArrayOf(0f, 0f, -1f), arrayOf(floatArrayOf(x0, y0, z0), floatArrayOf(x1, y1, z0), floatArrayOf(x1, y0, z0), floatArrayOf(x0, y1, z0))),
                Pair(floatArrayOf(0f, 0f, 1f), arrayOf(floatArrayOf(x0, y0, z1), floatArrayOf(x1, y0, z1), floatArrayOf(x1, y1, z1), floatArrayOf(x0, y1, z1))),
                Pair(floatArrayOf(0f, -1f, 0f), arrayOf(floatArrayOf(x0, y0, z0), floatArrayOf(x1, y0, z0), floatArrayOf(x1, y0, z1), floatArrayOf(x0, y0, z1))),
                Pair(floatArrayOf(0f, 1f, 0f), arrayOf(floatArrayOf(x0, y1, z0), floatArrayOf(x0, y1, z1), floatArrayOf(x1, y1, z1), floatArrayOf(x1, y1, z0))),
                Pair(floatArrayOf(-1f, 0f, 0f), arrayOf(floatArrayOf(x0, y0, z0), floatArrayOf(x0, y0, z1), floatArrayOf(x0, y1, z1), floatArrayOf(x0, y1, z0))),
                Pair(floatArrayOf(1f, 0f, 0f), arrayOf(floatArrayOf(x1, y0, z0), floatArrayOf(x1, y1, z0), floatArrayOf(x1, y1, z1), floatArrayOf(x1, y0, z1)))
            )
            for ((n, v) in faces) {
                writeStlTri(buf, n, v[0], v[1], v[2])
                writeStlTri(buf, n, v[0], v[2], v[3])
            }
        }
        return buf.array()
    }

    private fun writeStlTri(buf: ByteBuffer, n: FloatArray, a: FloatArray, b: FloatArray, c: FloatArray) {
        buf.putFloat(n[0]); buf.putFloat(n[1]); buf.putFloat(n[2])
        buf.putFloat(a[0]); buf.putFloat(a[1]); buf.putFloat(a[2])
        buf.putFloat(b[0]); buf.putFloat(b[1]); buf.putFloat(b[2])
        buf.putFloat(c[0]); buf.putFloat(c[1]); buf.putFloat(c[2])
        buf.putShort(0)
    }

    /**
     * Generates a valid glTF 2.0 binary (.glb) containing all boxes in meters.
     */
    fun generateGlb(project: CircuitProject, isPerfboard: Boolean): ByteArray {
        val boxes = buildSceneBoxes(project, isPerfboard)
        val vertexCount = boxes.size * 8
        val indexCount = boxes.size * 36

        val posBytes = vertexCount * 3 * 4
        val colBytes = vertexCount * 3 * 4
        val idxBytes = indexCount * 2
        val rawBinSize = posBytes + colBytes + idxBytes
        val paddedBinSize = (rawBinSize + 3) and 3.inv()

        val bin = ByteBuffer.allocate(paddedBinSize).order(ByteOrder.LITTLE_ENDIAN)
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var minZ = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE

        val scale = 0.001f // mm -> meters
        for (b in boxes) {
            val x0 = b.x * scale; val x1 = (b.x + b.w) * scale
            val y0 = b.z * scale; val y1 = (b.z + b.h) * scale // Y-up in glTF
            val z0 = b.y * scale; val z1 = (b.y + b.d) * scale
            minX = min(minX, x0); maxX = max(maxX, x1)
            minY = min(minY, y0); maxY = max(maxY, y1)
            minZ = min(minZ, z0); maxZ = max(maxZ, z1)
            val corners = arrayOf(
                floatArrayOf(x0, y0, z0), floatArrayOf(x1, y0, z0),
                floatArrayOf(x1, y0, z1), floatArrayOf(x0, y0, z1),
                floatArrayOf(x0, y1, z0), floatArrayOf(x1, y1, z0),
                floatArrayOf(x1, y1, z1), floatArrayOf(x0, y1, z1)
            )
            corners.forEach { c ->
                bin.putFloat(c[0]); bin.putFloat(c[1]); bin.putFloat(c[2])
            }
        }
        for (b in boxes) {
            repeat(8) {
                bin.putFloat(b.r); bin.putFloat(b.g); bin.putFloat(b.b)
            }
        }
        val boxIndices = intArrayOf(
            0, 2, 1, 0, 3, 2,
            4, 5, 6, 4, 6, 7,
            0, 1, 5, 0, 5, 4,
            1, 2, 6, 1, 6, 5,
            2, 3, 7, 2, 7, 6,
            3, 0, 4, 3, 4, 7
        )
        boxes.indices.forEach { bi ->
            val base = bi * 8
            boxIndices.forEach { idx -> bin.putShort((base + idx).toShort()) }
        }

        val jsonStr = """
            {
              "asset": {"version": "2.0", "generator": "CircuitForge 3D Workbench"},
              "scene": 0,
              "scenes": [{"nodes": [0]}],
              "nodes": [{"mesh": 0, "name": "CircuitAssembly"}],
              "meshes": [{"primitives": [{"attributes": {"POSITION": 0, "COLOR_0": 1}, "indices": 2}]}],
              "buffers": [{"byteLength": $rawBinSize}],
              "bufferViews": [
                {"buffer": 0, "byteOffset": 0, "byteLength": $posBytes, "target": 34962},
                {"buffer": 0, "byteOffset": $posBytes, "byteLength": $colBytes, "target": 34962},
                {"buffer": 0, "byteOffset": ${posBytes + colBytes}, "byteLength": $idxBytes, "target": 34963}
              ],
              "accessors": [
                {"bufferView": 0, "componentType": 5126, "count": $vertexCount, "type": "VEC3", "min": [$minX,$minY,$minZ], "max": [$maxX,$maxY,$maxZ]},
                {"bufferView": 1, "componentType": 5126, "count": $vertexCount, "type": "VEC3"},
                {"bufferView": 2, "componentType": 5123, "count": $indexCount, "type": "SCALAR"}
              ]
            }
        """.trimIndent()

        val jsonRaw = jsonStr.toByteArray(StandardCharsets.UTF_8)
        val jsonPad = (4 - (jsonRaw.size % 4)) % 4
        val jsonChunkLen = jsonRaw.size + jsonPad
        val totalLen = 12 + 8 + jsonChunkLen + 8 + paddedBinSize

        val out = ByteBuffer.allocate(totalLen).order(ByteOrder.LITTLE_ENDIAN)
        out.putInt(0x46546C67) // "glTF"
        out.putInt(2)          // version 2
        out.putInt(totalLen)
        out.putInt(jsonChunkLen)
        out.putInt(0x4E4F534A) // "JSON"
        out.put(jsonRaw)
        repeat(jsonPad) { out.put(0x20.toByte()) }
        out.putInt(paddedBinSize)
        out.putInt(0x004E4942) // "BIN\0"
        out.put(bin.array())
        return out.array()
    }

    /**
     * Generates an iOS AR Quick Look compatible .USDZ package (uncompressed ZIP containing circuit.usda)
     * with metersPerUnit = 1.0 (mm-to-meters 0.001 scaling).
     */
    fun generateUsdz(project: CircuitProject, isPerfboard: Boolean): ByteArray {
        val boxes = buildSceneBoxes(project, isPerfboard)
        val usda = StringBuilder()
        usda.appendLine("#usda 1.0")
        usda.appendLine("(")
        usda.appendLine("    defaultPrim = \"CircuitRoot\"")
        usda.appendLine("    metersPerUnit = 1.0")
        usda.appendLine("    upAxis = \"Y\"")
        usda.appendLine(")")
        usda.appendLine()
        usda.appendLine("def Xform \"CircuitRoot\"")
        usda.appendLine("{")
        boxes.forEachIndexed { idx, b ->
            val cx = (b.x + b.w * 0.5f) * 0.001f
            val cy = (b.z + b.h * 0.5f) * 0.001f
            val cz = (b.y + b.d * 0.5f) * 0.001f
            val sx = b.w * 0.001f
            val sy = b.h * 0.001f
            val sz = b.d * 0.001f
            usda.appendLine("    def Cube \"Part_$idx\"")
            usda.appendLine("    {")
            usda.appendLine("        double size = 1.0")
            usda.appendLine("        double3 xformOp:translate = ($cx, $cy, $cz)")
            usda.appendLine("        float3 xformOp:scale = ($sx, $sy, $sz)")
            usda.appendLine("        uniform token[] xformOpOrder = [\"xformOp:translate\", \"xformOp:scale\"]")
            usda.appendLine("        color3f[] primvars:displayColor = [(${b.r}, ${b.g}, ${b.b})]")
            usda.appendLine("    }")
        }
        usda.appendLine("}")

        val usdaBytes = usda.toString().toByteArray(StandardCharsets.UTF_8)
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.setMethod(ZipOutputStream.STORED)
            val entry = ZipEntry("circuit.usda").apply {
                size = usdaBytes.size.toLong()
                compressedSize = usdaBytes.size.toLong()
                val crc = CRC32()
                crc.update(usdaBytes)
                this.crc = crc.value
            }
            zos.putNextEntry(entry)
            zos.write(usdaBytes)
            zos.closeEntry()
        }
        return baos.toByteArray()
    }
}
