package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Moon: ImageVector
    get() {
        if (_Moon != null) {
            return _Moon!!
        }
        _Moon =
            ImageVector.Builder(
                    name = "Moon",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(18f, 22f)
                        lineTo(8f, 22f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(10f)
                        close()
                        moveTo(8f, 20f)
                        lineTo(6f, 20f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(20f, 20f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(6f, 18f)
                        lineTo(4f, 18f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(22f, 18f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-4f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(4f, 16f)
                        lineTo(2f, 16f)
                        lineTo(2f, 6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(18f, 16f)
                        horizontalLineToRelative(-6f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(6f)
                        close()
                        moveTo(12f, 14f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(10f, 12f)
                        lineTo(8f, 12f)
                        lineTo(8f, 6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(6f, 6f)
                        lineTo(4f, 6f)
                        lineTo(4f, 4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(14f, 4f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        lineTo(10f, 4f)
                        lineTo(6f, 4f)
                        lineTo(6f, 2f)
                        horizontalLineToRelative(8f)
                        close()
                    }
                }
                .build()

        return _Moon!!
    }

@Suppress("ObjectPropertyName") private var _Moon: ImageVector? = null
