package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.ChevronDown: ImageVector
    get() {
        if (_ChevronDown != null) {
            return _ChevronDown!!
        }
        _ChevronDown =
            ImageVector.Builder(
                    name = "ChevronDown",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(13f, 16f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(11f, 14f)
                        lineTo(9f, 14f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(15f, 14f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(9f, 12f)
                        lineTo(7f, 12f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(17f, 12f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(7f, 10f)
                        lineTo(5f, 10f)
                        lineTo(5f, 8f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(19f, 10f)
                        horizontalLineToRelative(-2f)
                        lineTo(17f, 8f)
                        horizontalLineToRelative(2f)
                        close()
                    }
                }
                .build()

        return _ChevronDown!!
    }

@Suppress("ObjectPropertyName") private var _ChevronDown: ImageVector? = null
