package com.elkrrai.feather.ui.brand.scenes

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.elkrrai.feather.R
import com.elkrrai.feather.domain.nest.NestItem
import com.elkrrai.feather.domain.nest.NestOutfit
import com.elkrrai.feather.domain.nest.NestStyle
import com.elkrrai.feather.ui.brand.BirdMood
import com.elkrrai.feather.ui.brand.OwlDress
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import kotlin.math.PI
import kotlin.math.sin


/**
 * The bird's nest with everything it has been given: a scarf, fairy lights, bunting, a lantern, moss,
 * glasses, a flower pot, a party hat, a basket of acorns, mushrooms, a wind chime and books (the scarf, the
 * glasses and the hat are worn by the bird itself). Only what has been earned is drawn. It is the same scene
 * kit as the empty states, so the bird is alive and the whole thing stays quiet. The nest itself is
 * the person's choice ([style]); the bird sits in it whichever it is.
 */
@Composable
fun NestScene(
    items: Set<NestItem>,
    modifier: Modifier = Modifier,
    size: Dp = 280.dp,
    style: NestStyle = NestStyle.BRAIDED,
    outfit: NestOutfit = NestOutfit(),
) =
    SceneFrame(size, modifier) {
        val p = palette
        val art = style.art()
        val nestHeight = NEST_WIDTH * art.heightPerWidth
        val nestTop = GROUND_LINE - nestHeight
        // the bird stands with its feet at the floor of this nest
        val bird = BirdPlacement(x = BIRD_X, y = nestTop + art.feet * nestHeight - BIRD_FEET * 96f * BIRD_SCALE, scale = BIRD_SCALE)
        val glow = rememberGlow()
        Layer {
            val bunting = NestItem.BUNTING in items && outfit.bunting != NestOutfit.NONE
            if (bunting) {
                // The bunting hangs on two ropes from the top of the board.
                drawLine(p.weave, Offset(20f, 0f), Offset(20f, 29f), 1.6f, StrokeCap.Round)
                drawLine(p.weave, Offset(180f, 0f), Offset(180f, 27f), 1.6f, StrokeCap.Round)
            }
            // the first choice is drawn here; the others are pictures, placed just after
            if (bunting && outfit.bunting == 0) drawBunting(p.coral, p.amber, p.sky, p.weave)
            drawGround(p, y = 176f, halfWidth = 70f)
        }
        if (NestItem.BUNTING in items) {
            Buntings.getOrNull(outfit.bunting - 1)?.let {
                Picture(it.picture, left = BUNTING_X, top = BUNTING_TOP, width = BUNTING_WIDTH, height = BUNTING_WIDTH * it.aspect)
            }
        }
        HangingThings(items, outfit, glow)
        NestLayer(art.back, nestTop, nestHeight)
        // what the bird wears: each garment shows once earned, in the choice made for it
        val dress = OwlDress(
            scarf = if (NestItem.SCARF in items) outfit.scarf else NestOutfit.NONE,
            glasses = if (NestItem.GLASSES in items) outfit.glasses else NestOutfit.NONE,
            hat = if (NestItem.PARTY_HAT in items) outfit.hat else NestOutfit.NONE,
        )
        SceneBird(BirdMood.IDLE, bird, dress, preens = false)
        // a little owlet beside it, rocking now and then, its feet down in the nest a little
        val chickHeight = NESTLING_HEIGHT
        Chick(
            picture = R.drawable.chick_3,
            left = NESTLING_CENTRE - chickHeight * 0.797f / 2f,
            top = nestTop + art.nestlingFeet * nestHeight - chickHeight,
            wobbleMillis = 2_100,
            degrees = 5f,
            startAt = 0.3f,
            moving = rememberBirdMotionAllowed(),
            height = chickHeight,
        )
        // the front of the nest, over the bird's feet
        NestLayer(art.front, nestTop, nestHeight)
        if (NestItem.FLOWER_POT in items) PotPicture(outfit.pot)
        // what stands on the ground in front: the mushrooms behind the moss, then the basket and the books
        if (NestItem.MUSHROOMS in items) {
            Mushrooms.getOrNull(outfit.mushrooms)?.let { Standing(it, centre = 7.6f, bottom = 174f, width = 32.1f) }
        }
        if (NestItem.MOSS in items) MossPicture(outfit.moss)
        if (NestItem.ACORN_BASKET in items) {
            Baskets.getOrNull(outfit.basket)?.let { Standing(it, centre = 48.4f, bottom = 199.9f, width = if (outfit.basket == 0) 31f else 35f) }
        }
        if (NestItem.BOOKS in items) {
            Books.getOrNull(outfit.books)?.let { Standing(it, centre = 140.8f, bottom = 200.2f, width = if (outfit.books == 0) 25.6f else 36.7f) }
        }
    }

