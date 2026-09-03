package be.wolf.metalfinds.data

data class NormalizedCropRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
)

object ImageCropPolicy {
    fun normalized(
        left: Float,
        top: Float,
        width: Float,
        height: Float
    ): NormalizedCropRect {
        val safeLeft = left.coerceIn(0f, 0.95f)
        val safeTop = top.coerceIn(0f, 0.95f)
        val safeWidth = width.coerceIn(0.05f, 1f - safeLeft)
        val safeHeight = height.coerceIn(0.05f, 1f - safeTop)
        return NormalizedCropRect(
            left = safeLeft,
            top = safeTop,
            width = safeWidth,
            height = safeHeight
        )
    }

    fun isIdentity(crop: NormalizedCropRect): Boolean =
        crop.left <= 0f && crop.top <= 0f && crop.width >= 0.999f && crop.height >= 0.999f
}
