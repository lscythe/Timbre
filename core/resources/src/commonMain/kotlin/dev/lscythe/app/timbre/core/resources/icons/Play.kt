package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Play: ImageVector
    get() {
        if (_Play != null) {
            return _Play!!
        }
        _Play =
            ImageVector.Builder(
                    name = "Play",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(15f, 11f)
                        horizontalLineToRelative(-2f)
                        lineTo(13f, 9f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(15f, 15f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(13f, 17f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(13f, 9f)
                        horizontalLineToRelative(-2f)
                        lineTo(11f, 7f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(11f, 7f)
                        lineTo(9f, 7f)
                        lineTo(9f, 5f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(9f, 21f)
                        lineTo(7f, 21f)
                        lineTo(7f, 3f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(15f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(9f, 17f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 19f)
                        close()
                    }
                }
                .build()

        return _Play!!
    }

@Suppress("ObjectPropertyName") private var _Play: ImageVector? = null
