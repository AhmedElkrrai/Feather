package com.elkrrai.feather.ui.brand.scenes

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.elkrrai.feather.ui.brand.BirdMood
import com.elkrrai.feather.ui.brand.OwlIllustration
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import com.elkrrai.feather.R
import com.elkrrai.feather.ui.theme.DayPhase
import com.elkrrai.feather.ui.today.dayPhaseFor
import com.elkrrai.feather.ui.today.showsMoon
import java.time.LocalTime

// Where the bird stands in each scene: its 96 by 96 box is moved and scaled by one transform. The
// numbers put its feet on the ground, the branch or the rim of the nest or bin.
internal val EmptyListBird = BirdPlacement(x = 32f, y = 44f, scale = 1.4f)
internal val NothingDueBird = BirdPlacement(x = 52f, y = 36f, scale = 1f)
internal val NoResultsBird = BirdPlacement(x = 14f, y = 94f, scale = 0.9f, tilt = -10f)
internal val RemindersBlockedBird = BirdPlacement(x = 116f, y = 118f, scale = 0.6f)
internal val TrashEmptyBird = BirdPlacement(x = 80f, y = 43f, scale = 0.8f)

/** How wide the sunrise's sun is with its rays, in board units. */
private const val FIRST_LAUNCH_SUN = 100

private const val FIRST_LAUNCH_CHICK_HEIGHT = 64f

/**
 * One of the eight scenes of the illustration kit, drawn on a 200-unit-wide board and shown at
 * [size]. The scene says nothing to screen readers; put the sentence under it.
 */
@Composable
fun Illustration(kind: SceneKind, modifier: Modifier = Modifier, size: Dp = 190.dp) {
    when (kind) {
        SceneKind.EmptyList -> EmptyListScene(size, modifier)
        SceneKind.ClearSkies -> ClearSkiesScene(size, size, modifier)
        SceneKind.NothingDue -> NothingDueScene(size, modifier)
        SceneKind.HungryChick -> HungryChickScene(size, modifier)
        SceneKind.NoResults -> NoResultsScene(size, modifier)
        SceneKind.BackupSaved -> BackupSavedScene(size, modifier)
        SceneKind.RemindersBlocked -> RemindersBlockedScene(size, modifier)
        SceneKind.FirstLaunch -> FirstLaunchScene(size, modifier)
        SceneKind.TrashEmpty -> TrashEmptyScene(size, modifier)
        SceneKind.OwlAlone -> OwlAloneScene(size, modifier)
        SceneKind.HungryOwl -> HungryOwlScene(size, modifier)
    }
}

/** The owl by itself, centred on the board. */
@Composable
private fun OwlAloneScene(size: Dp, modifier: Modifier) = SceneFrame(size, modifier) {
    val owl = BirdPlacement(x = 36f, y = 40f, scale = 1.3f)
    OwlIllustration(
        modifier = Modifier
            .offset(x = unit * owl.x, y = unit * owl.y)
            .size(unit * owl.side),
    )
}

/** The owl beneath the leafy goal tree. */
@Composable
private fun EmptyListScene(size: Dp, modifier: Modifier) = SceneFrame(
    size,
    modifier,
    height = size * 2.5f,
) {
    Image(
        painter = painterResource(R.drawable.goal_tree),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        alignment = Alignment.BottomCenter,
        modifier = Modifier
            .offset(y = unit * -52f)
            .size(width = unit * 200f, height = unit * 500f)
            .graphicsLayer {
                scaleX = 2f
                scaleY = 2f
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
            },
    )
    val owl = EmptyListBird.copy(y = EmptyListBird.y + 270f)
    OwlIllustration(
        modifier = Modifier
            .offset(x = unit * owl.x, y = unit * owl.y)
            .size(unit * owl.side),
    )
}

/**
 * A sleeping bird on a branch, with a cloud and, by day, a small sun (the dark one at dusk) or, at
 * night, a moon: the same as the Today header.
 */
@Composable
private fun NothingDueScene(size: Dp, modifier: Modifier) = SceneFrame(size, modifier) {
    val p = palette
    val perch = Perch.under(NothingDueBird)
    val phase = remember { dayPhaseFor(LocalTime.now()) }
    val night = showsMoon(phase)
    Layer {
        drawCloud(p, Offset(46f, 38f))
        if (night) drawMoon(p, Offset(158f, 16f), 30f)
    }
    if (!night) {
        Image(
            painter = painterResource(if (phase == DayPhase.Dusk) R.drawable.sun_dusk else R.drawable.sun_day),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .offset(x = unit * 158f, y = unit * 18f)
                .size(unit * 32f),
        )
    }
    PerchBranch(perch)
    SceneBird(BirdMood.SLEEPING, NothingDueBird)
    Layer { drawLeaf(perch.twigTip, 20f, -15f, p.leaf) }
}

/** A bird tilting its head at a loupe held over bare twigs. */
@Composable
private fun NoResultsScene(size: Dp, modifier: Modifier) = SceneFrame(size, modifier) {
    val p = palette
    Layer {
        drawGround(p)
        drawTwig(p, Offset(132f, 172f), Offset(128f, 116f))
        drawTwig(p, Offset(152f, 172f), Offset(160f, 104f))
        drawTwig(p, Offset(172f, 172f), Offset(170f, 128f))
    }
    SceneBird(BirdMood.IDLE, NoResultsBird)
    Layer { drawLoupe(p, Offset(150f, 112f), 24f) }
}

