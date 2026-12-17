package eu.kanade.presentation.tv

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Default indication for everything clickable. Draws an outline that is easy to spot from the couch
 * around whatever the remote is currently focusing.
 */
data class TvFocusIndication(private val color: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode {
        return TvFocusIndicationNode(interactionSource, color)
    }
}

private class TvFocusIndicationNode(
    private val interactionSource: InteractionSource,
    private val color: Color,
) : Modifier.Node(), DrawModifierNode {

    private var focusCount = 0
    private var pressCount = 0

    override fun onAttach() {
        focusCount = 0
        pressCount = 0
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is FocusInteraction.Focus -> focusCount++
                    is FocusInteraction.Unfocus -> focusCount--
                    is PressInteraction.Press -> pressCount++
                    is PressInteraction.Release -> pressCount--
                    is PressInteraction.Cancel -> pressCount--
                }
                invalidateDraw()
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (pressCount > 0) {
            drawRect(color = color.copy(alpha = PRESSED_ALPHA))
        }
        if (focusCount > 0) {
            val stroke = 3.dp.toPx()
            drawRect(color = color.copy(alpha = FOCUSED_ALPHA))
            drawRoundRect(
                color = color,
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = CornerRadius(8.dp.toPx()),
                style = Stroke(width = stroke),
            )
        }
    }
}

private const val FOCUSED_ALPHA = 0.12f
private const val PRESSED_ALPHA = 0.2f
