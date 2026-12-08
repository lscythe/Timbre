package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Bookmark: ImageVector
    get() {
        if (_Bookmark != null) {
            return _Bookmark!!
        }
        _Bookmark =
            ImageVector.Builder(
                    name = "Bookmark",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(6f, 2f)
                        horizontalLineToRelative(12f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 4f)
                        close()
                        moveTo(4f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(18f)
                        lineTo(4f, 22f)
                        close()
                        moveTo(18f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(18f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(16f, 20f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(14f, 18f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(6f, 20f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 22f)
                        close()
                        moveTo(8f, 18f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 20f)
                        close()
                        moveTo(10f, 16f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-4f)
                        close()
                    }
                }
                .build()

        return _Bookmark!!
    }

@Suppress("ObjectPropertyName") private var _Bookmark: ImageVector? = null
