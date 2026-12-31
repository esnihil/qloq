package io.github.esnihil.qloq.ui.hooks

import androidx.compose.material3.toPath
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon

/**
 * A Compose [Shape] backed by a [Morph] between two normalized ([0, 1]) [RoundedPolygon]s.
 *
 * Uses Material 3's [Morph.toPath], scales to the layout [Size], and translates the resulting
 * path bounds center to [Size.center] so shapes stay centered and full-size during morphs.
 */
@Immutable
class MorphPolygonShape(
    private val morph: Morph,
    private val percentage: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path()
        morph.toPath(progress = percentage, path = path, startAngle = 0)
        val matrix = Matrix().apply { scale(x = size.width, y = size.height) }
        path.transform(matrix)
        path.translate(size.center - path.getBounds().center)
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MorphPolygonShape) return false
        return morph === other.morph && percentage == other.percentage
    }

    override fun hashCode(): Int {
        var result = System.identityHashCode(morph)
        result = 31 * result + percentage.hashCode()
        return result
    }
}
