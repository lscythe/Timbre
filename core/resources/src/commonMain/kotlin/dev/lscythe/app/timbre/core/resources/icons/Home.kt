package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Home: ImageVector
    get() {
        if (_Home != null) {
            return _Home!!
        }
        _Home =
            ImageVector.Builder(
                    name = "Home",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(4f, 20f)
                        horizontalLineToRelative(16f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 22f)
                        close()
                        moveTo(20f, 10f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(10f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(2f, 10f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(10f)
                        lineTo(2f, 20f)
                        close()
                        moveTo(4f, 8f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 10f)
                        close()
                        moveTo(6f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 8f)
                        close()
                        moveTo(8f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 6f)
                        close()
                        moveTo(10f, 2f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-4f)
                        close()
                        moveTo(14f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(16f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(18f, 8f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(8f, 14f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        lineTo(8f, 20f)
                        close()
                        moveTo(10f, 12f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-4f)
                        close()
                        moveTo(14f, 14f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Home!!
    }

@Suppress("ObjectPropertyName") private var _Home: ImageVector? = null
