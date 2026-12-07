package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Minus: ImageVector
    get() {
        if (_Minus != null) {
            return _Minus!!
        }
        _Minus =
            ImageVector.Builder(
                    name = "Minus",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(4f, 11f)
                        horizontalLineToRelative(16f)
                        verticalLineToRelative(2f)
                        horizontalLineTo(4f)
                        close()
                    }
                }
                .build()

        return _Minus!!
    }

@Suppress("ObjectPropertyName") private var _Minus: ImageVector? = null
