package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Search: ImageVector
    get() {
        if (_Search != null) {
            return _Search!!
        }
        _Search =
            ImageVector.Builder(
                    name = "Search",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(22f, 22f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(20f, 20f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(14f, 18f)
                        lineTo(6f, 18f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(8f)
                        close()
                        moveTo(18f, 18f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(6f, 16f)
                        lineTo(4f, 16f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(16f, 16f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(4f, 14f)
                        lineTo(2f, 14f)
                        lineTo(2f, 6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(18f, 14f)
                        horizontalLineToRelative(-2f)
                        lineTo(16f, 6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(6f, 6f)
                        lineTo(4f, 6f)
                        lineTo(4f, 4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(16f, 6f)
                        horizontalLineToRelative(-2f)
                        lineTo(14f, 4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(14f, 4f)
                        lineTo(6f, 4f)
                        lineTo(6f, 2f)
                        horizontalLineToRelative(8f)
                        close()
                    }
                }
                .build()

        return _Search!!
    }

@Suppress("ObjectPropertyName") private var _Search: ImageVector? = null
