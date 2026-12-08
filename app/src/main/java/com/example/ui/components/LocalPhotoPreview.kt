package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun copyPickedPhotoToInternalStorage(context: Context, sourceUri: Uri): String? {
  return runCatching {
    val dir = File(context.filesDir, "photos").apply { mkdirs() }
    val destFile = File(dir, "photo_${UUID.randomUUID()}.jpg")
    context.contentResolver.openInputStream(sourceUri)?.use { input ->
      FileOutputStream(destFile).use { output -> input.copyTo(output) }
    } ?: return null
    destFile.absolutePath
  }.getOrNull()
}

@Composable
fun LocalPhotoPreview(
  photoPath: String?,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  if (photoPath.isNullOrBlank()) return

  val imageBitmap by
    produceState<ImageBitmap?>(initialValue = null, key1 = photoPath) {
      value =
        withContext(Dispatchers.IO) {
          runCatching {
            val file = File(photoPath)
            if (!file.exists()) return@withContext null
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            val bmp: Bitmap? = BitmapFactory.decodeFile(file.absolutePath, opts)
            bmp?.asImageBitmap()
          }.getOrNull()
        }
    }

  val loaded = imageBitmap
  if (loaded != null) {
    Image(
      bitmap = loaded,
      contentDescription = contentDescription,
      contentScale = ContentScale.Crop,
      modifier =
        modifier
          .fillMaxWidth()
          .height(170.dp)
          .clip(RoundedCornerShape(14.dp)),
    )
  } else {
    Box(
      modifier =
        modifier
          .fillMaxWidth()
          .height(90.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
          .padding(12.dp),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        Icons.Outlined.BrokenImage,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "Photo attachment unavailable",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.align(Alignment.BottomCenter),
      )
    }
  }
}
