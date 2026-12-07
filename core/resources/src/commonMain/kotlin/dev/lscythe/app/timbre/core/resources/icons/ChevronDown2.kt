package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.ChevronDown2: ImageVector
    get() {
        if (_ChevronDown2 != null) {
            return _ChevronDown2!!
        }
        _ChevronDown2 =
            ImageVector.Builder(
                    name = "ChevronDown2",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(17f, 9f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineTo(9f)
                        verticalLineToRelative(-2f)
                        horizontalLineTo(7f)
                        verticalLineTo(9f)
                        close()
                    }
                }
                .build()

        return _ChevronDown2!!
    }

@Suppress("ObjectPropertyName") private var _ChevronDown2: ImageVector? = null
