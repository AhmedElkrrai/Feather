package com.elkrrai.feather.ui

import androidx.compose.runtime.compositionLocalOf

/**
 * True on a tablet, where the menu stays on screen beside the screens: there the buttons that open
 * and close the menu are left out.
 */
val LocalPermanentMenu = compositionLocalOf { false }
