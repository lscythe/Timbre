package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Plus: ImageVector
    get() {
        if (_Plus != null) {
            return _Plus!!
        }
        _Plus =
            ImageVector.Builder(
                    name = "Plus",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(13f, 11f)
                        horizontalLineToRelative(7f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-7f)
                        verticalLineToRelative(7f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-7f)
                        horizontalLineTo(4f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(7f)
                        verticalLineTo(4f)
                        horizontalLineToRelative(2f)
                        close()
                    }
                }
                .build()

        return _Plus!!
    }

@Suppress("ObjectPropertyName") private var _Plus: ImageVector? = null
