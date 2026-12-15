package com.elkrrai.feather.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.elkrrai.feather.R
import com.elkrrai.feather.ui.LocalPermanentMenu

/**
 * The back arrow every screen's top bar starts with. On a tablet it is bigger: a larger target and a larger arrow.
 * The drawable is autoMirrored, so the arrow flips in RTL languages.
 */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tablet = LocalPermanentMenu.current
    IconButton(onClick = onClick, modifier = modifier.size(if (tablet) 56.dp else 48.dp)) {
        ArtIcon(R.drawable.btn_back, stringResource(R.string.action_back), size = if (tablet) 32.dp else 26.dp, mirrored = true)
    }
}
