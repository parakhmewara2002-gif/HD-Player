package com.hdplayer.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.hdplayer.core.ui.theme.HdRadius
import com.hdplayer.core.ui.theme.LocalGraphicsProfile

/** Consistent 28dp rounded shape token for sheets and dialogs. */
val HdDialogShape: Shape = RoundedCornerShape(HdRadius.sheet)
val HdSheetShape: Shape = RoundedCornerShape(topStart = HdRadius.sheet, topEnd = HdRadius.sheet)

/** Translucent 28dp modal bottom sheet with a crisp minimal pill drag handle. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HdBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor: Color = glassContainerColor(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val blurOn = rememberCrossWindowBlurEnabled()
    val frost = !blurOn && android.os.Build.VERSION.SDK_INT >= 26
    val frostTint = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.66f)
    val handle: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .padding(top = 10.dp, bottom = 8.dp)
                .width(38.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(HdRadius.pill))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)),
        )
    }
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        sheetMaxWidth = 720.dp,
        shape = HdSheetShape,
        containerColor = if (frost) Color.Transparent else containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = Color.Black.copy(alpha = if (blurOn) 0.16f else 0.32f),
        dragHandle = if (frost) null else handle,
        content = {
            GlassWindowEffect()
            if (frost) {
                Column(Modifier.fillMaxWidth().clip(HdSheetShape).frostedBackdrop(true, frostTint)) {
                    Box(Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally)) { handle() }
                    content()
                }
            } else {
                content()
            }
        },
    )
}
