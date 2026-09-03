package be.wolf.metalfinds

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import be.wolf.metalfinds.data.ImageCropPolicy
import be.wolf.metalfinds.data.NormalizedCropRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class ImportedReviewRotationTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun importedReviewDraftAndApplySurviveRecreation() {
        val applyCount = AtomicInteger(0)
        var latestDraft: CropEditorDraftSnapshot? = null
        var lastAppliedCrop: NormalizedCropRect? = null
        var lastAppliedGps: CapturePreviewGps? = null
        var currentUri: String? = null
        val firstUri = resourceUri(rule.activity, R.mipmap.ic_launcher)
        val secondUri = resourceUri(rule.activity, R.mipmap.ic_launcher_round)

        rule.setContent {
            ImportedReviewTestHost(
                queue = listOf(firstUri, secondUri),
                onDraftChanged = { latestDraft = it },
                onApply = { crop, gps, activeUri ->
                    applyCount.incrementAndGet()
                    lastAppliedCrop = crop
                    lastAppliedGps = gps
                    currentUri = activeUri
                }
            )
        }

        rule.onNodeWithTag("cropEditorViewport").fetchSemanticsNode()
        rule.onNodeWithTag("importedReviewControls").fetchSemanticsNode()
        rule.onNodeWithTag("importedReviewMap").fetchSemanticsNode()
        rule.onAllNodesWithTag("importedReviewSetLocationButton").assertCountEquals(0)

        val viewportBounds = rule.onNodeWithTag("cropEditorViewport").fetchSemanticsNode().boundsInRoot
        val controlsBounds = rule.onNodeWithTag("importedReviewControls").fetchSemanticsNode().boundsInRoot
        val mapBounds = rule.onNodeWithTag("importedReviewMap").fetchSemanticsNode().boundsInRoot
        assertTrue(viewportBounds.top < controlsBounds.top)
        assertTrue(controlsBounds.top < mapBounds.top)

        rule.onNodeWithContentDescription(rule.activity.getString(R.string.action_crop)).performClick()
        rule.onNodeWithText("1:1").performClick()
        rule.onNodeWithTag("cropEditorViewport").performTouchInput {
            down(center)
            moveTo(Offset(center.x * 0.4f, center.y))
            up()
        }
        rule.onNodeWithContentDescription(rule.activity.getString(R.string.action_rotate_90)).performClick()

        val latLonQuery = "51.0000, 4.0000"
        rule.onNodeWithTag("importedReviewSearchField").performTextInput(latLonQuery)
        rule.onNodeWithText(rule.activity.getString(R.string.action_find)).performClick()
        rule.waitForIdle()

        rule.onNodeWithTag("importedReviewSearchField").performTextClearance()
        rule.onNodeWithTag("importedReviewSearchField").performTextInput("draft query")
        rule.waitForIdle()

        val draftBeforeRecreate = latestDraft
        assertNotNull(draftBeforeRecreate)
        assertEquals(1, draftBeforeRecreate!!.quarterTurns)
        assertNotNull(draftBeforeRecreate!!.manualGps)
        assertEquals("draft query", draftBeforeRecreate!!.locationSearchQuery)
        assertFalseIdentity(draftBeforeRecreate!!.crop)

        rule.activityRule.scenario.recreate()
        rule.waitForIdle()

        assertEquals(0, applyCount.get())
        rule.onNodeWithTag("importedReviewSearchField").assertTextContains("draft query")

        val draftAfterRecreate = latestDraft
        assertNotNull(draftAfterRecreate)
        assertNormalizedCropEquals(draftBeforeRecreate.crop, draftAfterRecreate!!.crop)
        assertEquals(1, draftAfterRecreate.quarterTurns)
        assertEquals(draftBeforeRecreate.manualGps!!.latitude, draftAfterRecreate.manualGps!!.latitude, 0.0001)
        assertEquals(draftBeforeRecreate.manualGps!!.longitude, draftAfterRecreate.manualGps!!.longitude, 0.0001)
        assertEquals("draft query", draftAfterRecreate.locationSearchQuery)

        rule.onNodeWithText(rule.activity.getString(R.string.action_apply)).performClick()
        rule.waitForIdle()

        assertEquals(1, applyCount.get())
        assertNotNull(lastAppliedCrop)
        assertNormalizedCropEquals(draftAfterRecreate.crop, lastAppliedCrop!!)
        assertNotNull(lastAppliedGps)
        assertEquals(draftAfterRecreate.manualGps!!.latitude, lastAppliedGps!!.latitude, 0.0001)
        assertEquals(draftAfterRecreate.manualGps!!.longitude, lastAppliedGps!!.longitude, 0.0001)
        assertEquals(firstUri, currentUri)
        rule.runOnIdle {
            rule.onNodeWithTag("cropEditorViewport").fetchSemanticsNode()
        }
    }

    @Test
    fun landscapeImportedReviewKeepsSideBySideLayout() {
        rule.setContent {
            ImportedReviewTestHost(
                queue = listOf(resourceUri(rule.activity, R.mipmap.ic_launcher)),
                hostWidth = 780.dp,
                hostHeight = 360.dp
            )
        }

        val viewportBounds = rule.onNodeWithTag("cropEditorViewport").fetchSemanticsNode().boundsInRoot
        val controlsBounds = rule.onNodeWithTag("importedReviewControls").fetchSemanticsNode().boundsInRoot
        val mapBounds = rule.onNodeWithTag("importedReviewMap").fetchSemanticsNode().boundsInRoot
        assertTrue(controlsBounds.left < viewportBounds.left)
        assertTrue(mapBounds.left < viewportBounds.left)
    }

    @Test
    fun landscapeImportedReviewWithoutExifKeepsSetLocationReachable() {
        rule.setContent {
            ImportedReviewTestHost(
                queue = listOf(resourceUri(rule.activity, R.mipmap.ic_launcher)),
                automaticGps = null,
                hostWidth = 780.dp,
                hostHeight = 360.dp
            )
        }

        rule.onAllNodesWithTag("importedReviewMap").assertCountEquals(0)
        rule.onNodeWithTag("importedReviewSetLocationButton").assertIsDisplayed()
        val viewportBounds = rule.onNodeWithTag("cropEditorViewport").fetchSemanticsNode().boundsInRoot
        val controlsBounds = rule.onNodeWithTag("importedReviewControls").fetchSemanticsNode().boundsInRoot
        val setLocationBounds = rule.onNodeWithTag("importedReviewSetLocationButton").fetchSemanticsNode().boundsInRoot
        assertTrue(controlsBounds.left < viewportBounds.left)
        assertTrue(setLocationBounds.right <= viewportBounds.left)
    }


    @Test
    fun importedReviewWithoutExifLocationRequiresManualMapSelectionBeforeApply() {
        rule.setContent {
            ImportedReviewTestHost(
                queue = listOf(resourceUri(rule.activity, R.mipmap.ic_launcher)),
                automaticGps = null
            )
        }

        rule.onNodeWithTag("importedReviewMissingLocationWarning").assertIsDisplayed()
        rule.onNodeWithTag("importedReviewApplyButton").assertIsNotEnabled()
        rule.onAllNodesWithTag("importedReviewMap").assertCountEquals(0)
        rule.onNodeWithTag("importedReviewSetLocationButton").assertIsDisplayed()

        rule.onNodeWithTag("importedReviewSetLocationButton").performClick()
        rule.onNodeWithTag("importedReviewLocationPicker").assertIsDisplayed()
        rule.onNodeWithTag("importedReviewLocationPickerMap").assertIsDisplayed()
        val pickerBounds = rule.onNodeWithTag("importedReviewLocationPicker").fetchSemanticsNode().boundsInRoot
        val pickerMapBounds = rule.onNodeWithTag("importedReviewLocationPickerMap").fetchSemanticsNode().boundsInRoot
        assertTrue(pickerMapBounds.top >= pickerBounds.top)
        assertTrue(pickerMapBounds.bottom <= pickerBounds.bottom)
        rule.onNodeWithTag("importedReviewLocationPickerSearchField").performTextInput("51.0000, 4.0000")
        rule.onNodeWithTag("importedReviewLocationPickerFindButton").performClick()
        rule.waitForIdle()

        rule.onNodeWithText(rule.activity.getString(R.string.action_done)).performClick()
        rule.waitForIdle()

        rule.onAllNodesWithTag("importedReviewLocationPicker").assertCountEquals(0)
        rule.onNodeWithTag("importedReviewSelectedLocation").assertIsDisplayed()
        rule.onNodeWithTag("importedReviewApplyButton").assertIsEnabled()
    }

    @Test
    fun additionalPhotoFlowWithoutGpsKeepsApplyEnabled() {
        rule.setContent {
            ImportedReviewTestHost(
                queue = listOf(resourceUri(rule.activity, R.mipmap.ic_launcher)),
                automaticGps = null,
                requireLocationSelectionWhenMissingGps = false,
                showMap = false,
                enableLocationSearch = false
            )
        }

        rule.onNodeWithTag("importedReviewApplyButton").assertIsEnabled()
    }

    @Test
    fun importedReviewCancelAdvancesQueueAfterRecreation() {
        val cancelCount = AtomicInteger(0)
        var canceledUri: String? = null
        var activeUriAfterCancel: String? = null
        val firstUri = resourceUri(rule.activity, R.mipmap.ic_launcher)
        val secondUri = resourceUri(rule.activity, R.mipmap.ic_launcher_round)

        rule.setContent {
            ImportedReviewTestHost(
                queue = listOf(firstUri, secondUri),
                onCancel = { activeUri ->
                    cancelCount.incrementAndGet()
                    canceledUri = activeUri
                },
                onActiveUriChanged = { activeUriAfterCancel = it }
            )
        }

        rule.onNodeWithTag("cropEditorViewport").fetchSemanticsNode()
        rule.activityRule.scenario.recreate()
        rule.waitForIdle()

        rule.onNodeWithContentDescription(rule.activity.getString(R.string.action_back)).performClick()
        rule.waitForIdle()

        assertEquals(1, cancelCount.get())
        assertEquals(firstUri, canceledUri)
        assertEquals(secondUri, activeUriAfterCancel)
        rule.runOnIdle {
            val viewport = rule.onNodeWithTag("cropEditorViewport").fetchSemanticsNode().boundsInRoot
            assertTrue(viewport != Rect.Zero)
        }
    }

    private fun assertNormalizedCropEquals(expected: NormalizedCropRect, actual: NormalizedCropRect, epsilon: Float = 0.01f) {
        assertEquals(expected.left, actual.left, epsilon)
        assertEquals(expected.top, actual.top, epsilon)
        assertEquals(expected.width, actual.width, epsilon)
        assertEquals(expected.height, actual.height, epsilon)
    }

    private fun assertFalseIdentity(crop: NormalizedCropRect) {
        assertTrue(!ImageCropPolicy.isIdentity(crop))
    }
}

