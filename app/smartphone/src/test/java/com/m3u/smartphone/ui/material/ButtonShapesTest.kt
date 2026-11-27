package com.m3u.smartphone.ui.material

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Material 3 Expressive buttons change shape while pressed only when they get `shapes`.
 * The plain overload keeps a fixed shape, so a new button without it would look out of place.
 * A button that sets its own `shape` is left alone.
 */
class ButtonShapesTest {
    @Test
    fun everyMaterialButtonMorphsWhenPressed() {
        val missing = File("src/main/java").walkTopDown()
            .filter { it.extension == "kt" }
            .flatMap { file -> buttonCallsWithoutShapes(file.readText()).map { "${file.path}:$it" } }
            .toList()
        assertTrue(
            missing.isEmpty(),
            "add shapes = ButtonDefaults.shapes() / IconButtonDefaults.shapes() to:\n" +
                missing.joinToString("\n"),
        )
    }

    @Test
    fun theCheckFindsAButtonWithoutShapes() {
        val source = """
            IconButton(onClick = {}) { Icon() }
            TextButton(onClick = {}, shapes = ButtonDefaults.shapes()) { Text("ok") }
            TextButton(onClick = {}, shape = CircleShape) { Text("custom") }
            private fun IconButton(onClick: () -> Unit) {}
        """.trimIndent()
        assertTrue(buttonCallsWithoutShapes(source) == listOf(1))
    }
}

private val BUTTON_CALL = Regex(
    """(?<![\w.])(Button|TextButton|FilledTonalButton|OutlinedButton|ElevatedButton|""" +
        """IconButton|FilledIconButton|FilledTonalIconButton|OutlinedIconButton)\("""
)

/** Line numbers of Material button calls whose arguments set neither `shapes` nor `shape`. */
private fun buttonCallsWithoutShapes(source: String): List<Int> =
    BUTTON_CALL.findAll(source).mapNotNull { match ->
        val before = source.substring(maxOf(0, match.range.first - 5), match.range.first)
        if (before.endsWith("fun ")) return@mapNotNull null
        val open = match.range.last
        var depth = 0
        var end = open
        while (end < source.length) {
            when (source[end]) {
                '(' -> depth++
                ')' -> if (--depth == 0) break
            }
            end++
        }
        val args = source.substring(open + 1, end)
        if (Regex("""\bshapes?\s*=""").containsMatchIn(args)) null
        else source.substring(0, match.range.first).count { it == '\n' } + 1
    }.toList()
