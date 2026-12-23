package vn.local.sleepspot.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable

/** Opens the system's picker for a sound file; got runs when one was picked. */
@Composable
internal fun rememberFile(got: (Uri) -> Unit): () -> Unit {
    val l = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { if (it != null) got(it) }
    return { l.launch(arrayOf("audio/*")) }
}
