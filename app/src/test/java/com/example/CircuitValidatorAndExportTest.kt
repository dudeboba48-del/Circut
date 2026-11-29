package com.example

import com.example.engine.CircuitPresets
import com.example.engine.CircuitSimulator
import com.example.engine.CircuitValidator
import com.example.engine.ExportGenerators
import com.example.model.PinSpec
import com.example.model.ResistorColorCalculator
import org.junit.Assert.*
import org.junit.Test

class CircuitValidatorAndExportTest {

    @Test
    fun allPresetsPassDeterministicErc() {
        assertEquals(4, CircuitPresets.all.size)
        CircuitPresets.all.forEach { entry ->
            val erc = entry.project.ercReport
            assertNotNull("ERC report missing for ${entry.id}", erc)
            assertTrue(erc!!.breadboardPassed)
            assertTrue(erc.perfboardPassed)
            assertEquals(erc.totalNets, erc.connectedNets)
        }
    }

    @Test
    fun validatorAutoRepairsCollisions() {
        val base = CircuitPresets.all.first().project
        // Force two components onto the exact same breadboard hole and perfboard pad
        val colliding = base.copy(
            components = base.components.mapIndexed { idx, c ->
                if (idx == 1) {
                    c.copy(
                        pins = c.pins.mapIndexed { pIdx, p ->
                            if (pIdx == 0) p.copy(coord = "A3", perfCoord = "B2") else p
                        }
                    )
                } else c
            }
        )
        val validated = CircuitValidator.validateCircuit(colliding)
        val erc = validated.ercReport!!
        assertTrue(erc.repairedCount > 0)
        assertTrue(erc.breadboardPassed)
        assertTrue(erc.perfboardPassed)
    }

    @Test
    fun exportsProduceValidBinaryHeaders() {
        val project = CircuitPresets.all.first().project
        val glb = ExportGenerators.generateGlb(project, isPerfboard = true)
        // glTF magic: 'g','l','T','F'
        assertEquals('g'.code.toByte(), glb[0])
        assertEquals('l'.code.toByte(), glb[1])
        assertEquals('T'.code.toByte(), glb[2])
        assertEquals('F'.code.toByte(), glb[3])

        val stl = ExportGenerators.generateBinaryStl(project, isPerfboard = true)
        assertTrue(stl.size > 84)

        val usdz = ExportGenerators.generateUsdz(project, isPerfboard = false)
        // ZIP magic: 'P','K'
        assertEquals('P'.code.toByte(), usdz[0])
        assertEquals('K'.code.toByte(), usdz[1])

        val spice = ExportGenerators.generateSpiceNetlist(project)
        assertTrue(spice.contains(".ac dec"))
        assertTrue(spice.contains(".end"))

        val scad = ExportGenerators.generateOpenScad(project)
        assertTrue(scad.contains("perfboard_base()"))
    }

    @Test
    fun simulatorAndResistorBandsWork() {
        val bands = ResistorColorCalculator.get4Bands("10k")
        assertEquals(4, bands.size)
        assertEquals(10_000.0, ResistorColorCalculator.parseOhms("10k"), 0.1)

        val project = CircuitPresets.all.first().project
        val bode = CircuitSimulator.computeBodeResponse(project, mapOf("gain" to 0.7f, "tone" to 0.5f))
        assertTrue(bode.size > 20)
        val scope = CircuitSimulator.computeTransientWaveform(project, mapOf("gain" to 0.7f, "vin_mv" to 200f))
        assertTrue(scope.size > 50)
    }
}
