package site.resortpro.android.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import site.resortpro.android.BuildConfig
import site.resortpro.android.R
import site.resortpro.android.core.media.copyIntoDocumentCache
import site.resortpro.android.core.media.newDocumentCaptureFile
import site.resortpro.android.ui.theme.ResortSpacing

private val PhotoSize = 96.dp
private val ButtonMinimum = 48.dp

/** A preview-only image reference. It is never added to ID documents or sent to any API. */
internal class PreviewPortraitViewModel : ViewModel() {
    private val current = MutableStateFlow<String?>(null)
    val photo = current.asStateFlow()

    fun replace(path: String): Boolean {
        val candidate = File(path)
        if (!candidate.isFile || candidate.length() <= 0) {
            candidate.delete()
            return false
        }
        val previous = current.value
        current.value = path
        if (previous != null && previous != path) File(previous).delete()
        return true
    }

    fun remove() {
        val previous = current.value
        current.value = null
        previous?.let { File(it).delete() }
    }

    override fun onCleared() {
        remove()
        super.onCleared()
    }
}

@Composable
internal fun PreviewGuestPortrait(enabled: Boolean, onPhotoChanged: (Boolean) -> Unit) {
    // The ordinary debug app has a real API. Never enable this control there.
    if (!BuildConfig.OFFLINE_UI_PREVIEW) return
    val model: PreviewPortraitViewModel = viewModel()
    val path by model.photo.collectAsStateWithLifecycle()
    LaunchedEffect(path) { onPhotoChanged(path != null) }
    val context = LocalContext.current
    var pendingFile by rememberSaveable { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf(false) }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val pending = pendingFile
        if (saved && pending != null) {
            if (decodeThumbnail(pending) == null) {
                File(pending).delete()
                error = true
            } else {
                error = !model.replace(pending)
                if (!error) onPhotoChanged(true)
            }
        } else {
            pending?.let { File(it).delete() }
        }
        pendingFile = null
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val file = context.copyIntoDocumentCache(uri)
            if (file == null) error = true
            else if (decodeThumbnail(file.absolutePath) == null) {
                file.delete()
                error = true
            } else {
                error = !model.replace(file.absolutePath)
                if (!error) onPhotoChanged(true)
            }
        }
    }

    PreviewGuestPortraitContent(
        path = path,
        enabled = enabled,
        error = error,
        onCamera = {
            error = false
            var file: File? = null
            try {
                file = context.newDocumentCaptureFile()
                pendingFile = file.absolutePath
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.documents", file)
                camera.launch(uri)
            } catch (_: Exception) {
                file?.delete()
                pendingFile = null
                error = true
            }
        },
        onGallery = {
            error = false
            try {
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            } catch (_: Exception) {
                error = true
            }
        },
        onRemove = { model.remove(); onPhotoChanged(false); error = false },
    )
}

@Composable
internal fun PreviewGuestPortraitContent(
    path: String?,
    enabled: Boolean,
    error: Boolean,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ResortSpacing.Space8)) {
        Text(stringResource(R.string.preview_guest_photo), style = MaterialTheme.typography.labelLarge)
        val photo = remember(path) { path?.let(::decodeThumbnail) }
        if (photo == null) {
            Text(stringResource(R.string.preview_photo_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Image(
                bitmap = photo,
                contentDescription = stringResource(R.string.preview_photo_description),
                modifier = Modifier.size(PhotoSize).testTag("previewGuestPhoto"),
                contentScale = ContentScale.Crop,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ResortSpacing.Space8)) {
            OutlinedButton(onClick = onCamera, enabled = enabled, modifier = Modifier.weight(1f).heightIn(min = ButtonMinimum)) {
                Text(stringResource(if (path == null) R.string.preview_photo_take else R.string.preview_photo_retake))
            }
            OutlinedButton(onClick = onGallery, enabled = enabled, modifier = Modifier.weight(1f).heightIn(min = ButtonMinimum)) {
                Text(stringResource(R.string.preview_photo_choose))
            }
        }
        if (path != null) OutlinedButton(
            onClick = onRemove,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = ButtonMinimum),
        ) { Text(stringResource(R.string.preview_photo_remove)) }
        if (error) Text(stringResource(R.string.preview_photo_error), color = MaterialTheme.colorScheme.error)
        Text(
            stringResource(R.string.preview_photo_temporary),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
