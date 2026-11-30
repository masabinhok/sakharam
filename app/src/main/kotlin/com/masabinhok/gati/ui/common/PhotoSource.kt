package com.masabinhok.gati.ui.common

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.RowDivider
import com.masabinhok.gati.core.designsystem.component.RowGroup
import java.io.File

/**
 * Opens the camera or the photo picker and hands back the chosen image URIs.
 *
 * - Gallery: Android's system photo picker. It needs NO storage permission.
 * - Camera: the phone's own camera app (Samsung's camera is excellent), which
 *   writes into a temporary file we provide. It needs NO camera permission either.
 */
@Stable
class PhotoSource internal constructor(
    private val openGallery: () -> Unit,
    private val openCamera: () -> Unit,
) {
    var showChooser by mutableStateOf(false)
    fun pickFromGallery() { showChooser = false; openGallery() }
    fun takePhoto() { showChooser = false; openCamera() }
}

@Composable
fun rememberPhotoSource(multiple: Boolean = true, onPicked: (List<Uri>) -> Unit): PhotoSource {
    val context = LocalContext.current
    // Saved so it survives the activity being recreated while the camera is open.
    var pendingCameraUri by rememberSaveable { mutableStateOf<String?>(null) }

    val galleryMulti = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        if (uris.isNotEmpty()) onPicked(uris)
    }
    val gallerySingle = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPicked(listOf(uri))
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (saved && uri != null) onPicked(listOf(uri.toUri()))
    }

    return remember {
        PhotoSource(
            openGallery = {
                val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                if (multiple) galleryMulti.launch(request) else gallerySingle.launch(request)
            },
            openCamera = {
                val uri = newCameraUri(context)
                pendingCameraUri = uri.toString()
                camera.launch(uri)
            },
        )
    }
}

private fun newCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File(dir, "capture-${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
}

/** "Take photo / Choose from gallery" bottom sheet. Show it when [PhotoSource.showChooser] is true. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoSourceSheet(source: PhotoSource) {
    if (!source.showChooser) return
    ModalBottomSheet(onDismissRequest = { source.showChooser = false }) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp).navigationBarsPadding()) {
            RowGroup {
                ListRow(
                    title = stringResource(R.string.photo_take),
                    icon = Icons.Rounded.PhotoCamera,
                    onClick = source::takePhoto,
                    trailing = null,
                )
                RowDivider()
                ListRow(
                    title = stringResource(R.string.photo_choose),
                    icon = Icons.Rounded.PhotoLibrary,
                    onClick = source::pickFromGallery,
                    trailing = null,
                )
            }
        }
    }
}
