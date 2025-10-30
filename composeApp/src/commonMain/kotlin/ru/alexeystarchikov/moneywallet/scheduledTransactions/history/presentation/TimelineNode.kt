package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource

@Composable
fun TimelineNode(
    position: TimelineNodePosition,
    circleParameters: CircleParameters,
    lineParameters: LineParameters? = null,
    contentStartOffset: Dp = 16.dp,
    spacerBetweenNodes: Dp = 32.dp,
    onClick: () -> Unit = {},
    context: @Composable (modifier: Modifier) -> Unit
) {
    val iconPainter = circleParameters.icon?.let { painterResource(resource = it) }
    val iconVector = circleParameters.imageVector?.let { rememberVectorPainter(it) }

    Box(
        modifier = Modifier
            .wrapContentSize()
            .drawBehind {
                val circleRadiusInPx = circleParameters.radius.toPx()
                val spacerBetweenNodesInPx = spacerBetweenNodes.toPx()

                lineParameters?.let {
                    val startYPosition =
                        if (position == TimelineNodePosition.FIRST)
                            (this.size.height + spacerBetweenNodesInPx) / 2f
                        else
                            0f
                    val endYPosition =
                        if (position == TimelineNodePosition.LAST)
                            (this.size.height + spacerBetweenNodesInPx) / 2f
                        else
                            this.size.height + spacerBetweenNodesInPx / 2f
                    drawLine(
                        brush = lineParameters.brush,
                        start = Offset(x = circleRadiusInPx, y = startYPosition),
                        end = Offset(x = circleRadiusInPx, y = endYPosition),
                        strokeWidth = lineParameters.strokeWidth.toPx(),
                        pathEffect =
                            if (lineParameters.isDash)
                                PathEffect.dashPathEffect(floatArrayOf(50f, 25f), 0f)
                            else
                                null
                    )
                }

                val circleCenter = Offset(
                    x = circleRadiusInPx,
                    y = if (position == TimelineNodePosition.LAST)
                        (this.size.height + spacerBetweenNodesInPx) / 2f
                    else
                        (this.size.height + spacerBetweenNodesInPx) / 2f - circleRadiusInPx
                )

                drawCircle(
                    color = circleParameters.backgroundColor,
                    radius = circleRadiusInPx,
                    center = circleCenter
                )

                circleParameters.stroke?.let { stroke ->
                    val strokeWidthInPx = stroke.width.toPx()
                    drawCircle(
                        color = stroke.color,
                        radius = circleRadiusInPx - strokeWidthInPx / 2,
                        center = circleCenter,
                        style = Stroke(width = strokeWidthInPx)
                    )
                }

                iconPainter?.let { painter ->
                    this.withTransform(
                        transformBlock = {
                            translate(
                                left = circleCenter.x - painter.intrinsicSize.width / 2f,
                                top = circleCenter.y - painter.intrinsicSize.height / 2f
                            )
                        },
                        drawBlock = {
                            this.drawIntoCanvas {
                                with(painter) {
                                    draw(intrinsicSize)
                                }
                            }
                        })
                }

                iconVector?.let { vector ->
                    this.withTransform(
                        transformBlock = {
                            translate(
                                left = circleCenter.x - vector.intrinsicSize.width / 2f,
                                top = circleCenter.y - vector.intrinsicSize.height / 2f
                            )
                        },
                        drawBlock = {
                            this.drawIntoCanvas {
                                with(vector) {
                                    draw(intrinsicSize)
                                }
                            }
                        })
                }
            }
    ) {
        Card(
            modifier = Modifier
                .defaultMinSize(minHeight = circleParameters.radius * 2)
                .padding(
                    start = circleParameters.radius * 2 + contentStartOffset,
                    top = if (position != TimelineNodePosition.FIRST) spacerBetweenNodes / 2 else 0.dp,
                    bottom = if (position != TimelineNodePosition.LAST) spacerBetweenNodes / 2 else 0.dp
                ),
            shape = CardDefaults.shape,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            onClick = onClick
        ) {
            context(Modifier.padding(8.dp))
        }
    }
}