package be.wolf.metalfinds

import org.junit.Test

class FindDetailZoneMapDialogPolicyTest {

    @Test
    fun `find detail zone map exposes tracking data visibility without recording control`() {
        org.junit.Assert.assertFalse(FindDetailZoneMapDialogPolicy.showTrackingRecordingControl)
        org.junit.Assert.assertTrue(FindDetailZoneMapDialogPolicy.showTrackingDataVisibilityControl)
    }
}
