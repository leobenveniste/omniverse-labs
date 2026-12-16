package com.omniverselabs.aura_launcher.data

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class CanvasShape(val label: String) {
    CIRCLE("Circle"),
    TRIANGLE("Triangle"),
    WAVE("Wave"),
    ARROW("Arrow")
}

sealed class CanvasRecognitionResult {
    data class ShapeMatch(val shape: CanvasShape, val snappedPoints: List<Offset>) : CanvasRecognitionResult()
    data class LetterMatch(val letter: Char) : CanvasRecognitionResult()
}

/**
 * Lightweight $1 Unistroke-inspired recognizer for:
 * 1) Geometric shapes (Circle, Triangle, Wave, Arrow) with crisp snapped geometry.
 * 2) Giant letters (A-Z subset + common initials) for Zero-UI Letter-Scrubbing.
 * 3) Inline math expression evaluator for Universal Search.
 */
object CanvasGestureRecognizer {
    private const val RESAMPLE_N = 32

    private val shapeTemplates: Map<CanvasShape, List<Offset>> = mapOf(
        CanvasShape.CIRCLE to normalize((0..32).map { i ->
            val a = (i / 32f) * (2f * PI.toFloat())
            Offset(cos(a), sin(a))
        }),
        CanvasShape.TRIANGLE to normalize(
            listOf(Offset(0f, -1f), Offset(1f, 0.8f), Offset(-1f, 0.8f), Offset(0f, -1f))
        ),
        CanvasShape.WAVE to normalize((0..24).map { i ->
            val t = i / 24f
            Offset(t * 2f - 1f, -sin(t * 2f * PI.toFloat()) * 0.6f)
        }),
        CanvasShape.ARROW to normalize(
            listOf(Offset(-1f, 0f), Offset(1f, 0f), Offset(0.4f, -0.5f), Offset(1f, 0f), Offset(0.4f, 0.5f))
        )
    )

    private val letterTemplates: Map<Char, List<Offset>> = mapOf(
        'A' to normalize(listOf(Offset(-0.7f, 1f), Offset(0f, -1f), Offset(0.7f, 1f))),
        'C' to normalize((0..20).map { i ->
            val a = (0.35f + (i / 20f) * 1.3f) * PI.toFloat()
            Offset(cos(a), sin(a))
        }),
        'G' to normalize(listOf(
            Offset(0.7f, -0.6f), Offset(0f, -1f), Offset(-0.8f, 0f),
            Offset(0f, 1f), Offset(0.8f, 0.2f), Offset(0.2f, 0.2f)
        )),
        'I' to normalize(listOf(Offset(0f, -1f), Offset(0f, 1f))),
        'L' to normalize(listOf(Offset(-0.6f, -1f), Offset(-0.6f, 1f), Offset(0.7f, 1f))),
        'M' to normalize(listOf(
            Offset(-0.9f, 1f), Offset(-0.6f, -1f), Offset(0f, 0.2f), Offset(0.6f, -1f), Offset(0.9f, 1f)
        )),
        'P' to normalize(listOf(
            Offset(-0.5f, 1f), Offset(-0.5f, -1f), Offset(0.5f, -0.7f), Offset(0.5f, 0f), Offset(-0.5f, 0f)
        )),
        'S' to normalize(listOf(
            Offset(0.6f, -0.8f), Offset(-0.5f, -0.5f), Offset(0.5f, 0.3f), Offset(-0.6f, 0.8f)
        )),
        'W' to normalize(listOf(
            Offset(-0.9f, -1f), Offset(-0.5f, 1f), Offset(0f, -0.2f), Offset(0.5f, 1f), Offset(0.9f, -1f)
        ))
    )

    fun recognize(rawPoints: List<Offset>): CanvasRecognitionResult? {
        if (rawPoints.size < 6) return null
        val len = pathLength(rawPoints)
        if (len < 60f) return null

        val candidate = normalize(rawPoints)

        // Check geometric shapes first
        var bestShape: CanvasShape? = null
        var bestShapeDist = Float.MAX_VALUE
        for ((shape, template) in shapeTemplates) {
            val d = pathDistance(candidate, template)
            if (d < bestShapeDist) {
                bestShapeDist = d
                bestShape = shape
            }
        }

        // Check letters
        var bestLetter: Char? = null
        var bestLetterDist = Float.MAX_VALUE
        for ((letter, template) in letterTemplates) {
            val d = pathDistance(candidate, template)
            if (d < bestLetterDist) {
                bestLetterDist = d
                bestLetter = letter
            }
        }

        return if (bestShape != null && bestShapeDist <= bestLetterDist && bestShapeDist < 0.55f) {
            val snapped = projectTemplateToBounds(shapeTemplates[bestShape]!!, rawPoints)
            CanvasRecognitionResult.ShapeMatch(bestShape, snapped)
        } else if (bestLetter != null && bestLetterDist < 0.65f) {
            CanvasRecognitionResult.LetterMatch(bestLetter)
        } else null
    }

