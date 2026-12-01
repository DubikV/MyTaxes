package com.gmail.vanyadubik.homeassistant.featurecameras.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints

/** What the turn button of the full screen cycles through: as it is, a quarter turn clockwise, a quarter turn back. */
const val TURN_NONE = 0
const val TURN_CLOCKWISE = 90
const val TURN_COUNTERCLOCKWISE = 270

/** The next turn after [degrees], going round the three. */
fun nextTurn(degrees: Int): Int = when (degrees) {
    TURN_NONE -> TURN_CLOCKWISE
    TURN_CLOCKWISE -> TURN_COUNTERCLOCKWISE
    else -> TURN_NONE
}

/**
 * Turns what is inside by [degrees] (a quarter turn) while the space it is in stays as it is: the content is laid out
 * as if the screen were on its side, with the width and the height swapped, and then turned to fill the space.
 * It lets the app keep its orientation and still show a video in landscape. The space must have a size.
 */
fun Modifier.turned(degrees: Int): Modifier = if (degrees == TURN_NONE) this else layout { measurable, constraints ->
    val width = constraints.maxWidth
    val height = constraints.maxHeight
    val placeable = measurable.measure(Constraints.fixed(height, width))
    layout(width, height) {
        // turned around its middle, which is put on the middle of the space
        placeable.placeWithLayer((width - placeable.width) / 2, (height - placeable.height) / 2) {
            rotationZ = degrees.toFloat()
        }
    }
}
