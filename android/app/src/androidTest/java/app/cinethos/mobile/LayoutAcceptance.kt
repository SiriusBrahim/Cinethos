package app.cinethos.mobile

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import org.junit.Assert.fail

/**
 * Acceptance checks that go beyond "the screen root is displayed":
 * - every clickable node in the visible window exposes at least a 48dp x 48dp target,
 * - visible nodes stay inside the horizontal window bounds unless they belong to a
 *   horizontally scrollable container,
 * - Text nodes do not report clipped layout overflow (ellipsis is allowed).
 */
fun ComposeContentTestRule.assertLayoutAcceptance(
    rootTag: String,
    density: Float = 1f
) {
    val rootNode = onNodeWithTag(rootTag, useUnmergedTree = true).fetchSemanticsNode()
    val rootBounds = rootNode.boundsInRoot
    val minTargetPx = 48f * density
    val issues = mutableListOf<String>()

    fun describe(node: SemanticsNode): String {
        val text = node.config.getOrNull(SemanticsProperties.Text)
            ?.joinToString(separator = " | ") { it.text }
        val description = node.config.getOrNull(SemanticsProperties.ContentDescription)
            ?.joinToString()
        val role = node.config.getOrNull(SemanticsProperties.Role)
        return "text=$text description=$description role=$role size=${node.size} position=${node.positionInRoot} bounds=${node.boundsInRoot}"
    }

    fun visit(node: SemanticsNode, parentHorizontalScroll: Boolean) {
        val config = node.config
        val inHorizontalScroll = parentHorizontalScroll ||
            config.contains(SemanticsProperties.HorizontalScrollAxisRange)
        val size = node.size
        val position = node.positionInRoot
        val bounds = node.boundsInRoot
        val visible = bounds.width > 0f && bounds.height > 0f &&
            bounds.right > rootBounds.left && bounds.left < rootBounds.right &&
            bounds.bottom > rootBounds.top && bounds.top < rootBounds.bottom

        if (visible) {
            if (config.contains(SemanticsActions.OnClick)) {
                if (size.width < minTargetPx || size.height < minTargetPx) {
                    issues += "Touch target below 48dp: ${describe(node)}"
                }
            }
            if (!inHorizontalScroll) {
                val left = position.x
                val right = position.x + size.width
                if (left < rootBounds.left - 1f || right > rootBounds.right + 1f) {
                    issues += "Horizontal overflow: ${describe(node)} root=$rootBounds"
                }
            }
            val textAction = config.getOrNull(SemanticsActions.GetTextLayoutResult)
            if (textAction?.action != null) {
                val results = mutableListOf<TextLayoutResult>()
                textAction.action?.invoke(results)
                val layout = results.firstOrNull()
                if (layout != null && layout.layoutInput.overflow == TextOverflow.Clip) {
                    // Ignore sub-pixel rounding (<= 1px) that hasVisualOverflow reports for
                    // text that fits exactly; flag real width/height overflow or dropped lines.
                    val paragraph = layout.multiParagraph
                    val widthOverflow = paragraph.width > layout.size.width + 1f
                    val heightOverflow = paragraph.height > layout.size.height + 1f
                    val droppedLines = paragraph.didExceedMaxLines
                    if (widthOverflow || heightOverflow || droppedLines) {
                        issues += "Clipped text: ${describe(node)} layout=${layout.size} paragraph=${paragraph.width}x${paragraph.height} exceeded=${paragraph.didExceedMaxLines} lines=${layout.lineCount} maxLines=${paragraph.maxLines}"
                    }
                }
            }
        }
        node.children.forEach { child -> visit(child, inHorizontalScroll) }
    }

    val rootScrollable = rootNode.config.contains(SemanticsProperties.HorizontalScrollAxisRange)
    rootNode.children.forEach { child -> visit(child, rootScrollable) }

    if (issues.isNotEmpty()) {
        fail(
            "$rootTag layout acceptance failed (${issues.size} issue(s)):\n" +
                issues.distinct().take(25).joinToString(separator = "\n")
        )
    }
}
