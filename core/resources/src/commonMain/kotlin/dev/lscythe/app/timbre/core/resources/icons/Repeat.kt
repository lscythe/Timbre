package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Repeat: ImageVector
    get() {
        if (_Repeat != null) {
            return _Repeat!!
        }
        _Repeat =
            ImageVector.Builder(
                    name = "Repeat",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(17f, 5f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(5f, 17f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 19f)
                        close()
                        moveTo(11f, 3f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(9f, 1f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(8f)
                        lineTo(9f, 9f)
                        close()
                        moveTo(9f, 9f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 11f)
                        close()
                        moveTo(19f, 17f)
                        lineTo(9f, 17f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(10f)
                        close()
                        moveTo(5f, 7f)
                        lineTo(3f, 7f)
                        verticalLineToRelative(10f)
                        horizontalLineToRelative(2f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(13f, 15f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(15f, 13f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(8f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(15f, 21f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(5f, 5f)
                        horizontalLineToRelative(10f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 7f)
                        close()
                        moveTo(19f, 17f)
                        horizontalLineToRelative(2f)
                        lineTo(21f, 7f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Repeat!!
    }

@Suppress("ObjectPropertyName") private var _Repeat: ImageVector? = null
