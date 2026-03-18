package com.peng.markdownviewer.markdown

import android.content.Context
import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import org.commonmark.node.Heading
import org.commonmark.node.Node
import org.commonmark.node.Paragraph
import org.commonmark.node.ThematicBreak

class MarkdownSpacingDecoration(
    context: Context
) : RecyclerView.ItemDecoration() {

    private val density = context.resources.displayMetrics.density

    // Spacing values in dp: Pair(topDp, bottomDp)
    private val headingMajorSpacing = Pair(24f, 12f)   // H1, H2
    private val headingMinorSpacing = Pair(20f, 8f)    // H3-H6
    private val paragraphSpacing = Pair(4f, 4f)
    private val thematicBreakSpacing = Pair(24f, 24f)
    private val defaultSpacing = Pair(4f, 4f)

    // Node list maintained externally via updateNodes()
    private var nodes: List<Node> = emptyList()

    fun updateNodes(nodes: List<Node>) {
        this.nodes = nodes
    }

    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        outRect.set(0, 0, 0, 0)

        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return
        if (position >= nodes.size) return

        // First item: no top spacing
        if (position == 0) return

        // Collapse margins: top = max(current.top, previous.bottom)
        val currentSpacing = getSpacing(nodes[position])
        val previousSpacing = getSpacing(nodes[position - 1])
        outRect.top = dpToPx(maxOf(currentSpacing.first, previousSpacing.second))
    }

    private fun getSpacing(node: Node): Pair<Float, Float> {
        return when (node) {
            is Heading -> if (node.level <= 2) headingMajorSpacing else headingMinorSpacing
            is Paragraph -> paragraphSpacing
            is ThematicBreak -> thematicBreakSpacing
            else -> defaultSpacing
        }
    }

    private fun dpToPx(dp: Float): Int {
        return (dp * density + 0.5f).toInt()
    }
}