/** The soft light of the bulbs and the lantern, breathing slowly; steady when nothing moves. */
@Composable
private fun rememberGlow(): () -> Float {
    if (!rememberBirdMotionAllowed()) return { 0.8f }
    val level = rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(GLOW_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow",
    )
    return { level.value }
}

/** The fairy lights, the wind chime and the lantern, hanging along the top. */
@Composable
private fun SceneScope.HangingThings(items: Set<NestItem>, outfit: NestOutfit, glow: () -> Float) {
    if (NestItem.FAIRY_LIGHTS in items && outfit.lights != NestOutfit.NONE && outfit.lights != 0) {
        Lights.getOrNull(outfit.lights - 1)?.let { art ->
            Picture(
                art.picture,
                left = 100f - art.width / 2f,
                top = LIGHTS_TOP,
                width = art.width,
                height = art.width * art.aspect,
                light = Modifier.drawBehind {
                    for ((x, y, color) in art.lit) {
                        drawHalo(Offset(x * size.width, y * size.height), art.halo * size.width, color, glow())
                    }
                },
            )
        }
    }
    if (NestItem.FAIRY_LIGHTS in items && outfit.lights == 0) {
        Picture(
            R.drawable.nest_fairy_lights,
            left = 100f - LIGHTS_WIDTH / 2f,
            top = LIGHTS_TOP,
            width = LIGHTS_WIDTH,
            height = LIGHTS_WIDTH * LIGHTS_ASPECT,
            light = Modifier.drawBehind {
                val unitPx = size.width / LIGHTS_WIDTH
                for ((x, y, color) in Bulbs) {
                    drawHalo(Offset(x * size.width, y * size.height), 9f * unitPx, color, glow())
                }
            },
        )
    }
    if (NestItem.WIND_CHIME in items) {
        Chimes.getOrNull(outfit.chime)?.let { WindChime(it) }
    }
    if (NestItem.LANTERN in items) {
        Lanterns.getOrNull(outfit.lantern)?.let {
            val width = LANTERN_HEIGHT / it.aspect
            Picture(
                it.picture,
                left = LANTERN_CENTRE - width / 2f,
                top = LANTERN_TOP,
                width = width,
                height = LANTERN_HEIGHT,
                // a halo behind, and a little of the light over the glass itself
                light = Modifier.drawWithContent {
                    val unitPx = size.width / width
                    val glass = Offset(size.width / 2f, 0.7f * size.height)
                    drawHalo(glass, 30f * unitPx, LanternLight, glow())
                    drawContent()
                    drawHalo(glass, 11f * unitPx, LanternLight, glow() * 0.7f)
                },
            )
        }
    }
}

private fun DrawScope.drawHalo(centre: Offset, radius: Float, color: Color, strength: Float) {
    drawCircle(
        brush = Brush.radialGradient(listOf(color.copy(alpha = 0.55f * strength), Color.Transparent), center = centre, radius = radius),
        radius = radius,
        center = centre,
    )
}

/** A picture placed in board units; it may reach past the board, into the card around it. */
@Composable
private fun SceneScope.Picture(
    @DrawableRes picture: Int,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    light: Modifier = Modifier,
) {
    Image(
        painter = painterResource(picture),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier
            .offset(x = unit * left, y = unit * top)
            .wrapContentSize(Alignment.TopStart, unbounded = true)
            .size(unit * width, unit * height)
            .then(light),
    )
}

/** One string of a wind chime: its picture, the size of the whole chime, and where on it the string is tied. */
private class Strand(@DrawableRes val picture: Int, val x: Float, val y: Float)

/** A wind chime taken apart (see art/nest_prizes/split_chime.py): the branch and what hangs from it, [width] by 320. */
private class ChimeArt(val width: Float, @DrawableRes val branch: Int, val strands: List<Strand>)

