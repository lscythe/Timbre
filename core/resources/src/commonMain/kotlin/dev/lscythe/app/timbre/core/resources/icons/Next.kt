package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Next: ImageVector
    get() {
        if (_Next != null) {
            return _Next!!
        }
        _Next =
            ImageVector.Builder(
                    name = "Next",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(6f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 18f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 20f)
                        close()
                        moveTo(18f, 4f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(16f)
                        horizontalLineToRelative(2f)
                        close()
                    }
                }
                .build()

        return _Next!!
    }

@Suppress("ObjectPropertyName") private var _Next: ImageVector? = null
