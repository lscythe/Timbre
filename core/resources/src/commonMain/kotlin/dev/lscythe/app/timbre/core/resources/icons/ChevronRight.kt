package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.ChevronRight: ImageVector
    get() {
        if (_ChevronRight != null) {
            return _ChevronRight!!
        }
        _ChevronRight =
            ImageVector.Builder(
                    name = "ChevronRight",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(16f, 13f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        close()
                        moveTo(14f, 11f)
                        lineTo(14f, 9f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        close()
                        moveTo(14f, 15f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        close()
                        moveTo(12f, 9f)
                        lineTo(12f, 7f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        close()
                        moveTo(12f, 17f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        close()
                        moveTo(10f, 7f)
                        lineTo(10f, 5f)
                        lineTo(8f, 5f)
                        verticalLineToRelative(2f)
                        close()
                        moveTo(10f, 19f)
                        verticalLineToRelative(-2f)
                        lineTo(8f, 17f)
                        verticalLineToRelative(2f)
                        close()
                    }
                }
                .build()

        return _ChevronRight!!
    }

@Suppress("ObjectPropertyName") private var _ChevronRight: ImageVector? = null
