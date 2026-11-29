package com.example.engine

import com.example.model.CircuitProject
import kotlin.math.*

data class BodePoint(val freqHz: Double, val gainDb: Double)
data class ScopeSample(val timeMs: Float, val vinV: Float, val voutV: Float)

object CircuitSimulator {

    fun computeBodeResponse(
        project: CircuitProject,
        paramValues: Map<String, Float>
    ): List<BodePoint> {
        val profile = project.simulationProfile
        val gainSlider = paramValues["gain"] ?: 0.6f
        val toneSlider = paramValues["tone"] ?: 0.65f
        val levelSlider = paramValues["level"] ?: 0.8f

        val passbandGainDb = when (profile.topology) {
            "REGULATOR" -> 0.0
            "SYNTH_555" -> 12.0 * levelSlider
            else -> (profile.baseGainDb * (0.35 + gainSlider * 1.15)) + (levelSlider - 0.5) * 6.0
        }

        val hpHz = profile.highPassHz.toDouble().coerceAtLeast(15.0)
        val lpHz = (profile.baseCutoffHz * (0.25 + toneSlider * 1.75)).toDouble().coerceAtLeast(350.0)

        val points = mutableListOf<BodePoint>()
        val steps = 80
        val minLog = log10(20.0)
        val maxLog = log10(20000.0)

        for (i in 0..steps) {
            val logF = minLog + (maxLog - minLog) * (i.toDouble() / steps)
            val f = 10.0.pow(logF)

            val db = if (profile.topology == "REGULATOR") {
                // Ripple rejection / low-pass PSU filter rolloff
                val fc = 120.0 * (0.5 + toneSlider)
                -10.0 * log10(1.0 + (f / fc).pow(2.0)) - 28.0
            } else {
                val hpAtten = -10.0 * log10(1.0 + (hpHz / f).pow(2.0))
                val lpAtten = -10.0 * log10(1.0 + (f / lpHz).pow(2.0))
                val presenceBump = if (profile.topology == "PREAMP") {
                    2.5 * exp(-((log10(f) - log10(1800.0)).pow(2.0)) / 0.18)
                } else 0.0
                passbandGainDb + hpAtten + lpAtten + presenceBump
            }
            points.add(BodePoint(f, db.coerceIn(-45.0, 40.0)))
        }
        return points
    }

    fun computeTransientWaveform(
        project: CircuitProject,
        paramValues: Map<String, Float>
    ): List<ScopeSample> {
        val profile = project.simulationProfile
        val gainSlider = paramValues["gain"] ?: 0.6f
        val toneSlider = paramValues["tone"] ?: 0.65f
        val levelSlider = paramValues["level"] ?: 0.8f
        val inputAmpMv = paramValues["vin_mv"] ?: 150f
        val freqHz = paramValues["freq_hz"] ?: 440f

        val vinPeakV = (inputAmpMv / 1000f).coerceIn(0.02f, 2.5f)
        val clipV = profile.clippingThresholdV.coerceAtLeast(0.5f)
        val linearGain = 10.0.pow((profile.baseGainDb * (0.35 + gainSlider * 1.15)) / 20.0).toFloat()

        val samples = mutableListOf<ScopeSample>()
        val totalMs = (2000f / freqHz.coerceAtLeast(60f)).coerceIn(2f, 25f)
        val count = 160

        for (i in 0..count) {
            val tMs = totalMs * (i.toFloat() / count)
            val tSec = tMs / 1000f
            val phase = 2f * PI.toFloat() * freqHz * tSec

            val vin = vinPeakV * sin(phase)
            val vout = when (profile.topology) {
                "SYNTH_555" -> {
                    // Stepped square / PWM synth wave modulated by pitch/step pots
                    val carrier = if (sin(phase * (1f + gainSlider * 2f)) >= 0f) 1f else -1f
                    val stepGate = if (sin(phase * (0.5f + toneSlider)) >= -0.2f) 1f else 0.25f
                    (carrier * stepGate * clipV * 0.88f * levelSlider)
                }
                "REGULATOR" -> {
                    // Unregulated input ripple vs rock-solid regulated DC + tiny mV ripple
                    val ripple = vinPeakV * 0.4f * sin(phase * 0.5f)
                    val regulated = profile.clippingThresholdV + ripple * 0.03f
                    regulated
                }
                else -> {
                    // Soft JFET / Op-Amp saturation near headroom rail
                    val raw = vin * linearGain * (0.4f + levelSlider * 0.8f)
                    val asymmetric = if (profile.topology == "PREAMP" && raw > 0f) raw * 1.08f else raw
                    clipV * tanh((asymmetric / clipV).toDouble()).toFloat()
                }
            }
            samples.add(ScopeSample(tMs, vin, vout))
        }
        return samples
    }
}
