package com.elkrrai.feather.feature.story

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.elkrrai.feather.R
import com.elkrrai.feather.domain.habit.SquirrelFace

/** The round button that opens the squirrel family's story, wearing [face]. */
@Composable
fun SquirrelButton(face: SquirrelFace, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(face.picture()),
            contentDescription = stringResource(R.string.squirrel_title),
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(SkyTop, SkyBottom)))
                .border(1.dp, Ring, CircleShape),
        )
    }
}

private val SkyTop = Color(0xFF2D6278)
private val SkyBottom = Color(0xFF1A3848)
private val Ring = Color(0xFF86C8DE)

@DrawableRes
private fun SquirrelFace.picture(): Int = when (this) {
    SquirrelFace.HIM_ACORN -> R.drawable.face_him_acorn
    SquirrelFace.HIM_SURPRISED -> R.drawable.face_him_surprised
    SquirrelFace.HIM_CHEER -> R.drawable.face_him_cheer
    SquirrelFace.HIM_STICK -> R.drawable.face_him_stick
    SquirrelFace.HIM_LEAF -> R.drawable.face_him_leaf
    SquirrelFace.HIM_TONGUE -> R.drawable.face_him_tongue
    SquirrelFace.HIM_LAUGH -> R.drawable.face_him_laugh
    SquirrelFace.HER_SMILE -> R.drawable.face_her_smile
    SquirrelFace.HER_SURPRISED -> R.drawable.face_her_surprised
    SquirrelFace.HER_HAPPY -> R.drawable.face_her_happy
    SquirrelFace.BOY -> R.drawable.face_boy
    SquirrelFace.GIRL -> R.drawable.face_girl
    SquirrelFace.BOY_JUMP -> R.drawable.face_boy_jump
    SquirrelFace.GIRL_LAUGH -> R.drawable.face_girl_laugh
}
