package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupExportFailurePolicyTest {

    @Test
    fun `classify returns missing asset for expected export error`() {
        val error = IllegalStateException("Missing backup asset for content://media/external/images/1")

        assertEquals(BackupExportFailurePolicy.Reason.MISSING_ASSET, BackupExportFailurePolicy.classify(error))
    }

    @Test
    fun `classify ignores other failures`() {
        assertEquals(BackupExportFailurePolicy.Reason.OTHER, BackupExportFailurePolicy.classify(null))
        assertEquals(
            BackupExportFailurePolicy.Reason.OTHER,
            BackupExportFailurePolicy.classify(IllegalStateException("Export failed for another reason"))
        )
    }
}
