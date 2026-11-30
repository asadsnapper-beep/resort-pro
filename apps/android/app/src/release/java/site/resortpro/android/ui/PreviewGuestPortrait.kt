package site.resortpro.android.ui

import androidx.compose.runtime.Composable

/** The offline-only portrait prototype is absent from release builds. */
@Composable
internal fun PreviewGuestPortrait(
    @Suppress("UNUSED_PARAMETER") enabled: Boolean,
    @Suppress("UNUSED_PARAMETER") onPhotoChanged: (Boolean) -> Unit,
) = Unit
