package com.example.data.repository

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.R
import com.example.data.model.DefaultCategories
import com.example.data.model.DownloadEvent
import com.example.data.model.FavouriteDoc
import com.example.data.model.MAJEDIFY_ADMIN_EMAIL
import com.example.data.model.Project
import com.example.data.model.ProjectDraft
import com.example.data.model.ProjectXml
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.ByteArrayOutputStream
import java.net.URI
import java.util.concurrent.TimeUnit

data class PickedXmlFile(
  val fileName: String,
  val xmlContent: String,
  val sizeBytes: Long,
)

class MajedifyRepository(
  private val db: FirebaseFirestore,
  private val contentResolver: ContentResolver,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    db = FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id),
    ),
    contentResolver = context.applicationContext.contentResolver,
  )

  val okHttpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .build()

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Please sign in with Google first.")

  fun isCurrentUserAdmin(): Boolean {
    val user = auth.currentUser ?: return false
    return user.isEmailVerified && user.email.equals(MAJEDIFY_ADMIN_EMAIL, ignoreCase = true)
  }

  // ---------------- Public Real-Time Streams ----------------

  fun observePublishedProjects(): Flow<List<Project>> =
    db.collection("projects")
      .whereEqualTo("published", true)
      .snapshots()
      .map { snapshot ->
        snapshot.toObjects(Project::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (auth.currentUser != null) {
          handleFirestoreError(firestoreError ?: error, OperationType.LIST, "projects")
        }
        throw error
      }

  fun observeAllProjectsAdmin(): Flow<List<Project>> =
    db.collection("projects")
      .snapshots()
      .map { snapshot ->
        snapshot.toObjects(Project::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (isCurrentUserAdmin()) {
          handleFirestoreError(firestoreError ?: error, OperationType.LIST, "projects")
        }
        throw error
      }

  fun observeFavourites(userId: String): Flow<Set<String>> =
    db.collection("users").document(userId).collection("favourites")
      .snapshots()
      .map { snapshot ->
        snapshot.toObjects(FavouriteDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .mapNotNull { it.projectId.ifBlank { it.id }.takeIf(String::isNotBlank) }
          .toSet()
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (auth.currentUser?.uid == userId) {
          handleFirestoreError(firestoreError ?: error, OperationType.LIST, "users/$userId/favourites")
        }
        throw error
      }

  fun observeDownloadEventsAdmin(): Flow<List<DownloadEvent>> =
    db.collection("download_events")
      .snapshots()
      .map { snapshot ->
        snapshot.toObjects(DownloadEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (isCurrentUserAdmin()) {
          handleFirestoreError(firestoreError ?: error, OperationType.LIST, "download_events")
        }
        throw error
      }

  // ---------------- Viewer Mutations ----------------

  suspend fun setFavourite(userId: String, projectId: String, favourite: Boolean): Result<Unit> {
    val path = "users/$userId/favourites/$projectId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Account changed; please retry." }
      require(projectId.isNotBlank()) { "Project ID is required." }
      val ref = db.collection("users").document(uid).collection("favourites").document(projectId)
      if (favourite) {
        ref.set(
          mapOf(
            "projectId" to projectId,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        ref.delete().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun fetchEmbeddedXml(projectId: String): Result<ProjectXml?> {
    val path = "project_xmls/$projectId"
    return try {
      requireUserId()
      val snap = db.collection("project_xmls").document(projectId).get().await()
      if (!snap.exists()) {
        Result.success(null)
      } else {
        Result.success(snap.toObject(ProjectXml::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, path)
      Result.failure(e)
    }
  }

  suspend fun recordDownload(userId: String, project: Project, type: String): Result<Unit> {
    val projectPath = "projects/${project.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Account changed; please retry." }
      val safeType = if (type == "alight_motion") "alight_motion" else "xml"
      val batch = db.batch()
      batch.update(
        db.collection("projects").document(project.id),
        mapOf(
          "downloadCount" to FieldValue.increment(1L),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      val eventRef = db.collection("download_events").document()
      batch.set(
        eventRef,
        mapOf(
          "projectId" to project.id,
          "categorySlug" to project.categorySlug,
          "downloadType" to safeType,
          "userId" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, projectPath)
      Result.failure(e)
    }
  }

  // ---------------- Admin CRUD ----------------

  suspend fun saveProject(userId: String, draft: ProjectDraft): Result<String> {
    var path = "projects"
    return try {
      val uid = requireUserId()
      check(uid == userId && isCurrentUserAdmin()) {
        "Only the authorized admin ($MAJEDIFY_ADMIN_EMAIL) can save projects."
      }

      val title = draft.title.trim()
      require(title.length in 1..140) { "Project title must be 1 to 140 characters." }
      val desc = draft.description.trim()
      require(desc.length <= 2000) { "Description must be 2000 characters or less." }
      val categorySlug = draft.categorySlug.takeIf { it in DefaultCategories.validSlugs } ?: "other-effects"

      val thumbUrl = draft.thumbnailUrl.trim()
      val videoUrl = draft.previewVideoUrl.trim()
      val xmlUrl = draft.xmlFileUrl.trim()
      val amUrl = draft.alightMotionUrl.trim()
      listOf(
        "Thumbnail URL" to thumbUrl,
        "Preview video URL" to videoUrl,
        "XML file URL" to xmlUrl,
        "Alight Motion link" to amUrl,
      ).forEach { (label, value) ->
        if (value.isNotBlank() && !isValidHttpsUrl(value)) {
          throw IllegalArgumentException("$label must start with https://")
        }
      }

      val isCreate = draft.id.isNullOrBlank()
      val docRef = if (isCreate) {
        db.collection("projects").document()
      } else {
        db.collection("projects").document(draft.id)
      }
      path = docRef.path

      val hasEmbeddedXml = draft.hasEmbeddedXml || !draft.pendingXmlContent.isNullOrBlank()
      val commonFields = mutableMapOf<String, Any>(
        "title" to title,
        "description" to desc,
        "categorySlug" to categorySlug,
        "thumbnailUrl" to thumbUrl,
        "thumbnailBase64" to draft.thumbnailBase64,
        "previewVideoUrl" to videoUrl,
        "xmlFileUrl" to xmlUrl,
        "xmlFileName" to draft.xmlFileName.trim().take(180),
        "hasEmbeddedXml" to hasEmbeddedXml,
        "alightMotionUrl" to amUrl,
        "featured" to draft.featured,
        "trending" to draft.trending,
        "published" to draft.published,
        "updatedAt" to FieldValue.serverTimestamp(),
      )

      if (isCreate) {
        commonFields["downloadCount"] = 0L
        commonFields["authorUid"] = uid
        commonFields["createdAt"] = FieldValue.serverTimestamp()
        docRef.set(commonFields).await()
      } else {
        docRef.update(commonFields).await()
      }

      // Upload actual XML content into separated collection if admin picked a local .xml file
      val pendingXml = draft.pendingXmlContent
      if (!pendingXml.isNullOrBlank()) {
        val xmlBytes = pendingXml.toByteArray(Charsets.UTF_8).size.toLong()
        require(xmlBytes in 1L..750_000L && pendingXml.length <= 720_000) {
          "XML file is too large for direct upload (max 700 KB). Use an HTTPS link instead."
        }
        val fileName = draft.xmlFileName.trim().ifBlank { "majedify_preset.xml" }.take(180)
        db.collection("project_xmls").document(docRef.id).set(
          mapOf(
            "xmlContent" to pendingXml,
            "fileName" to fileName,
            "sizeBytes" to xmlBytes,
            "published" to draft.published,
            "authorUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else if (!isCreate && draft.hasEmbeddedXml) {
        // Keep embedded XML visibility synced with parent project's published flag
        runCatching {
          db.collection("project_xmls").document(docRef.id).update(
            mapOf(
              "published" to draft.published,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          ).await()
        }
      }

      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteProject(projectId: String): Result<Unit> {
    val path = "projects/$projectId"
    return try {
      requireUserId()
      check(isCurrentUserAdmin()) { "Only admin can delete projects." }
      val batch = db.batch()
      batch.delete(db.collection("projects").document(projectId))
      batch.delete(db.collection("project_xmls").document(projectId))
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // ---------------- Local File Reading & Compression ----------------

  suspend fun readXmlFromUri(uri: Uri): Result<PickedXmlFile> = withContext(Dispatchers.IO) {
    runCatching {
      val name = queryDisplayName(uri) ?: "majedify_preset.xml"
      val safeName = name.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(160)
      val lower = safeName.lowercase()
      val mime = contentResolver.getType(uri).orEmpty().lowercase()
      require(lower.endsWith(".xml") || mime.contains("xml")) {
        "Please select a valid .xml file."
      }
      val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: throw IllegalStateException("Could not read selected XML file.")
      require(bytes.isNotEmpty()) { "Selected XML file is empty." }
      require(bytes.size <= 700_000) {
        "XML file exceeds 700 KB direct upload limit. Paste a Google Drive/HTTPS link instead."
      }
      val content = bytes.toString(Charsets.UTF_8)
      val finalName = if (lower.endsWith(".xml")) safeName else "$safeName.xml"
      PickedXmlFile(fileName = finalName, xmlContent = content, sizeBytes = bytes.size.toLong())
    }
  }

  suspend fun compressThumbnailToBase64(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      val originalBytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: throw IllegalStateException("Could not read selected image.")
      val decoded = BitmapFactory.decodeByteArray(originalBytes, 0, originalBytes.size)
        ?: throw IllegalStateException("Unsupported image format.")

      val maxSide = 640
      val scale = minOf(1f, maxSide.toFloat() / maxOf(decoded.width, decoded.height).toFloat())
      val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
      val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
      val resized = if (scale < 1f) Bitmap.createScaledBitmap(decoded, targetW, targetH, true) else decoded

      var quality = 80
      var outBytes: ByteArray
      do {
        val baos = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        outBytes = baos.toByteArray()
        quality -= 12
      } while (outBytes.size > 190_000 && quality >= 28)

      if (resized !== decoded) resized.recycle()
      decoded.recycle()

      require(outBytes.size <= 210_000) {
        "Image is too large even after compression. Try a smaller image or HTTPS URL."
      }
      Base64.encodeToString(outBytes, Base64.NO_WRAP)
    }
  }

  private fun queryDisplayName(uri: Uri): String? =
    runCatching {
      contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
      }
    }.getOrNull()

  companion object {
    fun isValidHttpsUrl(url: String): Boolean {
      val trimmed = url.trim()
      if (!trimmed.startsWith("https://")) return false
      return runCatching {
        val uri = URI(trimmed)
        !uri.host.isNullOrBlank()
      }.getOrDefault(false)
    }
  }
}
