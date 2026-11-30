package site.resortpro.android

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.resortpro.android.ui.PreviewGuestPortraitContent
import site.resortpro.android.ui.PreviewPortraitViewModel
import site.resortpro.android.ui.theme.ResortProTheme

@RunWith(AndroidJUnit4::class)
class PreviewGuestPortraitTest {
    @get:Rule val compose = createComposeRule()

    @Test fun syntheticPhotoIsShownAndRemoved() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File.createTempFile("portrait-ui-test-", ".png", context.cacheDir)
        val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        val model = PreviewPortraitViewModel()
        assertTrue(model.replace(file.absolutePath))
        try {
            compose.setContent {
                val path by model.photo.collectAsStateWithLifecycle()
                ResortProTheme {
                    PreviewGuestPortraitContent(
                        path = path, enabled = true, error = false,
                        onCamera = {}, onGallery = {}, onRemove = model::remove,
                    )
                }
            }
            compose.onNodeWithTag("previewGuestPhoto").assertIsDisplayed()
            compose.onNodeWithText(context.getString(R.string.preview_photo_remove)).performClick()
            compose.onNodeWithTag("previewGuestPhoto").assertDoesNotExist()
            assertFalse(file.exists())
        } finally {
            model.remove()
            file.delete()
        }
    }
}
