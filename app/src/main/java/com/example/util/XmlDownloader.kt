package com.example.util

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.repository.MajedifyRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File

object XmlDownloader {

  suspend fun saveXmlContentToDevice(
    context: Context,
    xmlContent: String,
    preferredFileName: String,
    onProgress: (Int) -> Unit,
  ): Result<String> = withContext(Dispatchers.IO) {
    val safeName = sanitizeXmlFileName(preferredFileName)
    runCatching {
      onProgress(35)
      val bytes = xmlContent.toByteArray(Charsets.UTF_8)
      require(bytes.isNotEmpty()) { "XML content is empty." }

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
          put(MediaStore.Downloads.DISPLAY_NAME, safeName)
          put(MediaStore.Downloads.MIME_TYPE, "application/xml")
          put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Majedify")
          put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
          ?: throw IllegalStateException("Could not create XML file in Downloads.")
        resolver.openOutputStream(itemUri)?.use { out ->
          out.write(bytes)
          out.flush()
        } ?: throw IllegalStateException("Could not write XML file to Downloads.")
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(itemUri, values, null, null)
      } else {
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Majedify")
        if (!dir.exists()) dir.mkdirs()
        File(dir, safeName).writeBytes(bytes)
      }
      onProgress(100)
      safeName
    }
  }

  suspend fun downloadXmlToDevice(
    context: Context,
    okHttpClient: OkHttpClient,
    url: String,
    preferredFileName: String,
    onProgress: (Int) -> Unit,
  ): Result<String> = withContext(Dispatchers.IO) {
    val cleanUrl = url.trim()
    if (!MajedifyRepository.isValidHttpsUrl(cleanUrl)) {
      return@withContext Result.failure(IllegalStateException("XML download link is unavailable or invalid."))
    }

    val safeName = sanitizeXmlFileName(preferredFileName)

    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val request = Request.Builder().url(cleanUrl).get().build()
        okHttpClient.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            throw IllegalStateException("Server returned HTTP ${response.code} for XML file.")
          }
          val body = response.body ?: throw IllegalStateException("XML response body is empty.")
          val contentLength = body.contentLength()
          val outputStream = ByteArrayOutputStream()
          body.byteStream().use { input ->
            val buffer = ByteArray(8192)
            var totalRead = 0L
            while (true) {
              val read = input.read(buffer)
              if (read == -1) break
              outputStream.write(buffer, 0, read)
              totalRead += read
              if (contentLength > 0L) {
                onProgress(((totalRead * 100L) / contentLength).toInt().coerceIn(5, 95))
              }
            }
          }
          val bytes = outputStream.toByteArray()
          if (bytes.isEmpty()) {
            throw IllegalStateException("Downloaded XML file is empty.")
          }

          val resolver = context.contentResolver
          val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, safeName)
            put(MediaStore.Downloads.MIME_TYPE, "application/xml")
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Majedify")
            put(MediaStore.Downloads.IS_PENDING, 1)
          }
          val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Could not create XML file in Downloads.")
          resolver.openOutputStream(itemUri)?.use { out ->
            out.write(bytes)
            out.flush()
          } ?: throw IllegalStateException("Could not write XML file to Downloads.")
          values.clear()
          values.put(MediaStore.Downloads.IS_PENDING, 0)
          resolver.update(itemUri, values, null, null)
          onProgress(100)
          safeName
        }
      } else {
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(Uri.parse(cleanUrl))
          .setTitle(safeName)
          .setDescription("Downloading Alight Motion XML preset")
          .setMimeType("application/xml")
          .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
          .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "Majedify/$safeName")
        manager.enqueue(request)
        onProgress(100)
        safeName
      }
    }
  }

  fun openExternalLink(context: Context, url: String): Result<Unit> {
    val cleanUrl = url.trim()
    if (!MajedifyRepository.isValidHttpsUrl(cleanUrl)) {
      return Result.failure(IllegalStateException("Link is unavailable or invalid."))
    }
    return try {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      Result.success(Unit)
    } catch (_: ActivityNotFoundException) {
      Result.failure(IllegalStateException("No app available to open this link."))
    } catch (e: Exception) {
      Result.failure(IllegalStateException(e.message ?: "Unable to open link."))
    }
  }

  fun shareProject(context: Context, title: String, alightMotionUrl: String, xmlUrl: String) {
    val text = buildString {
      append("Majedify — XML PRESET HUB\n")
      append(title)
      if (alightMotionUrl.isNotBlank()) {
        append("\n\nAlight Motion: $alightMotionUrl")
      }
      if (xmlUrl.isNotBlank()) {
        append("\nXML File: $xmlUrl")
      }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, title))
  }

  fun sanitizeXmlFileName(raw: String): String {
    val base = raw.trim().ifBlank { "majedify_preset.xml" }
      .replace(Regex("[^a-zA-Z0-9._-]"), "_")
    return if (base.lowercase().endsWith(".xml")) base else "$base.xml"
  }

  fun isDirectPlayableVideoUrl(url: String): Boolean {
    val lower = url.trim().lowercase()
    if (!lower.startsWith("https://")) return false
    val path = lower.substringBefore('?')
    return path.endsWith(".mp4") || path.endsWith(".webm") || path.endsWith(".mov") || path.endsWith(".m3u8")
  }
}