private val Chimes = listOf(
    ChimeArt(
        248f,
        R.drawable.nest_chime_0_branch,
        listOf(
            Strand(R.drawable.nest_chime_0_0, 45f, 29f), Strand(R.drawable.nest_chime_0_1, 86f, 39f),
            Strand(R.drawable.nest_chime_0_2, 136f, 47f), Strand(R.drawable.nest_chime_0_3, 191f, 47f),
        ),
    ),
    ChimeArt(
        205f,
        R.drawable.nest_chime_1_branch,
        listOf(
            Strand(R.drawable.nest_chime_1_0, 47f, 45f), Strand(R.drawable.nest_chime_1_1, 63f, 49f),
            Strand(R.drawable.nest_chime_1_2, 97f, 51f), Strand(R.drawable.nest_chime_1_3, 127f, 48f),
            Strand(R.drawable.nest_chime_1_4, 161f, 40f),
        ),
    ),
)

private const val CHIME_PIXELS_HIGH = 320f

/** One round of the wind: a gust that rises and dies away, and the strings swinging in it. */
private const val WIND_MILLIS = 7_000

/**
 * The wind chime at the right: the branch holds still and each string swings from its knot, a little out of step with
 * the others, more in a gust and hardly at all between. With nothing moving they hang straight.
 */
@Composable
private fun SceneScope.WindChime(art: ChimeArt) {
    val wind = if (rememberBirdMotionAllowed()) {
        rememberInfiniteTransition(label = "wind").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(WIND_MILLIS, easing = LinearEasing), RepeatMode.Restart),
            label = "wind",
        )
    } else {
        null
    }
    val width = CHIME_HEIGHT * art.width / CHIME_PIXELS_HIGH
    val left = 197f - width / 2f
    art.strands.forEachIndexed { n, strand ->
        Picture(
            strand.picture,
            left,
            top = 0f,
            width = width,
            height = CHIME_HEIGHT,
            light = Modifier.graphicsLayer {
                transformOrigin = TransformOrigin(strand.x / art.width, strand.y / CHIME_PIXELS_HIGH)
                rotationZ = wind?.let { swing(n, it.value) } ?: 0f
            },
        )
    }
    Picture(art.branch, left, 0f, width, CHIME_HEIGHT)
}

/** The angle of string [n] at [phase] (0 to 1) of a round, in degrees. Whole turns only, so the round joins up. */
private fun swing(n: Int, phase: Float): Float {
    val turn = 2f * PI.toFloat()
    val gust = 0.3f + 0.7f * (sin(turn * phase) + 1f) / 2f
    val sway = sin(turn * (3f * phase + n * 0.19f)) + 0.35f * sin(turn * (7f * phase + n * 0.31f))
    return gust * (3f + 5f * sway)
}

/** One choice of a prize: its picture, and that picture's height for each unit of its width. */
private class PrizeArt(@DrawableRes val picture: Int, val aspect: Float)

/** On the ground: [centre] across, its foot at [bottom]. */
@Composable
private fun SceneScope.Standing(art: PrizeArt, centre: Float, bottom: Float, width: Float) =
    Picture(art.picture, centre - width / 2f, bottom - width * art.aspect, width, width * art.aspect)

private val Lanterns = listOf(PrizeArt(R.drawable.nest_lantern_0, 340f / 153f), PrizeArt(R.drawable.nest_lantern_1, 340f / 173f))
private val Mushrooms = listOf(PrizeArt(R.drawable.nest_mushrooms_0, 155f / 180f), PrizeArt(R.drawable.nest_mushrooms_1, 174f / 180f))
private val Baskets = listOf(PrizeArt(R.drawable.nest_basket_0, 192f / 180f), PrizeArt(R.drawable.nest_basket_1, 137f / 180f))
private val Books = listOf(PrizeArt(R.drawable.nest_books_0, 260f / 190f), PrizeArt(R.drawable.nest_books_1, 117f / 190f))

/** One of the other bunting pictures, and its height for each unit of its width. */
private class BuntingArt(@DrawableRes val picture: Int, val aspect: Float)

private val Buntings = listOf(
    BuntingArt(R.drawable.nest_bunting_1, 203f / 670f),
    BuntingArt(R.drawable.nest_bunting_2, 229f / 663f),
    BuntingArt(R.drawable.nest_bunting_3, 235f / 660f),
)

// The ends of each picture are its rope's ends, tied at the two ropes from the top of the board.
private const val BUNTING_X = 17f
private const val BUNTING_WIDTH = 166f
private const val BUNTING_TOP = 24f

