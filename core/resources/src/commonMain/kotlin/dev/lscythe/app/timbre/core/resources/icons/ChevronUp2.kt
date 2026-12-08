package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.ChevronUp2: ImageVector
    get() {
        if (_ChevronUp2 != null) {
            return _ChevronUp2!!
        }
        _ChevronUp2 =
            ImageVector.Builder(
                    name = "ChevronUp2",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(17f, 15f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(-2f)
                        verticalLineTo(9f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineTo(9f)
                        verticalLineToRelative(2f)
                        horizontalLineTo(7f)
                        verticalLineToRelative(2f)
                        close()
                    }
                }
                .build()

        return _ChevronUp2!!
    }

@Suppress("ObjectPropertyName") private var _ChevronUp2: ImageVector? = null
