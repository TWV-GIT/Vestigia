package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraCaptureResultPolicyTest {

    @Test
    fun `resolvedPhotoUri returns null when capture is unsuccessful`() {
        assertNull(CameraCaptureResultPolicy.resolvedPhotoUri(success = false, pendingPhotoUri = "content://temp/photo.jpg"))
    }

    @Test
    fun `resolvedPhotoUri returns null for null blank or invalid uri strings`() {
        assertNull(CameraCaptureResultPolicy.resolvedPhotoUri(success = true, pendingPhotoUri = null))
        assertNull(CameraCaptureResultPolicy.resolvedPhotoUri(success = true, pendingPhotoUri = "   "))
        assertNull(CameraCaptureResultPolicy.resolvedPhotoUri(success = true, pendingPhotoUri = "not-a-uri"))
    }

    @Test
    fun `resolvedPhotoUri keeps valid uri`() {
        val valid = "content://be.wolf.metalfinds.fileprovider/cache/find_1.jpg"

        assertEquals(valid, CameraCaptureResultPolicy.resolvedPhotoUri(success = true, pendingPhotoUri = valid))
    }
}
