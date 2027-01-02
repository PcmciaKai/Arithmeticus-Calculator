package com.vortessence.arithmeticus.ui.math

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val SUBSCRIPT_STYLE = SpanStyle(fontSize = 0.65.em, baselineShift = BaselineShift(-0.2f))
private val SUPERSCRIPT_STYLE = SpanStyle(fontSize = 0.72.em, baselineShift = BaselineShift(0.35f))
private const val DIGIT_GROUP_SEPARATOR = '\u202F'

/**
 * Formats a constant's canonical symbol (such as `"q_e"`, `"k_B"`, `"R_∞"`, or `"ε₀"`) in textbook
 * style with a Roboto subscript span, avoiding literal underscores and mismatched Unicode fallback glyphs.
 */
fun formatConstantSymbol(symbol: String): AnnotatedString {
    val underscore = symbol.indexOf('_')
    if (underscore in (1 until symbol.lastIndex)) {
        return buildAnnotatedString {
            append(symbol.substring(0, underscore))
            withStyle(SUBSCRIPT_STYLE) { append(symbol.substring(underscore + 1)) }
        }
    }
    val subStart = symbol.indexOfFirst { it in '\u2080'..'\u2089' }
    if (subStart > 0 && symbol.substring(subStart).all { it in '\u2080'..'\u2089' }) {
        val digits = symbol.substring(subStart).map { ('0'.code + (it.code - '\u2080'.code)).toChar() }.joinToString("")
        return buildAnnotatedString {
            append(symbol.substring(0, subStart))
            withStyle(SUBSCRIPT_STYLE) { append(digits) }
        }
    }
    return AnnotatedString(symbol)
}

/**
 * Formats a constant's value and optional unit in textbook notation: scientific notation uses
 * `×10` with a superscript exponent and proper minus sign (`−`), decimal marks follow [DecimalMark],
 * large integer parts optionally use digit grouping, and superscripts inside units are styled
 * consistently in Roboto.
 */
fun formatConstantValue(valueString: String, unit: String?, groupDigits: Boolean = false): AnnotatedString =
    buildAnnotatedString {
        val eIndex = valueString.indexOfFirst { it == 'e' || it == 'E' }
        if (eIndex > 0 && eIndex < valueString.lastIndex) {
            val mantissa = formatMantissa(valueString.substring(0, eIndex), groupDigits)
            val exponent = valueString.substring(eIndex + 1).replace('-', '−').removePrefix("+")
            append(mantissa)
            append("×10")
            withStyle(SUPERSCRIPT_STYLE) { append(exponent) }
        } else {
            append(formatMantissa(valueString, groupDigits))
        }
        if (!unit.isNullOrEmpty()) {
            append(' ')
            var i = 0
            while (i < unit.length) {
                if (superscriptCharToPlain(unit[i]) != null) {
                    val start = i
                    while (i < unit.length && superscriptCharToPlain(unit[i]) != null) i++
                    val plain = buildString(i - start) {
                        for (k in start until i) append(superscriptCharToPlain(unit[k])!!)
                    }
                    withStyle(SUPERSCRIPT_STYLE) { append(plain) }
                } else {
                    append(unit[i])
                    i++
                }
            }
        }
    }

/**
 * Renders a constant symbol in textbook style: subscripted symbols use [formatConstantSymbol], and
 * `"√2"` draws a radical sign with an overbar matching [MathExpressionView]'s radicals.
 */
@Composable
fun ConstantSymbol(
    symbol: String,
    fontSize: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.Medium
) {
    if (symbol == "√2") {
        RadicalTwoSymbol(fontSize = fontSize, color = color, fontWeight = fontWeight, modifier = modifier)
    } else {
        Text(
            text = formatConstantSymbol(symbol),
            fontSize = fontSize,
            fontWeight = fontWeight,
            color = color,
            modifier = modifier
        )
    }
}

/** Canonical search form of [symbol] without underscores and with ASCII digits for subscripts. */
fun searchableConstantSymbol(symbol: String): String = buildString(symbol.length) {
    for (c in symbol) {
        when (c) {
            '_' -> continue
            in '\u2080'..'\u2089' -> append(('0'.code + (c.code - '\u2080'.code)).toChar())
            else -> append(c)
        }
    }
}

@Composable
private fun RadicalTwoSymbol(
    fontSize: TextUnit,
    color: Color,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier
) {
    val radicandFontSize = (fontSize.value * 0.9f).sp
    var geometry by remember { mutableStateOf<FloatArray?>(null) }
    Layout(
        content = {
            Text(text = "2", fontSize = radicandFontSize, fontWeight = fontWeight, color = color)
        },
        modifier = modifier.drawBehind {
            val g = geometry ?: return@drawBehind
            val path = Path().apply {
                moveTo(g[0], g[1])
                lineTo(g[2], g[3])
                lineTo(g[4], g[5])
                lineTo(g[6], g[7])
                lineTo(g[8], g[7])
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = g[9], cap = StrokeCap.Butt, join = StrokeJoin.Round)
            )
        }
    ) { measurables, constraints ->
        val em = fontSize.toPx()
        val stroke = (if (fontWeight >= FontWeight.Bold) 0.085f else 0.075f) * em
        val barLength = 0.13f * em
        val downWidth = 0.12f * em
        val upWidth = 0.26f * em
        val barHeight = 0.4f * em
        val overbarGap = 0.08f * em
        val radicandStart = 0.06f * em
        val radicandEnd = 0.12f * em
        val placeable = measurables[0].measure(constraints.copy(minWidth = 0, minHeight = 0))
        val topX = barLength + downWidth + upWidth
        val radicandX = topX + radicandStart
        val width = (radicandX + placeable.width + radicandEnd).roundToInt()
        val height = (stroke + overbarGap + placeable.height).roundToInt()
        val signBottom = height - stroke / 2f
        val barY = height - barHeight
        geometry = floatArrayOf(
            0f, barY,
            barLength, barY,
            barLength + downWidth, signBottom,
            topX, stroke / 2f,
            width.toFloat(),
            stroke
        )
        val radicandY = (stroke + overbarGap).roundToInt()
        layout(width, height, mapOf(MathAxis to radicandY + placeable.mathAxis())) {
            placeable.place(radicandX.roundToInt(), radicandY)
        }
    }
}

private fun formatMantissa(mantissa: String, groupDigits: Boolean): String {
    val grouped = if (!groupDigits) mantissa else {
        val dot = mantissa.indexOf('.')
        val intPart = if (dot >= 0) mantissa.substring(0, dot) else mantissa
        if (intPart.length <= 4) {
            mantissa
        } else {
            val groupedInt = buildString {
                intPart.forEachIndexed { idx, ch ->
                    if (idx > 0 && (intPart.length - idx) % 3 == 0) append(DIGIT_GROUP_SEPARATOR)
                    append(ch)
                }
            }
            if (dot >= 0) groupedInt + mantissa.substring(dot) else groupedInt
        }
    }
    return DecimalMark.display(grouped)
}

private fun superscriptCharToPlain(c: Char): Char? = when (c) {
    '⁻' -> '−'
    '⁰' -> '0'
    '¹' -> '1'
    '²' -> '2'
    '³' -> '3'
    '⁴' -> '4'
    '⁵' -> '5'
    '⁶' -> '6'
    '⁷' -> '7'
    '⁸' -> '8'
    '⁹' -> '9'
    else -> null
}
