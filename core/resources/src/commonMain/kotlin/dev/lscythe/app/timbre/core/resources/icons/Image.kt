package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Image: ImageVector
    get() {
        if (_Image != null) {
            return _Image!!
        }
        _Image =
            ImageVector.Builder(
                    name = "Image",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(4f, 2f)
                        horizontalLineToRelative(16f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 4f)
                        close()
                        moveTo(4f, 20f)
                        horizontalLineToRelative(16f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 22f)
                        close()
                        moveTo(2f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(16f)
                        lineTo(2f, 20f)
                        close()
                        moveTo(20f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(16f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(16f, 12f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(14f, 14f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(18f, 14f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(10f, 14f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(12f, 16f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(14f, 18f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(20f, 16f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(8f, 16f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 18f)
                        close()
                        moveTo(6f, 18f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 20f)
                        close()
                        moveTo(8f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 8f)
                        close()
                        moveTo(6f, 8f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 10f)
                        close()
                        moveTo(8f, 10f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 12f)
                        close()
                        moveTo(10f, 8f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Image!!
    }

@Suppress("ObjectPropertyName") private var _Image: ImageVector? = null