@Composable
private fun ImportedReviewTestHost(
    queue: List<String>,
    hostWidth: Dp = 360.dp,
    hostHeight: Dp = 780.dp,
    automaticGps: CapturePreviewGps? = CapturePreviewGps(50.5, 4.5, null),
    requireLocationSelectionWhenMissingGps: Boolean = true,
    showMap: Boolean = true,
    enableLocationSearch: Boolean = true,
    onDraftChanged: (CropEditorDraftSnapshot) -> Unit = {},
    onApply: (NormalizedCropRect, CapturePreviewGps?, String) -> Unit = { _, _, _ -> },
    onCancel: (String) -> Unit = {},
    onActiveUriChanged: (String?) -> Unit = {}
) {
    MaterialTheme {
        Box(modifier = Modifier.size(width = hostWidth, height = hostHeight)) {
            var currentUri by rememberSaveable { mutableStateOf(queue.firstOrNull()) }
            var remainingUris by rememberSaveable { mutableStateOf(queue.drop(1)) }
            var cropEditorSession by remember { mutableStateOf<CropEditorSession?>(null) }
            LaunchedEffect(currentUri) {
                onActiveUriChanged(currentUri)
            }

            LaunchedEffect(currentUri, remainingUris) {
                val activeUri = currentUri ?: return@LaunchedEffect
                if (cropEditorSession?.sourceUri == activeUri) return@LaunchedEffect
                cropEditorSession = CropEditorSession(
                    sourceUri = activeUri,
                    gpsLatitude = automaticGps?.latitude,
                    gpsLongitude = automaticGps?.longitude,
                    gpsAccuracyMeters = automaticGps?.accuracyMeters,
                    initialTimestampMillis = 1_710_000_000_000,
                    allowTimestampEditing = true,
                    showMap = showMap,
                    enableLocationSearch = enableLocationSearch,
                    requireLocationSelectionWhenMissingGps = requireLocationSelectionWhenMissingGps,
                    onCancel = {
                        onCancel(activeUri)
                        currentUri = remainingUris.firstOrNull()
                        remainingUris = remainingUris.drop(1)
                    },
                    onApply = { cropResult, gps, _ ->
                        onApply(cropResult.normalizedCrop ?: ImageCropPolicy.normalized(0f, 0f, 1f, 1f), gps, activeUri)
                        currentUri = remainingUris.firstOrNull()
                        remainingUris = remainingUris.drop(1)
                    }
                )
            }

            cropEditorSession?.let { session ->
                CropEditorScreen(
                    session = session,
                    onApply = { crop, quarterTurns, selectedGps, selectedTimestampMillis ->
                        session.onApply(
                            CropResultSnapshot(
                                imageUri = session.sourceUri,
                                normalizedCrop = crop,
                                rotationDegrees = quarterTurns * 90
                            ),
                            selectedGps,
                            selectedTimestampMillis
                        )
                    },
                    onCancel = {
                        cropEditorSession = null
                        session.onCancel()
                    },
                    onDraftChanged = onDraftChanged
                )
            }
        }
    }
}

private fun resourceUri(context: Context, resId: Int): String =
    "android.resource://${context.packageName}/$resId"
