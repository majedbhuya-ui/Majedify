package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val MAJEDIFY_ADMIN_EMAIL = "majedbhuya@gmail.com"

enum class AppLanguage(val code: String) {
  EN("en"),
  BN("bn");

  fun toggle(): AppLanguage = if (this == EN) BN else EN
}

data class CategoryItem(
  val slug: String,
  val nameEn: String,
  val nameBn: String,
  val sortOrder: Int,
) {
  fun localizedName(language: AppLanguage): String =
    when (language) {
      AppLanguage.EN -> nameEn
      AppLanguage.BN -> nameBn
    }
}

object DefaultCategories {
  val all: List<CategoryItem> = listOf(
    CategoryItem("shake-effect", "Shake Effect", "শেক ইফেক্ট", 1),
    CategoryItem("velocity", "Velocity", "ভেলোসিটি", 2),
    CategoryItem("lyrics", "Lyrics", "লিরিক্স", 3),
    CategoryItem("trending", "Trending", "ট্রেন্ডিং", 4),
    CategoryItem("presets", "Presets", "প্রিসেটস", 5),
    CategoryItem("transitions", "Transitions", "ট্রানজিশন", 6),
    CategoryItem("other-effects", "Other Effects", "অন্যান্য ইফেক্ট", 7),
  )

  val validSlugs: Set<String> = all.map { it.slug }.toSet()
}

@Keep
@IgnoreExtraProperties
data class Project(
  @DocumentId val id: String = "",
  val title: String = "",
  val description: String = "",
  val categorySlug: String = "shake-effect",
  val thumbnailUrl: String = "",
  val thumbnailBase64: String = "",
  val previewVideoUrl: String = "",
  val xmlFileUrl: String = "",
  val xmlFileName: String = "",
  val hasEmbeddedXml: Boolean = false,
  val alightMotionUrl: String = "",
  val featured: Boolean = false,
  val trending: Boolean = false,
  val published: Boolean = true,
  val downloadCount: Long = 0L,
  val authorUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val hasAnyXml: Boolean get() = hasEmbeddedXml || xmlFileUrl.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class ProjectXml(
  @DocumentId val id: String = "",
  val xmlContent: String = "",
  val fileName: String = "",
  val sizeBytes: Long = 0L,
  val published: Boolean = true,
  val authorUid: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FavouriteDoc(
  @DocumentId val id: String = "",
  val projectId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DownloadEvent(
  @DocumentId val id: String = "",
  val projectId: String = "",
  val categorySlug: String = "",
  val downloadType: String = "",
  val userId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

data class DashboardStats(
  val totalProjects: Int = 0,
  val publishedProjects: Int = 0,
  val totalDownloads: Long = 0L,
  val xmlDownloads: Int = 0,
  val alightMotionOpens: Int = 0,
  val downloadsByCategory: Map<String, Long> = emptyMap(),
)

data class ProjectDraft(
  val id: String? = null,
  val title: String = "",
  val description: String = "",
  val categorySlug: String = "shake-effect",
  val thumbnailUrl: String = "",
  val thumbnailBase64: String = "",
  val previewVideoUrl: String = "",
  val xmlFileUrl: String = "",
  val xmlFileName: String = "",
  val hasEmbeddedXml: Boolean = false,
  val pendingXmlContent: String? = null,
  val pendingXmlSizeBytes: Long = 0L,
  val alightMotionUrl: String = "",
  val featured: Boolean = false,
  val trending: Boolean = false,
  val published: Boolean = true,
)

sealed interface DownloadState {
  data object Idle : DownloadState
  data class Downloading(val projectId: String, val progressPercent: Int) : DownloadState
  data class Completed(val projectId: String, val savedFileName: String) : DownloadState
  data class Failed(val projectId: String, val message: String) : DownloadState
}