/** One of the other strings of lights: its picture, how wide it hangs, and where its lit ones are (shares of the picture) and their light. */
private class LightsArt(
    @DrawableRes val picture: Int,
    val aspect: Float,
    val width: Float,
    /** The halo's radius, a share of the picture's width. */
    val halo: Float,
    val lit: List<Triple<Float, Float, Color>>,
)

private val Lights = listOf(
    LightsArt(
        R.drawable.nest_lights_1, 197f / 714f, 200f, 0.035f,
        listOf(
            Triple(33f / 714f, 67f / 197f, Color(0xFFFFC76B)), Triple(86f / 714f, 107f / 197f, Color(0xFFFFC76B)),
            Triple(247f / 714f, 167f / 197f, Color(0xFFFFC76B)), Triple(345f / 714f, 182f / 197f, Color(0xFFFFC76B)),
            Triple(423f / 714f, 182f / 197f, Color(0xFFFFC76B)), Triple(641f / 714f, 95f / 197f, Color(0xFFFFC76B)),
            Triple(689f / 714f, 55f / 197f, Color(0xFFFFC76B)),
        ),
    ),
    LightsArt(
        R.drawable.nest_lights_2, 207f / 662f, 190f, 0.05f,
        listOf(
            Triple(88f / 662f, 131f / 207f, Color(0xFFFFF0C8)), Triple(188f / 662f, 168f / 207f, Color(0xFFFFD9A0)),
            Triple(293f / 662f, 182f / 207f, Color(0xFFB9D3E8)), Triple(402f / 662f, 182f / 207f, Color(0xFFFFD9A0)),
            Triple(511f / 662f, 156f / 207f, Color(0xFFFFF0C8)), Triple(602f / 662f, 110f / 207f, Color(0xFFB9D3E8)),
        ),
    ),
    LightsArt(
        R.drawable.nest_lights_3, 243f / 664f, 180f, 0.06f,
        listOf(
            Triple(55f / 664f, 139f / 243f, Color(0xFFFF9C8A)), Triple(157f / 664f, 174f / 243f, Color(0xFFFFF0D8)),
            Triple(254f / 664f, 194f / 243f, Color(0xFFFF9C8A)), Triple(355f / 664f, 189f / 243f, Color(0xFFFFF0D8)),
            Triple(467f / 664f, 177f / 243f, Color(0xFF8FB5D6)), Triple(571f / 664f, 144f / 243f, Color(0xFF8FB5D6)),
        ),
    ),
)

private const val LIGHTS_WIDTH = 226.7f
private const val LIGHTS_ASPECT = 285f / 1100f
private const val LIGHTS_TOP = -10f
private const val CHIME_HEIGHT = 57.4f
private const val LANTERN_HEIGHT = 61.7f
private const val LANTERN_CENTRE = 3.6f
private const val LANTERN_TOP = -9.6f
private const val GLOW_MILLIS = 1_800
private val LanternLight = Color(0xFFFFC76B)

/** Where each bulb is in the picture of the lights (shares of its width and height), and its light. */
private val Bulbs = listOf(
    Triple(87f / 1100f, 138f / 285f, Color(0xFFFFC76B)),
    Triple(228f / 1100f, 197f / 285f, Color(0xFFFF9C8A)),
    Triple(355f / 1100f, 235f / 285f, Color(0xFFFFF0D8)),
    Triple(518f / 1100f, 250f / 285f, Color(0xFFA9D4F5)),
    Triple(690f / 1100f, 236f / 285f, Color(0xFFFFC76B)),
    Triple(860f / 1100f, 196f / 285f, Color(0xFFFFF0D8)),
    Triple(1017f / 1100f, 125f / 285f, Color(0xFFA9D4F5)),
)

/** One picture of the nest: the whole of it for the back layer, only its front for the front layer. */
@Composable
internal fun SceneScope.NestLayer(
    @DrawableRes drawable: Int,
    top: Float,
    height: Float,
    left: Float = NEST_X,
    width: Float = NEST_WIDTH,
) {
    Image(
        painter = painterResource(drawable),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier
            .offset(x = unit * left, y = unit * top)
            .size(unit * width, unit * height),
    )
}

/** The patch of moss on the ground beside the nest: the choice made for it. */
@Composable
private fun SceneScope.MossPicture(choice: Int) {
    val picture = Mosses.getOrNull(choice) ?: return
    Image(
        painter = painterResource(picture),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier
            .offset(x = unit * MOSS_X, y = unit * (MOSS_BOTTOM - MOSS_WIDTH * MOSS_ASPECT))
            .size(unit * MOSS_WIDTH, unit * MOSS_WIDTH * MOSS_ASPECT),
    )
}

