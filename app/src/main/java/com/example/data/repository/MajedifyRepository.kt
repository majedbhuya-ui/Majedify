package com.example.data.repository

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.example.BuildConfig
import com.example.data.local.PreferencesStore
import com.example.data.model.AdminSession
import com.example.data.model.AuthLoginRequest
import com.example.data.model.CategoryDto
import com.example.data.model.DashboardStats
import com.example.data.model.DefaultCategories
import com.example.data.model.FavouriteWriteDto
import com.example.data.model.ProjectDraft
import com.example.data.model.ProjectDto
import com.example.data.model.ProjectWriteDto
import com.example.data.model.RecordDownloadRequest
import com.example.data.remote.SupabaseApi
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.net.URI
import java.util.UUID
import java.util.concurrent.TimeUnit

data class UploadedAsset(
  val publicUrl: String,
  val fileName: String,
)

class MajedifyRepository(
  private val preferencesStore: PreferencesStore,
  private val contentResolver: ContentResolver,
) {
  val supabaseUrl: String = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
  val supabaseAnonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim()
  val authorizedAdminEmail: String =
    BuildConfig.SUPABASE_ADMIN_EMAIL.trim().ifBlank { "majedbhuya@gmail.com" }

  val isConfigured: Boolean =
    supabaseUrl.startsWith("https://") &&
      supabaseAnonKey.length > 20 &&
      !supabaseAnonKey.startsWith("YOUR_")

  val okHttpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .writeTimeout(60, TimeUnit.SECONDS)
      .build()

  private val api: SupabaseApi? =
    if (isConfigured) {
      val baseUrl = if (supabaseUrl.endsWith("/")) supabaseUrl else "$supabaseUrl/"
      val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
      Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(SupabaseApi::class.java)
    } else {
      null
    }

  private fun requireApi(): SupabaseApi =
    api ?: throw IllegalStateException("Supabase is not configured. Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets.")

  private fun publicBearer(): String = "Bearer $supabaseAnonKey"

  private fun adminBearer(session: AdminSession): String {
    if (session.isExpired()) {
      throw IllegalStateException("Admin session expired. Please sign in again.")
    }
    return "Bearer ${session.accessToken}"
  }

  private fun <T> parseError(response: Response<T>, fallback: String): String {
    val body = runCatching { response.errorBody()?.string() }.getOrNull().orEmpty()
    val cleanSnippet = body.take(180).replace("\n", " ").trim()
    return when {
      response.code() == 401 -> "Unauthorized (401). Please sign in as the authorized admin."
      response.code() == 403 -> "Forbidden (403). Admin permission required by Row Level Security."
      cleanSnippet.isNotBlank() -> "$fallback (${response.code()}): $cleanSnippet"
      else -> "$fallback (HTTP ${response.code()})"
    }
  }

  // ---------------- Public Catalog ----------------

  suspend fun fetchCategories(): Result<List<CategoryDto>> = withContext(Dispatchers.IO) {
    if (!isConfigured) return@withContext Result.success(DefaultCategories.all)
    runCatching {
      val resp = requireApi().getCategories(supabaseAnonKey, publicBearer())
      if (resp.isSuccessful) {
        val items = resp.body().orEmpty()
        if (items.isNotEmpty()) items else DefaultCategories.all
      } else {
        throw IllegalStateException(parseError(resp, "Failed to load categories"))
      }
    }
  }

  suspend fun fetchPublishedProjects(): Result<List<ProjectDto>> = withContext(Dispatchers.IO) {
    if (!isConfigured) return@withContext Result.success(emptyList())
    runCatching {
      val resp = requireApi().getPublishedProjects(supabaseAnonKey, publicBearer())
      if (resp.isSuccessful) {
        resp.body().orEmpty()
      } else {
        throw IllegalStateException(parseError(resp, "Failed to load projects"))
      }
    }
  }

  suspend fun fetchProjectById(projectId: String): Result<ProjectDto?> = withContext(Dispatchers.IO) {
    if (!isConfigured) return@withContext Result.success(null)
    runCatching {
      val resp = requireApi().getProjectById(
        apiKey = supabaseAnonKey,
        bearerToken = publicBearer(),
        idFilter = "eq.$projectId",
      )
      if (resp.isSuccessful) {
        resp.body()?.firstOrNull()
      } else {
        throw IllegalStateException(parseError(resp, "Failed to load project details"))
      }
    }
  }

  // ---------------- Viewer Favourites ----------------

  suspend fun fetchFavourites(): Result<Set<String>> = withContext(Dispatchers.IO) {
    if (!isConfigured) return@withContext Result.success(emptySet())
    runCatching {
      val deviceKey = preferencesStore.getOrCreateDeviceKey()
      val resp = requireApi().getFavourites(
        apiKey = supabaseAnonKey,
        bearerToken = publicBearer(),
        deviceKeyFilter = "eq.$deviceKey",
      )
      if (resp.isSuccessful) {
        val ids = resp.body().orEmpty().map { it.projectId }.toSet()
        preferencesStore.saveCachedFavourites(ids)
        ids
      } else {
        throw IllegalStateException(parseError(resp, "Failed to load favourites"))
      }
    }
  }

  suspend fun setFavourite(projectId: String, favourite: Boolean): Result<Unit> =
    withContext(Dispatchers.IO) {
      if (!isConfigured) {
        return@withContext Result.failure(IllegalStateException("Connect Supabase to save favourites."))
      }
      runCatching {
        val deviceKey = preferencesStore.getOrCreateDeviceKey()
        val resp = if (favourite) {
          requireApi().addFavourite(
            apiKey = supabaseAnonKey,
            bearerToken = publicBearer(),
            payload = FavouriteWriteDto(deviceKey = deviceKey, projectId = projectId),
          )
        } else {
          requireApi().removeFavourite(
            apiKey = supabaseAnonKey,
            bearerToken = publicBearer(),
            deviceKeyFilter = "eq.$deviceKey",
            projectIdFilter = "eq.$projectId",
          )
        }
        if (!resp.isSuccessful && !(favourite && resp.code() == 409)) {
          throw IllegalStateException(parseError(resp, "Could not update favourite"))
        }
      }
    }

  // ---------------- Download Tracking ----------------

  suspend fun recordDownload(projectId: String, type: String): Result<Long> =
    withContext(Dispatchers.IO) {
      if (!isConfigured) {
        return@withContext Result.failure(IllegalStateException("Supabase is not configured."))
      }
      runCatching {
        val resp = requireApi().recordDownload(
          apiKey = supabaseAnonKey,
          bearerToken = publicBearer(),
          request = RecordDownloadRequest(projectId = projectId, downloadType = type),
        )
        if (resp.isSuccessful) {
          resp.body() ?: 0L
        } else {
          throw IllegalStateException(parseError(resp, "Could not record download"))
        }
      }
    }

  // ---------------- Admin Auth ----------------

  suspend fun signInAdmin(email: String, password: String): Result<AdminSession> =
    withContext(Dispatchers.IO) {
      if (!isConfigured) {
        return@withContext Result.failure(
          IllegalStateException("Supabase is not configured yet. Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets.")
        )
      }
      val normalizedEmail = email.trim().lowercase()
      if (normalizedEmail.isBlank() || password.isBlank()) {
        return@withContext Result.failure(IllegalStateException("Email and password are required."))
      }
      if (!normalizedEmail.equals(authorizedAdminEmail, ignoreCase = true)) {
        return@withContext Result.failure(
          IllegalStateException("Access denied. Only the authorized admin account ($authorizedAdminEmail) can sign in.")
        )
      }
      runCatching {
        val resp = requireApi().signInWithPassword(
          apiKey = supabaseAnonKey,
          request = AuthLoginRequest(email = normalizedEmail, password = password),
        )
        if (!resp.isSuccessful) {
          throw IllegalStateException(parseError(resp, "Admin sign-in failed"))
        }
        val body = resp.body() ?: throw IllegalStateException("Empty auth response")
        if (body.accessToken.isBlank() || !body.user.email.equals(authorizedAdminEmail, ignoreCase = true)) {
          throw IllegalStateException("This account is not authorized for admin access.")
        }
        val ttlMillis = (body.expiresIn.coerceAtLeast(300L) - 30L) * 1000L
        AdminSession(
          accessToken = body.accessToken,
          userId = body.user.id,
          email = body.user.email,
          expiresAtMillis = System.currentTimeMillis() + ttlMillis,
        )
      }
    }

  suspend fun signOutAdmin(session: AdminSession?) = withContext(Dispatchers.IO) {
    if (session != null && isConfigured) {
      runCatching {
        requireApi().signOut(
          apiKey = supabaseAnonKey,
          bearerToken = "Bearer ${session.accessToken}",
        )
      }
    }
  }

  // ---------------- Admin Dashboard & CRUD ----------------

  suspend fun fetchAllProjectsAdmin(session: AdminSession): Result<List<ProjectDto>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val resp = requireApi().getAllProjectsAdmin(
          apiKey = supabaseAnonKey,
          bearerToken = adminBearer(session),
        )
        if (resp.isSuccessful) {
          resp.body().orEmpty()
        } else {
          throw IllegalStateException(parseError(resp, "Failed to load admin projects"))
        }
      }
    }

  suspend fun fetchDashboardStats(
    session: AdminSession,
    projects: List<ProjectDto>,
  ): Result<DashboardStats> = withContext(Dispatchers.IO) {
    runCatching {
      val eventsResp = requireApi().getDownloadEventsAdmin(
        apiKey = supabaseAnonKey,
        bearerToken = adminBearer(session),
      )
      val events = if (eventsResp.isSuccessful) eventsResp.body().orEmpty() else emptyList()
      val xmlCount = events.count { it.downloadType == "xml" }
      val amCount = events.count { it.downloadType == "alight_motion" }
      val byCategory = projects.groupBy { it.categorySlug }
        .mapValues { (_, list) -> list.sumOf { it.downloadCount } }

      DashboardStats(
        totalProjects = projects.size,
        publishedProjects = projects.count { it.isPublished },
        totalDownloads = projects.sumOf { it.downloadCount },
        xmlDownloads = xmlCount,
        alightMotionOpens = amCount,
        downloadsByCategory = byCategory,
      )
    }
  }

  suspend fun saveProject(session: AdminSession, draft: ProjectDraft): Result<ProjectDto> =
    withContext(Dispatchers.IO) {
      val title = draft.title.trim()
      if (title.isBlank()) {
        return@withContext Result.failure(IllegalStateException("Project title is required."))
      }
      val thumb = draft.thumbnailUrl.trim()
      val video = draft.previewVideoUrl.trim()
      val xml = draft.xmlFileUrl.trim()
      val amUrl = draft.alightMotionUrl.trim()

      listOf(
        "Thumbnail URL" to thumb,
        "Preview video URL" to video,
        "XML file URL" to xml,
        "Alight Motion link" to amUrl,
      ).forEach { (label, value) ->
        if (value.isNotBlank() && !isValidHttpsUrl(value)) {
          return@withContext Result.failure(
            IllegalStateException("$label must start with https://")
          )
        }
      }

      val payload = ProjectWriteDto(
        title = title,
        description = draft.description.trim(),
        categorySlug = draft.categorySlug,
        thumbnailUrl = thumb,
        previewVideoUrl = video,
        xmlFileUrl = xml,
        xmlFileName = draft.xmlFileName.trim().ifBlank { deriveFileNameFromUrl(xml) },
        alightMotionUrl = amUrl,
        isFeatured = draft.isFeatured,
        isTrending = draft.isTrending,
        isPublished = draft.isPublished,
      )

      runCatching {
        val resp = if (draft.id.isNullOrBlank()) {
          requireApi().createProject(
            apiKey = supabaseAnonKey,
            bearerToken = adminBearer(session),
            project = payload,
          )
        } else {
          requireApi().updateProject(
            apiKey = supabaseAnonKey,
            bearerToken = adminBearer(session),
            idFilter = "eq.${draft.id}",
            project = payload,
          )
        }
        if (!resp.isSuccessful) {
          throw IllegalStateException(parseError(resp, "Failed to save project"))
        }
        resp.body()?.firstOrNull()
          ?: throw IllegalStateException("Saved project was not returned by Supabase.")
      }
    }

  suspend fun deleteProject(session: AdminSession, projectId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        val resp = requireApi().deleteProject(
          apiKey = supabaseAnonKey,
          bearerToken = adminBearer(session),
          idFilter = "eq.$projectId",
        )
        if (!resp.isSuccessful) {
          throw IllegalStateException(parseError(resp, "Failed to delete project"))
        }
      }
    }

  // ---------------- Storage Uploads (Validated) ----------------

  suspend fun uploadXmlFile(session: AdminSession, uri: Uri): Result<UploadedAsset> =
    uploadValidatedAsset(
      session = session,
      uri = uri,
      bucket = "majedify-xml",
      folder = "xml",
      allowedExtensions = setOf("xml"),
      defaultMime = "application/xml",
      maxBytes = 10L * 1024L * 1024L,
    )

  suspend fun uploadThumbnail(session: AdminSession, uri: Uri): Result<UploadedAsset> =
    uploadValidatedAsset(
      session = session,
      uri = uri,
      bucket = "majedify-media",
      folder = "thumbnails",
      allowedExtensions = setOf("jpg", "jpeg", "png", "webp"),
      defaultMime = "image/jpeg",
      maxBytes = 10L * 1024L * 1024L,
    )

  suspend fun uploadPreviewVideo(session: AdminSession, uri: Uri): Result<UploadedAsset> =
    uploadValidatedAsset(
      session = session,
      uri = uri,
      bucket = "majedify-media",
      folder = "videos",
      allowedExtensions = setOf("mp4", "webm", "mov"),
      defaultMime = "video/mp4",
      maxBytes = 50L * 1024L * 1024L,
    )

  private suspend fun uploadValidatedAsset(
    session: AdminSession,
    uri: Uri,
    bucket: String,
    folder: String,
    allowedExtensions: Set<String>,
    defaultMime: String,
    maxBytes: Long,
  ): Result<UploadedAsset> = withContext(Dispatchers.IO) {
    runCatching {
      val displayName = queryDisplayName(uri) ?: "asset_${System.currentTimeMillis()}.${allowedExtensions.first()}"
      val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
      val ext = safeName.substringAfterLast('.', "").lowercase()
      val mimeType = contentResolver.getType(uri) ?: defaultMime

      val extValid = ext in allowedExtensions ||
        (bucket == "majedify-xml" && (mimeType.contains("xml", ignoreCase = true))) ||
        (folder == "thumbnails" && mimeType.startsWith("image/")) ||
        (folder == "videos" && mimeType.startsWith("video/"))

      if (!extValid) {
        throw IllegalStateException("Unsupported file type. Allowed: ${allowedExtensions.joinToString(", ")}")
      }

      val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: throw IllegalStateException("Could not read the selected file.")

      if (bytes.isEmpty()) {
        throw IllegalStateException("Selected file is empty.")
      }
      if (bytes.size > maxBytes) {
        val maxMb = maxBytes / (1024L * 1024L)
        throw IllegalStateException("File exceeds ${maxMb} MB limit.")
      }

      val finalFileName = if (ext.isNotBlank()) safeName else "${safeName}.${allowedExtensions.first()}"
      val objectPath = "$folder/${UUID.randomUUID()}_$finalFileName"
      val uploadMime = when {
        bucket == "majedify-xml" -> "application/xml"
        else -> mimeType
      }
      val body = bytes.toRequestBody(uploadMime.toMediaTypeOrNull())
      val resp = requireApi().uploadObject(
        apiKey = supabaseAnonKey,
        bearerToken = adminBearer(session),
        contentType = uploadMime,
        bucket = bucket,
        objectPath = objectPath,
        fileBody = body,
      )
      if (!resp.isSuccessful) {
        throw IllegalStateException(parseError(resp, "Upload failed"))
      }
      UploadedAsset(
        publicUrl = "$supabaseUrl/storage/v1/object/public/$bucket/$objectPath",
        fileName = finalFileName,
      )
    }
  }

  private fun queryDisplayName(uri: Uri): String? =
    runCatching {
      contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
      }
    }.getOrNull()

  private fun deriveFileNameFromUrl(url: String): String {
    if (url.isBlank()) return ""
    return runCatching {
      val path = URI(url).path ?: ""
      path.substringAfterLast('/').ifBlank { "majedify_preset.xml" }
    }.getOrDefault("majedify_preset.xml")
  }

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
