package be.wolf.metalfinds.data

object TrackingStatusPresentationPolicy {
    fun mapInlineStatusMessage(
        trackingActive: Boolean,
        serviceStatusMessage: String,
        outsideZonesMessage: String
    ): String? = serviceStatusMessage.takeIf {
        trackingActive && it.isNotBlank() && it == outsideZonesMessage
    }
}
