package com.qambulance.androidapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

@Composable
fun HospitalBuildingIcon(
    contentDescription: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.semantics { this.contentDescription = contentDescription }) {
        val unit = size.minDimension / 32f
        val offsetX = (size.width - 32f * unit) / 2f
        val offsetY = (size.height - 32f * unit) / 2f

        fun point(
            x: Float,
            y: Float,
        ) = Offset(offsetX + x * unit, offsetY + y * unit)

        val building =
            Path().apply {
                fillType = PathFillType.EvenOdd
                moveTo(point(3f, 29f).x, point(3f, 29f).y)
                lineTo(point(3f, 14f).x, point(3f, 14f).y)
                lineTo(point(11f, 14f).x, point(11f, 14f).y)
                lineTo(point(11f, 6f).x, point(11f, 6f).y)
                lineTo(point(21f, 6f).x, point(21f, 6f).y)
                lineTo(point(21f, 14f).x, point(21f, 14f).y)
                lineTo(point(29f, 14f).x, point(29f, 14f).y)
                lineTo(point(29f, 29f).x, point(29f, 29f).y)
                close()

                fun cutout(
                    x: Float,
                    y: Float,
                    width: Float,
                    height: Float,
                ) {
                    addRect(Rect(point(x, y), Size(width * unit, height * unit)))
                }

                cutout(15f, 8f, 2f, 6f)
                cutout(13f, 10f, 6f, 2f)
                cutout(5.5f, 17f, 2f, 3f)
                cutout(9f, 17f, 2f, 3f)
                cutout(13f, 17f, 2f, 3f)
                cutout(17f, 17f, 2f, 3f)
                cutout(22.5f, 17f, 2f, 3f)
                cutout(26f, 17f, 2f, 3f)
                cutout(5.5f, 22f, 2f, 3f)
                cutout(9f, 22f, 2f, 3f)
                cutout(13f, 22f, 2f, 3f)
                cutout(17f, 22f, 2f, 3f)
                cutout(22.5f, 22f, 2f, 3f)
                cutout(26f, 22f, 2f, 3f)
                cutout(14f, 25f, 4f, 4f)
            }
        drawPath(building, tint)
    }
}