    private fun projectTemplateToBounds(template: List<Offset>, raw: List<Offset>): List<Offset> {
        val minX = raw.minOf { it.x }
        val maxX = raw.maxOf { it.x }
        val minY = raw.minOf { it.y }
        val maxY = raw.maxOf { it.y }
        val cx = (minX + maxX) / 2f
        val cy = (minY + maxY) / 2f
        val scale = max(maxX - minX, maxY - minY).coerceAtLeast(80f) / 2f
        return template.map { Offset(cx + it.x * scale, cy + it.y * scale) }
    }

    private fun normalize(points: List<Offset>): List<Offset> {
        val resampled = resample(points, RESAMPLE_N)
        val c = centroid(resampled)
        val translated = resampled.map { Offset(it.x - c.x, it.y - c.y) }
        val maxDist = translated.maxOfOrNull { hypot(it.x, it.y) }?.coerceAtLeast(1e-4f) ?: 1f
        return translated.map { Offset(it.x / maxDist, it.y / maxDist) }
    }

    private fun resample(points: List<Offset>, n: Int): List<Offset> {
        val totalLen = pathLength(points).coerceAtLeast(1e-4f)
        val interval = totalLen / (n - 1)
        var dAccum = 0f
        val out = mutableListOf(points.first())
        val src = points.toMutableList()
        var i = 1
        while (i < src.size) {
            val prev = src[i - 1]
            val curr = src[i]
            val d = hypot(curr.x - prev.x, curr.y - prev.y)
            if (dAccum + d >= interval) {
                val t = (interval - dAccum) / d
                val q = Offset(prev.x + t * (curr.x - prev.x), prev.y + t * (curr.y - prev.y))
                out.add(q)
                src.add(i, q)
                dAccum = 0f
            } else {
                dAccum += d
            }
            i++
        }
        while (out.size < n) out.add(points.last())
        return out.take(n)
    }

    private fun pathLength(points: List<Offset>): Float {
        var sum = 0f
        for (i in 1 until points.size) {
            sum += hypot(points[i].x - points[i - 1].x, points[i].y - points[i - 1].y)
        }
        return sum
    }

    private fun centroid(points: List<Offset>): Offset {
        var sx = 0f
        var sy = 0f
        points.forEach { sx += it.x; sy += it.y }
        return Offset(sx / points.size, sy / points.size)
    }

    private fun pathDistance(a: List<Offset>, b: List<Offset>): Float {
        val n = min(a.size, b.size)
        var sum = 0f
        for (i in 0 until n) {
            sum += hypot(a[i].x - b[i].x, a[i].y - b[i].y)
        }
        return sum / n
    }

    /**
     * Evaluates simple arithmetic expressions like "24*7" or "(10+5)/3".
     */
    fun evaluateMathExpression(raw: String): String? {
        val expr = raw.replace(" ", "")
        if (expr.isEmpty() || !expr.any { it in "+-*/" }) return null
        if (!expr.all { it.isDigit() || it in "+-*/()." }) return null

        return runCatching {
            var pos = 0
            fun peek(): Char? = if (pos < expr.length) expr[pos] else null

            lateinit var parseExprFn: () -> Double

            fun parseFactorLocal(): Double {
                if (peek() == '+') { pos++; return parseFactorLocal() }
                if (peek() == '-') { pos++; return -parseFactorLocal() }
                if (peek() == '(') {
                    pos++
                    val v = parseExprFn()
                    if (peek() != ')') throw IllegalArgumentException("Unclosed paren")
                    pos++
                    return v
                }
                val start = pos
                while (peek()?.let { it.isDigit() || it == '.' } == true) pos++
                if (start == pos) throw IllegalArgumentException("Expected number")
                return expr.substring(start, pos).toDouble()
            }

            fun parseTermLocal(): Double {
                var x = parseFactorLocal()
                while (true) {
                    x = when (peek()) {
                        '*' -> { pos++; x * parseFactorLocal() }
                        '/' -> {
                            pos++
                            val d = parseFactorLocal()
                            if (d == 0.0) throw ArithmeticException("div0")
                            x / d
                        }
                        else -> return x
                    }
                }
            }

            parseExprFn = {
                var x = parseTermLocal()
                while (true) {
                    x = when (peek()) {
                        '+' -> { pos++; x + parseTermLocal() }
                        '-' -> { pos++; x - parseTermLocal() }
                        else -> break
                    }
                }
                x
            }

            val result = parseExprFn()
            if (pos != expr.length || result.isNaN() || result.isInfinite()) return null
            if (result % 1.0 == 0.0) result.toLong().toString()
            else String.format(java.util.Locale.US, "%.4f", result).trimEnd('0').trimEnd('.')
        }.getOrNull()
    }
}
