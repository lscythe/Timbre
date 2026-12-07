package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.RepeatOne: ImageVector
    get() {
        if (_RepeatOne != null) {
            return _RepeatOne!!
        }
        _RepeatOne =
            ImageVector.Builder(
                    name = "RepeatOne",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(19f, 19f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        lineTo(9f, 19f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(10f)
                        close()
                        moveTo(7f, 19f)
                        lineTo(5f, 19f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(5f, 17f)
                        lineTo(3f, 17f)
                        lineTo(3f, 7f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(21f, 17f)
                        horizontalLineToRelative(-2f)
                        lineTo(19f, 7f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(13f, 9f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 15f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        lineTo(9f, 11f)
                        lineTo(9f, 9f)
                        close()
                        moveTo(11f, 3f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 7f)
                        lineTo(5f, 5f)
                        horizontalLineToRelative(4f)
                        lineTo(9f, 1f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(19f, 7f)
                        horizontalLineToRelative(-2f)
                        lineTo(17f, 5f)
                        horizontalLineToRelative(2f)
                        close()
                    }
                }
                .build()

        return _RepeatOne!!
    }

@Suppress("ObjectPropertyName") private var _RepeatOne: ImageVector? = null
