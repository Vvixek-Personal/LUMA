package com.agon.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.agon.app.data.Photo
import com.agon.app.data.formatBytes
import com.agon.app.data.formatDuration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaDetailsSheet(
    photo: Photo,
    caption: String,
    onCaptionChange: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val date = if (photo.dateTaken > 0L) {
        SimpleDateFormat("MMMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(photo.dateTaken))
    } else {
        "Unknown"
    }
    var localCaption by remember(photo.key) { mutableStateOf(caption) }
    LaunchedEffect(caption, photo.key) { localCaption = caption }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Text("Details", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(16.dp))
            DetailRow("Name", photo.name.ifBlank { if (photo.isVideo) "Video" else "Photo" })
            DetailRow("Type", if (photo.isVideo) "Video" else "Photo")
            DetailRow("Album", photo.bucketName.ifBlank { "—" })
            DetailRow("Date", date)
            DetailRow("Size", photo.sizeBytes.formatBytes())
            if (photo.width > 0 && photo.height > 0) {
                DetailRow("Dimensions", "${photo.width} × ${photo.height}")
            }
            if (photo.isVideo && photo.durationMs > 0L) {
                DetailRow("Duration", photo.durationMs.formatDuration())
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = localCaption,
                onValueChange = {
                    localCaption = it
                    onCaptionChange(it)
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Caption") },
                placeholder = { Text("Add a note") },
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
