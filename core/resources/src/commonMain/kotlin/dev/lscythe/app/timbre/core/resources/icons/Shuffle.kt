package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Shuffle: ImageVector
    get() {
        if (_Shuffle != null) {
            return _Shuffle!!
        }
        _Shuffle =
            ImageVector.Builder(
                    name = "Shuffle",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(10f, 19f)
                        lineTo(2f, 19f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(8f)
                        close()
                        moveTo(22f, 19f)
                        horizontalLineToRelative(-8f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(8f)
                        close()
                        moveTo(12f, 17f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(18f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-4f)
                        horizontalLineToRelative(-4f)
                        lineTo(12f, 9f)
                        horizontalLineToRelative(4f)
                        lineTo(16f, 5f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(8f, 11f)
                        lineTo(2f, 11f)
                        lineTo(2f, 9f)
                        horizontalLineToRelative(6f)
                        close()
                    }
                }
                .build()

        return _Shuffle!!
    }

@Suppress("ObjectPropertyName") private var _Shuffle: ImageVector? = null
