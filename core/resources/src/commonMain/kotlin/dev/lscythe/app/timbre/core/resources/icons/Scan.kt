package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Scan: ImageVector
    get() {
        if (_Scan != null) {
            return _Scan!!
        }
        _Scan =
            ImageVector.Builder(
                    name = "Scan",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(16f, 2f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-4f)
                        close()
                        moveTo(20f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(20f, 16f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(16f, 20f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-4f)
                        close()
                        moveTo(4f, 20f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 22f)
                        close()
                        moveTo(2f, 16f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        lineTo(2f, 20f)
                        close()
                        moveTo(2f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        lineTo(2f, 8f)
                        close()
                        moveTo(4f, 2f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 4f)
                        close()
                        moveTo(7f, 8f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(8f)
                        lineTo(7f, 16f)
                        close()
                        moveTo(11f, 8f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(8f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(16f, 8f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(8f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Scan!!
    }

@Suppress("ObjectPropertyName") private var _Scan: ImageVector? = null
