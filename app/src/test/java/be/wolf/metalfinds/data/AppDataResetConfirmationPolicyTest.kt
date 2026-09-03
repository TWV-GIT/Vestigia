package be.wolf.metalfinds.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDataResetConfirmationPolicyTest {

    @Test
    fun `typed confirmation requires exact delete keyword`() {
        assertTrue(AppDataResetConfirmationPolicy.isTypedConfirmationValid("DELETE"))
        assertFalse(AppDataResetConfirmationPolicy.isTypedConfirmationValid("delete"))
        assertFalse(AppDataResetConfirmationPolicy.isTypedConfirmationValid(" DELETE NOW "))
    }

    @Test
    fun `destructive action only enables after all safeguards`() {
        assertFalse(
            AppDataResetConfirmationPolicy.isDestructiveActionEnabled(
                acknowledgeIrreversibleDelete = false,
                typedConfirmation = "DELETE",
                isRunning = false
            )
        )
        assertFalse(
            AppDataResetConfirmationPolicy.isDestructiveActionEnabled(
                acknowledgeIrreversibleDelete = true,
                typedConfirmation = "DELETE",
                isRunning = true
            )
        )
        assertTrue(
            AppDataResetConfirmationPolicy.isDestructiveActionEnabled(
                acknowledgeIrreversibleDelete = true,
                typedConfirmation = "DELETE",
                isRunning = false
            )
        )
    }
}
