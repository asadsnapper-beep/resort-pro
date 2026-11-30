package site.resortpro.android

import java.nio.file.Files
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import site.resortpro.android.ui.PreviewPortraitViewModel

class PreviewPortraitViewModelTest {
    @Test fun replacingAndRemovingPhotosDeletesOnlyTheOldFiles() {
        val directory = Files.createTempDirectory("preview-portrait-test").toFile()
        val first = directory.resolve("first.jpg").apply { writeText("sample-one") }
        val second = directory.resolve("second.jpg").apply { writeText("sample-two") }
        val model = PreviewPortraitViewModel()
        try {
            assertTrue(model.replace(first.path))
            assertTrue(model.replace(second.path))
            assertFalse(first.exists())
            assertTrue(second.exists())
            assertEquals(second.path, model.photo.value)
            model.remove()
            assertFalse(second.exists())
            assertNull(model.photo.value)
        } finally {
            first.delete()
            second.delete()
            directory.delete()
        }
    }

    @Test fun invalidReplacementKeepsPreviousPhoto() {
        val directory = Files.createTempDirectory("preview-portrait-test").toFile()
        val good = directory.resolve("good.jpg").apply { writeText("sample") }
        val empty = directory.resolve("empty.jpg").apply { createNewFile() }
        val model = PreviewPortraitViewModel()
        try {
            assertTrue(model.replace(good.path))
            assertFalse(model.replace(empty.path))
            assertEquals(good.path, model.photo.value)
            assertTrue(good.exists())
            assertFalse(empty.exists())
        } finally {
            model.remove()
            empty.delete()
            directory.delete()
        }
    }
    @Test fun leavingTheScreenRemovesThePhoto() {
        val directory = Files.createTempDirectory("preview-portrait-test").toFile()
        val image = directory.resolve("photo.jpg").apply { writeText("sample") }
        val store = ViewModelStore()
        val model = ViewModelProvider(store, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = PreviewPortraitViewModel() as T
        })[PreviewPortraitViewModel::class.java]
        try {
            assertTrue(model.replace(image.path))
            store.clear()
            assertFalse(image.exists())
        } finally {
            store.clear()
            image.delete()
            directory.delete()
        }
    }

}
