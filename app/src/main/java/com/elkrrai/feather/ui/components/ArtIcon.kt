package com.elkrrai.feather.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * A button's picture in the app's own art. It has its own colours, so it takes no tint; only the faintness of a disabled button carries over.
 * With [mirrored] it faces the other way in a right-to-left language, as an arrow has to.
 */
@Composable
fun ArtIcon(
    @DrawableRes art: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    mirrored: Boolean = false,
) {
    val flip = mirrored && LocalLayoutDirection.current == LayoutDirection.Rtl
    Image(
        painter = painterResource(art),
        contentDescription = contentDescription,
        modifier = modifier
            .size(size)
            .scale(scaleX = if (flip) -1f else 1f, scaleY = 1f)
            .alpha(LocalContentColor.current.alpha),
    )
}