private val Mosses = intArrayOf(R.drawable.nest_moss_0, R.drawable.nest_moss_1)

// Each moss picture is 400 by 200, the moss standing on its bottom edge.
private const val MOSS_ASPECT = 200f / 400f
private const val MOSS_WIDTH = 36f
private const val MOSS_X = -9.3f
private const val MOSS_BOTTOM = 199f

/** The flower pot beside the nest: the choice made for it, standing on the ground. */
@Composable
private fun SceneScope.PotPicture(choice: Int) {
    val picture = Pots.getOrNull(choice) ?: return
    Image(
        painter = painterResource(picture),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier
            .offset(x = unit * POT_X, y = unit * (POT_BOTTOM - POT_HEIGHT))
            .size(unit * POT_HEIGHT * POT_ASPECT, unit * POT_HEIGHT),
    )
}

private val Pots = intArrayOf(
    R.drawable.nest_pot_0, R.drawable.nest_pot_1, R.drawable.nest_pot_2, R.drawable.nest_pot_3, R.drawable.nest_pot_4, R.drawable.nest_pot_5,
)

// Each pot picture is 320 by 500, the pot standing on its bottom edge.
private const val POT_ASPECT = 320f / 500f
private const val POT_HEIGHT = 50f
private const val POT_X = 166f
private const val POT_BOTTOM = 192f

/** The nest's pictures, and where in them the bird's feet land (a share of the picture's height). */
internal class NestArt(
    @DrawableRes val back: Int,
    @DrawableRes val front: Int,
    /** The picture's height for each unit of its width. */
    val heightPerWidth: Float,
    val feet: Float,
    /**
     * Where the owlet's feet land (a share of the picture's height): a little below the top edge of the
     * front rim where the owlet sits, so the rim covers its feet and it is down in the nest.
     */
    val nestlingFeet: Float,
)

internal fun NestStyle.art() = when (this) {
    NestStyle.BRAIDED -> NestArt(R.drawable.nest_braided_back, R.drawable.nest_braided_front, 701f / 920f, 0.64f, 0.5f)
    NestStyle.TWIGS -> NestArt(R.drawable.nest_twigs_back, R.drawable.nest_twigs_front, 577f / 908f, 0.46f, 0.45f)
    NestStyle.STRAW -> NestArt(R.drawable.nest_straw_back, R.drawable.nest_straw_front, 568f / 864f, 0.60f, 0.49f)
    NestStyle.ROPE -> NestArt(R.drawable.nest_rope_back, R.drawable.nest_rope_front, 639f / 934f, 0.55f, 0.6f)
}

/** The whole nest of [this] style, to show it small, for choosing. */
@DrawableRes
fun NestStyle.pictureRes(): Int = art().back

internal const val NEST_WIDTH = 152f
internal const val NEST_X = 24f
internal const val GROUND_LINE = 172f
private const val BIRD_X = 40f
private const val BIRD_SCALE = 0.95f

/** The owlet in the nest: how tall it is and where its middle is on the board. */
private const val NESTLING_HEIGHT = 42f
private const val NESTLING_CENTRE = 130f

/** The bird's feet are this far down its box. */
private const val BIRD_FEET = 0.945f

/** Triangular flags on a string, in three colors. */
private fun DrawScope.drawBunting(a: Color, b: Color, c: Color, string: Color) {
    val from = Offset(20f, 30f)
    val to = Offset(180f, 28f)
    val sag = 20f
    val control = Offset((from.x + to.x) / 2f, (from.y + to.y) / 2f + 2f * sag)
    val path = Path().apply {
        moveTo(from.x, from.y)
        quadraticTo(control.x, control.y, to.x, to.y)
    }
    drawPath(path, string, style = Stroke(1.2f, cap = StrokeCap.Round))
    val colors = listOf(a, b, c)
    for (i in 0..7) {
        val t = (i + 0.5f) / 8f
        val u = 1f - t
        val x = u * u * from.x + 2f * u * t * control.x + t * t * to.x
        val y = u * u * from.y + 2f * u * t * control.y + t * t * to.y
        val flag = Path().apply {
            moveTo(x - 6f, y)
            lineTo(x + 6f, y)
            lineTo(x, y + 14f)
            close()
        }
        drawPath(flag, colors[i % colors.size])
    }
}
