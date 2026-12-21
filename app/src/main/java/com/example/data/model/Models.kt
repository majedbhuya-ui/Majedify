package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class AppLanguage(val code: String) {
  EN("en"),
  BN("bn");

  fun toggle(): AppLanguage = if (this == EN) BN else EN
}

@JsonClass(generateAdapter = true)
data class CategoryDto(
  val id: String = "",
  val slug: String = "",
  @Json(name = "name_en") val nameEn: String = "",
  @Json(name = "name_bn") val nameBn: String = "",
  @Json(name = "sort_order") val sortOrder: Int = 0,
) {
  fun localizedName(language: AppLanguage): String =
    when (language) {
      AppLanguage.EN -> nameEn.ifBlank { nameBn }
      AppLanguage.BN -> nameBn.ifBlank { nameEn }
    }
}

@JsonClass(generateAdapter = true)
data class ProjectDto(
  val id: String = "",
  val title: String = "",
  val description: String = "",
  @Json(name = "category_slug") val categorySlug: String = "other-effects",
  @Json(name = "thumbnail_url") val thumbnailUrl: String = "",
  @Json(name = "preview_video_url") val previewVideoUrl: String = "",
  @Json(name = "xml_file_url") val xmlFileUrl: String = "",
  @Json(name = "xml_file_name") val xmlFileName: String = "",
  @Json(name = "alight_motion_url") val alightMotionUrl: String = "",
  @Json(name = "is_featured") val isFeatured: Boolean = false,
  @Json(name = "is_trending") val isTrending: Boolean = false,
  @Json(name = "is_published") val isPublished: Boolean = true,
  @Json(name = "download_count") val downloadCount: Long = 0L,
  @Json(name = "created_at") val createdAt: String = "",
  @Json(name = "updated_at") val updatedAt: String = "",
)

@JsonClass(generateAdapter = true)
data class ProjectWriteDto(
  val title: String,
  val description: String,
  @Json(name = "category_slug") val categorySlug: String,
  @Json(name = "thumbnail_url") val thumbnailUrl: String,
  @Json(name = "preview_video_url") val previewVideoUrl: String,
  @Json(name = "xml_file_url") val xmlFileUrl: String,
  @Json(name = "xml_file_name") val xmlFileName: String,
  @Json(name = "alight_motion_url") val alightMotionUrl: String,
  @Json(name = "is_featured") val isFeatured: Boolean,
  @Json(name = "is_trending") val isTrending: Boolean,
  @Json(name = "is_published") val isPublished: Boolean,
)

@JsonClass(generateAdapter = true)
data class FavouriteDto(
  val id: String = "",
  @Json(name = "device_key") val deviceKey: String = "",
  @Json(name = "project_id") val projectId: String = "",
  @Json(name = "created_at") val createdAt: String = "",
)

@JsonClass(generateAdapter = true)
data class FavouriteWriteDto(
  @Json(name = "device_key") val deviceKey: String,
  @Json(name = "project_id") val projectId: String,
)

@JsonClass(generateAdapter = true)
data class DownloadEventDto(
  val id: String = "",
  @Json(name = "project_id") val projectId: String = "",
  @Json(name = "download_type") val downloadType: String = "",
  @Json(name = "created_at") val createdAt: String = "",
)

@JsonClass(generateAdapter = true)
data class RecordDownloadRequest(
  @Json(name = "p_project_id") val projectId: String,
  @Json(name = "p_download_type") val downloadType: String,
)

@JsonClass(generateAdapter = true)
data class AuthLoginRequest(
  val email: String,
  val password: String,
)

@JsonClass(generateAdapter = true)
data class AuthUserDto(
  val id: String = "",
  val email: String = "",
)

@JsonClass(generateAdapter = true)
data class AuthSessionDto(
  @Json(name = "access_token") val accessToken: String = "",
  @Json(name = "refresh_token") val refreshToken: String = "",
  @Json(name = "expires_in") val expiresIn: Long = 0L,
  val user: AuthUserDto = AuthUserDto(),
)

data class AdminSession(
  val accessToken: String,
  val userId: String,
  val email: String,
  val expiresAtMillis: Long,
) {
  fun isExpired(): Boolean = System.currentTimeMillis() >= expiresAtMillis
}

data class DashboardStats(
  val totalProjects: Int = 0,
  val publishedProjects: Int = 0,
  val totalDownloads: Long = 0L,
  val xmlDownloads: Int = 0,
  val alightMotionOpens: Int = 0,
  val totalFavourites: Int = 0,
  val downloadsByCategory: Map<String, Long> = emptyMap(),
)

data class ProjectDraft(
  val id: String? = null,
  val title: String = "",
  val description: String = "",
  val categorySlug: String = "shake-effect",
  val thumbnailUrl: String = "",
  val previewVideoUrl: String = "",
  val xmlFileUrl: String = "",
  val xmlFileName: String = "",
  val alightMotionUrl: String = "",
  val isFeatured: Boolean = false,
  val isTrending: Boolean = false,
  val isPublished: Boolean = true,
)

sealed interface DownloadState {
  data object Idle : DownloadState
  data class Downloading(val projectId: String, val progressPercent: Int) : DownloadState
  data class Completed(val projectId: String, val savedFileName: String) : DownloadState
  data class Failed(val projectId: String, val message: String) : DownloadState
}

object DefaultCategories {
  val all: List<CategoryDto> = listOf(
    CategoryDto(id = "cat-1", slug = "shake-effect", nameEn = "Shake Effect", nameBn = "শেক ইফেক্ট", sortOrder = 1),
    CategoryDto(id = "cat-2", slug = "velocity", nameEn = "Velocity", nameBn = "ভেলোসিটি", sortOrder = 2),
    CategoryDto(id = "cat-3", slug = "lyrics", nameEn = "Lyrics", nameBn = "লিরিক্স", sortOrder = 3),
    CategoryDto(id = "cat-4", slug = "trending", nameEn = "Trending", nameBn = "ট্রেন্ডিং", sortOrder = 4),
    CategoryDto(id = "cat-5", slug = "presets", nameEn = "Presets", nameBn = "প্রিসেটস", sortOrder = 5),
    CategoryDto(id = "cat-6", slug = "transitions", nameEn = "Transitions", nameBn = "ট্রানজিশন", sortOrder = 6),
    CategoryDto(id = "cat-7", slug = "other-effects", nameEn = "Other Effects", nameBn = "অন্যান্য ইফেক্ট", sortOrder = 7),
  )
}
