package be.wolf.metalfinds.data

/**
 * UX constraints for destructive delete actions on detail pages.
 */
object DeleteButtonUxPolicy {
    const val DETAIL_MIN_HEIGHT_DP: Int = 56
    const val DETAIL_MAX_WIDTH_FRACTION: Float = 0.75f

    fun isDetailWidthFractionAllowed(widthFraction: Float): Boolean =
        widthFraction in 0.40f..DETAIL_MAX_WIDTH_FRACTION

    fun isDetailHeightAllowed(heightDp: Int): Boolean =
        heightDp >= DETAIL_MIN_HEIGHT_DP
}
