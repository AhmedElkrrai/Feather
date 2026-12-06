package com.elkrrai.feather.domain.nest

/**
 * Which of each kind of thing the owl wears or the nest holds: the number of the choice (the first
 * is 0), or [NONE]. An item only shows once it has been earned.
 */
data class NestOutfit(
    val scarf: Int = 0,
    val glasses: Int = 0,
    val hat: Int = 0,
    /** The flower pot beside the nest. */
    val pot: Int = 0,
    /** The patch of moss on the ground. */
    val moss: Int = 0,
    /** The lantern hanging at the left. */
    val lantern: Int = 0,
    /** The basket of acorns, the mushrooms, the wind chime and the books. */
    val basket: Int = 0,
    val mushrooms: Int = 0,
    val chime: Int = 0,
    val books: Int = 0,
    /** The bunting and the fairy lights hung along the top. */
    val bunting: Int = 0,
    val lights: Int = 0,
) {
    companion object {
        const val NONE = -1

        /** How many choices there are of each. */
        const val SCARVES = 6
        const val GLASSES = 2
        const val HATS = 4
        const val POTS = 6
        const val MOSSES = 2

        /** Two of each: the lantern, basket, mushrooms, chime and books. */
        const val PRIZE_CHOICES = 2

        /** The first of each is the original; three more follow. */
        const val BUNTINGS = 4
        const val LIGHTS = 4
    }
}
