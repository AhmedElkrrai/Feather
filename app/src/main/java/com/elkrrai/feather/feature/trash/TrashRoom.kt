package com.elkrrai.feather.feature.trash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.elkrrai.feather.R
import com.elkrrai.feather.domain.repository.TRASH_RETENTION_DAYS
import com.elkrrai.feather.feature.tip.findActivity
import com.elkrrai.feather.ui.components.BackButton
import kotlin.math.roundToInt

/** How much the room is narrowed, at most, to fill a phone, which is taller for its width than the picture. */
private const val SQUEEZE = 0.92f

private val Cream = Color(0xFFF6ECD8)

/**
 * The Trash with nothing in it: a storeroom of forgotten things over the whole screen, and only the way back. The picture says
 * nothing aloud, so those who cannot see it are told what the words used to say.
 */
@Composable
internal fun TrashRoom(onBack: () -> Unit, modifier: Modifier = Modifier) {
    LightIconsOverTheRoom()
    val words = stringResource(R.string.scene_trash_empty) + " " + stringResource(R.string.trash_empty_body, TRASH_RETENTION_DAYS.toInt())
    val room = ImageBitmap.imageResource(R.drawable.trash_room)
    Box(modifier.fillMaxSize().background(Color.Black)) {
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = words }) {
            val natural = size.height * room.width / room.height
            // it fills the height; narrowed a little and trimmed at the sides to fill a phone, and whole on black on a wider screen
            val width = maxOf(natural * SQUEEZE, minOf(size.width, natural))
            drawImage(
                room,
                dstOffset = IntOffset(((size.width - width) / 2f).roundToInt(), 0),
                dstSize = IntSize(width.roundToInt(), size.height.roundToInt()),
                filterQuality = FilterQuality.High,
            )
        }
        Box(Modifier.statusBarsPadding().padding(start = 8.dp, top = 8.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.85f))) {
            CompositionLocalProvider(LocalContentColor provides Cream) {
                BackButton(onClick = onBack)
            }
        }
    }
}

/** The room is dark in either theme: the system bars' icons are light while it shows, and go back after. */
@Composable
private fun LightIconsOverTheRoom() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val status = controller?.isAppearanceLightStatusBars
        val navigation = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            if (status != null) controller?.isAppearanceLightStatusBars = status
            if (navigation != null) controller?.isAppearanceLightNavigationBars = navigation
        }
    }
}
