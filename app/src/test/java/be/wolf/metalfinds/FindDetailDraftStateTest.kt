package be.wolf.metalfinds

import androidx.lifecycle.SavedStateHandle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FindDetailDraftStateTest {
    @Test
    fun `stored draft can be consumed once`() {
        val handle = SavedStateHandle()
        val draft = FindDetailDraft(
            tagsCsv = "roman,coin",
            notes = "needs cleanup",
            groupName = "silver",
            status = "draft"
        )

        handle.storeFindDetailDraft(draft)

        assertEquals(draft, handle.consumeFindDetailDraft())
        assertNull(handle.consumeFindDetailDraft())
    }

    @Test
    fun `consumed draft defaults blank status to draft`() {
        val handle = SavedStateHandle(
            mapOf(
                "find_detail_draft_tags" to "tag-1",
                "find_detail_draft_notes" to "",
                "find_detail_draft_group" to "group-1",
                "find_detail_draft_status" to ""
            )
        )

        assertEquals(
            FindDetailDraft(
                tagsCsv = "tag-1",
                notes = "",
                groupName = "group-1",
                status = "draft"
            ),
            handle.consumeFindDetailDraft()
        )
    }
}