/** A woven basket with its lid ajar, a moss check badge, and a sky-blue feather drifting by. */
@Composable
private fun BackupSavedScene(size: Dp, modifier: Modifier) = SceneFrame(size, modifier) {
    val p = palette
    Layer {
        drawGround(p)
        drawBasket(p, 100f, 108f, 164f, 48f, 40f)
        // The lid is lifted on its right side; a dark wedge shows between it and the rim.
        val gap = Path().apply {
            moveTo(52f, 104f)
            lineTo(148f, 104f)
            lineTo(150f, 82f)
            close()
        }
        drawPath(gap, p.weave)
        rotate(-14f, pivot = Offset(52f, 104f)) {
            drawRoundRect(p.bowl, topLeft = Offset(50f, 92f), size = Size(100f, 12f), cornerRadius = CornerRadius(6f, 6f))
        }
        drawCheckBadge(p, Offset(146f, 134f), 15f)
        // The feather: a leaf shape with a quill, swaying a little.
        rotate(28f + sway() * 2f, pivot = Offset(46f, 62f)) {
            drawLeaf(Offset(46f, 76f), 40f, 0f, p.sky)
            drawLine(p.cream.copy(alpha = 0.7f), Offset(46f, 76f), Offset(77f, 45f), 1.6f, StrokeCap.Round)
        }
    }
}

/** An amber bell crossed by a twig (not a red slash), with a small bird peeking from behind it. */
@Composable
private fun RemindersBlockedScene(size: Dp, modifier: Modifier) = SceneFrame(size, modifier) {
    val p = palette
    Layer { drawGround(p, y = 176f) }
    SceneBird(BirdMood.IDLE, RemindersBlockedBird)
    Layer {
        drawBell(p, 100f, 30f)
        drawLine(p.bowl, Offset(56f, 160f), Offset(150f, 70f), 7f, StrokeCap.Round)
        drawLeaf(Offset(146f, 74f), 24f, -10f, p.leaf)
    }
}

/** A cracked egg with a small chick peeking out, and the sun climbing over a dawn horizon. */
@Composable
private fun FirstLaunchScene(size: Dp, modifier: Modifier) = SceneFrame(size, modifier, risingSun = true) {
    val p = palette
    val sun = ImageBitmap.imageResource(R.drawable.sun_day)
    Layer {
        // The sun starts low behind the horizon and climbs 24 units.
        translate(left = 100f - FIRST_LAUNCH_SUN / 2f, top = 168f - sunRise() - FIRST_LAUNCH_SUN / 2f) {
            drawImage(sun, dstSize = IntSize(FIRST_LAUNCH_SUN, FIRST_LAUNCH_SUN), filterQuality = FilterQuality.High)
        }
        drawOval(p.dawnGround, topLeft = Offset(6f, 146f), size = Size(188f, 52f))
    }
    // a small chick peeking out of the shell, rocking now and then
    Chick(
        picture = R.drawable.chick_3,
        left = 100f - FIRST_LAUNCH_CHICK_HEIGHT * 0.797f / 2f,
        top = 134f - FIRST_LAUNCH_CHICK_HEIGHT,
        wobbleMillis = 2_100,
        degrees = 4f,
        startAt = 0.3f,
        moving = rememberBirdMotionAllowed(),
        height = FIRST_LAUNCH_CHICK_HEIGHT,
    )
    Layer {
        // The lower half of the shell, with a zigzag crack along its top.
        val shell = Path().apply {
            moveTo(60f, 124f)
            lineTo(70f, 114f)
            lineTo(80f, 124f)
            lineTo(90f, 112f)
            lineTo(100f, 124f)
            lineTo(110f, 112f)
            lineTo(120f, 124f)
            lineTo(130f, 114f)
            lineTo(140f, 124f)
            cubicTo(144f, 150f, 126f, 172f, 100f, 172f)
            cubicTo(74f, 172f, 56f, 150f, 60f, 124f)
            close()
        }
        drawPath(shell, p.cream)
        drawCircle(p.amber.copy(alpha = 0.5f), radius = 2f, center = Offset(80f, 146f))
        drawCircle(p.coral.copy(alpha = 0.45f), radius = 1.8f, center = Offset(118f, 140f))
        drawCircle(p.amber.copy(alpha = 0.5f), radius = 1.6f, center = Offset(104f, 160f))
    }
}

/** A woven bin with its lid leaned against it, a happy bird on the rim, and a leaf. */
@Composable
private fun TrashEmptyScene(size: Dp, modifier: Modifier) = SceneFrame(size, modifier) {
    val p = palette
    Layer {
        drawGround(p)
        drawBasket(p, 118f, 112f, 168f, 36f, 30f)
        // The lid, standing on its edge against the bin.
        rotate(-72f, pivot = Offset(60f, 168f)) {
            drawRoundRect(p.bowl, topLeft = Offset(60f, 162f), size = Size(60f, 12f), cornerRadius = CornerRadius(6f, 6f))
        }
        drawLine(p.bowl, Offset(172f, 168f), Offset(172f, 148f), 3f, StrokeCap.Round)
        drawLeaf(Offset(172f, 152f), 26f, -10f, p.leaf)
    }
    SceneBird(BirdMood.IDLE, TrashEmptyBird)
}
