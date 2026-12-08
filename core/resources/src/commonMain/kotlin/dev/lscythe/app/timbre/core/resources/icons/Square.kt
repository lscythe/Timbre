package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Square: ImageVector
    get() {
        if (_Square != null) {
            return _Square!!
        }
        _Square =
            ImageVector.Builder(
                    name = "Square",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(2f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(16f)
                        lineTo(2f, 20f)
                        close()
                        moveTo(4f, 20f)
                        horizontalLineToRelative(16f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 22f)
                        close()
                        moveTo(20f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(16f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(4f, 2f)
                        horizontalLineToRelative(16f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 4f)
                        close()
                    }
                }
                .build()

        return _Square!!
    }

@Suppress("ObjectPropertyName") private var _Square: ImageVector? = null
