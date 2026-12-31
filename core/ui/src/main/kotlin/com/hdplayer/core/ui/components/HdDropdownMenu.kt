package com.hdplayer.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/** Popup menu with the glass treatment: blurred backdrop, translucent tint and a light edge. */
@Composable
fun HdDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.frostedBackdrop(
            !rememberCrossWindowBlurEnabled(),
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.60f),
        ),
        containerColor = glassMenuColor(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = if (light) 0.70f else 0.16f)),
    ) {
        GlassWindowEffect(blurRadius = 18.dp, dim = 0f)
        content()
    }
}
