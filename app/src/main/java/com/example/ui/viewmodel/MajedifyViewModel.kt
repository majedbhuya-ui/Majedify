package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesStore
import com.example.data.model.AdminSession
import com.example.data.model.AppLanguage
import com.example.data.model.CategoryDto
import com.example.data.model.DashboardStats
import com.example.data.model.DefaultCategories
import com.example.data.model.DownloadState
import com.example.data.model.ProjectDraft
import com.example.data.model.ProjectDto
import com.example.data.repository.MajedifyRepository
import com.example.ui.i18n.AppStrings
import com.example.util.XmlDownloader
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MajedifyUiState(
  val language: AppLanguage = AppLanguage.EN,
  val isSupabaseConfigured: Boolean = false,
  val isLoading: Boolean = true,
  val isRefreshing: Boolean = false,
  val errorMessage: String? = null,
  val categories: List<CategoryDto> = DefaultCategories.all,
  val projects: List<ProjectDto> = emptyList(),
  val favouriteIds: Set<String> = emptySet(),
  val searchQuery: String = "",
  val selectedCategorySlug: String? = null,
  val downloadState: DownloadState = DownloadState.Idle,
  // Admin State
  val adminSession: AdminSession? = null,
  val isAdminAuthenticating: Boolean = false,
  val adminAuthError: String? = null,
  val adminProjects: List<ProjectDto> = emptyList(),
  val isAdminLoading: Boolean = false,
  val dashboardStats: DashboardStats = DashboardStats(),
  val isUploadingMedia: Boolean = false,
  val uploadStatusLabel: String? = null,
  val isSavingProject: Boolean = false,
) {
  val isAdminSignedIn: Boolean get() = adminSession != null && !adminSession.isExpired()

  val filteredProjects: List<ProjectDto>
    get() {
      val q = searchQuery.trim().lowercase()
      return projects.filter { project ->
        val matchesCategory = selectedCategorySlug == null || project.categorySlug == selectedCategorySlug
        val matchesQuery = q.isEmpty() ||
          project.title.lowercase().contains(q) ||
          project.description.lowercase().contains(q) ||
          project.categorySlug.lowercase().contains(q)
        matchesCategory && matchesQuery
      }
    }

  val featuredProjects: List<ProjectDto>
    get() = projects.filter { it.isFeatured }.ifEmpty { projects.take(3) }

  val trendingProjects: List<ProjectDto>
    get() = projects.filter { it.isTrending }.sortedByDescending { it.downloadCount }
      .ifEmpty { projects.sortedByDescending { it.downloadCount }.take(6) }

  val favouriteProjects: List<ProjectDto>
    get() = projects.filter { it.id in favouriteIds }

  fun categoryFor(slug: String): CategoryDto? = categories.firstOrNull { it.slug == slug }
}

class MajedifyViewModel(application: Application) : AndroidViewModel(application) {
  private val preferencesStore = PreferencesStore(application.applicationContext)
  val repository = MajedifyRepository(preferencesStore, application.contentResolver)

  private val _uiState = MutableStateFlow(
    MajedifyUiState(isSupabaseConfigured = repository.isConfigured),
  )
  val uiState: StateFlow<MajedifyUiState> = _uiState.asStateFlow()

  private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val messages: SharedFlow<String> = _messages.asSharedFlow()

  init {
    viewModelScope.launch {
      preferencesStore.languageFlow.collect { lang ->
        _uiState.update { it.copy(language = lang) }
      }
    }
    viewModelScope.launch {
      preferencesStore.cachedFavouritesFlow.collect { cached ->
        if (!repository.isConfigured || _uiState.value.favouriteIds.isEmpty()) {
          _uiState.update { it.copy(favouriteIds = cached) }
        }
      }
    }
    refreshPublicCatalog(initial = true)
  }

  fun toggleLanguage() {
    val next = _uiState.value.language.toggle()
    viewModelScope.launch {
      preferencesStore.setLanguage(next)
    }
  }

  fun updateSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
  }

  fun selectCategory(slug: String?) {
    _uiState.update { it.copy(selectedCategorySlug = slug) }
  }

  fun refreshPublicCatalog(initial: Boolean = false) {
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isLoading = initial,
          isRefreshing = !initial,
          errorMessage = null,
        )
      }
      if (!repository.isConfigured) {
        _uiState.update {
          it.copy(
            isLoading = false,
            isRefreshing = false,
            categories = DefaultCategories.all,
            projects = emptyList(),
          )
        }
        return@launch
      }

      val categoriesResult = repository.fetchCategories()
      val projectsResult = repository.fetchPublishedProjects()
      val favsResult = repository.fetchFavourites()

      val error = projectsResult.exceptionOrNull()?.message
        ?: categoriesResult.exceptionOrNull()?.message

      _uiState.update { current ->
        current.copy(
          isLoading = false,
          isRefreshing = false,
          categories = categoriesResult.getOrDefault(current.categories),
          projects = projectsResult.getOrDefault(current.projects),
          favouriteIds = favsResult.getOrDefault(current.favouriteIds),
          errorMessage = error,
        )
      }
    }
  }

  fun findProject(projectId: String): ProjectDto? =
    _uiState.value.projects.firstOrNull { it.id == projectId }
      ?: _uiState.value.adminProjects.firstOrNull { it.id == projectId }

  fun toggleFavourite(projectId: String) {
    val strings = AppStrings.forLanguage(_uiState.value.language)
    val wasFav = projectId in _uiState.value.favouriteIds
    val nextFav = !wasFav

    // Update UI optimistically then confirm with Supabase
    val updated = if (nextFav) _uiState.value.favouriteIds + projectId else _uiState.value.favouriteIds - projectId
    _uiState.update { it.copy(favouriteIds = updated) }

    viewModelScope.launch {
      preferencesStore.saveCachedFavourites(updated)
      val result = repository.setFavourite(projectId, nextFav)
      result.fold(
        onSuccess = {
          _messages.emit(if (nextFav) strings.favouriteAdded else strings.favouriteRemoved)
        },
        onFailure = { err ->
          // Revert on server failure
          val reverted = if (wasFav) _uiState.value.favouriteIds + projectId else _uiState.value.favouriteIds - projectId
          _uiState.update { it.copy(favouriteIds = reverted) }
          preferencesStore.saveCachedFavourites(reverted)
          _messages.emit(err.message ?: "Unable to update saved presets.")
        },
      )
    }
  }

  fun downloadXmlFile(project: ProjectDto) {
    val strings = AppStrings.forLanguage(_uiState.value.language)
    if (project.xmlFileUrl.isBlank()) {
      _messages.tryEmit(strings.xmlUnavailable)
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(downloadState = DownloadState.Downloading(project.id, 10)) }
      val fileName = project.xmlFileName.ifBlank { "${project.title}.xml" }
      val result = XmlDownloader.downloadXmlToDevice(
        context = getApplication(),
        okHttpClient = repository.okHttpClient,
        url = project.xmlFileUrl,
        preferredFileName = fileName,
        onProgress = { pct ->
          _uiState.update { it.copy(downloadState = DownloadState.Downloading(project.id, pct)) }
        },
      )

      result.fold(
        onSuccess = { savedName ->
          _uiState.update { it.copy(downloadState = DownloadState.Completed(project.id, savedName)) }
          _messages.emit("${strings.xmlDownloadedMsg} $savedName")
          // Record download atomically in Supabase
          repository.recordDownload(project.id, "xml").onSuccess { newCount ->
            applyProjectDownloadCount(project.id, newCount)
          }
        },
        onFailure = { err ->
          val msg = err.message ?: strings.xmlUnavailable
          _uiState.update { it.copy(downloadState = DownloadState.Failed(project.id, msg)) }
          _messages.emit(msg)
        },
      )
    }
  }

  fun openAlightMotionProject(project: ProjectDto) {
    val strings = AppStrings.forLanguage(_uiState.value.language)
    if (project.alightMotionUrl.isBlank()) {
      _messages.tryEmit(strings.alightMotionUnavailable)
      return
    }
    val openResult = XmlDownloader.openExternalLink(getApplication(), project.alightMotionUrl)
    openResult.fold(
      onSuccess = {
        viewModelScope.launch {
          repository.recordDownload(project.id, "alight_motion").onSuccess { newCount ->
            applyProjectDownloadCount(project.id, newCount)
          }
        }
      },
      onFailure = { err ->
        _messages.tryEmit(err.message ?: strings.alightMotionUnavailable)
      },
    )
  }

  fun openPreviewVideoExternal(url: String) {
    val result = XmlDownloader.openExternalLink(getApplication(), url)
    result.onFailure { err ->
      _messages.tryEmit(err.message ?: "Unable to open preview video.")
    }
  }

  private fun applyProjectDownloadCount(projectId: String, newCount: Long) {
    _uiState.update { current ->
      current.copy(
        projects = current.projects.map { if (it.id == projectId) it.copy(downloadCount = newCount) else it },
        adminProjects = current.adminProjects.map { if (it.id == projectId) it.copy(downloadCount = newCount) else it },
      )
    }
  }

  // ---------------- Admin Auth & Dashboard ----------------

  fun signInAdmin(email: String, password: String, onSuccess: () -> Unit) {
    viewModelScope.launch {
      _uiState.update { it.copy(isAdminAuthenticating = true, adminAuthError = null) }
      val result = repository.signInAdmin(email, password)
      result.fold(
        onSuccess = { session ->
          _uiState.update {
            it.copy(
              isAdminAuthenticating = false,
              adminSession = session,
              adminAuthError = null,
            )
          }
          refreshAdminDashboard()
          onSuccess()
        },
        onFailure = { err ->
          _uiState.update {
            it.copy(
              isAdminAuthenticating = false,
              adminAuthError = err.message ?: "Authentication failed.",
            )
          }
        },
      )
    }
  }

  fun signOutAdmin() {
    val existing = _uiState.value.adminSession
    _uiState.update {
      it.copy(
        adminSession = null,
        adminProjects = emptyList(),
        dashboardStats = DashboardStats(),
        adminAuthError = null,
      )
    }
    viewModelScope.launch {
      repository.signOutAdmin(existing)
    }
  }

  fun refreshAdminDashboard() {
    val session = _uiState.value.adminSession ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isAdminLoading = true) }
      val projectsRes = repository.fetchAllProjectsAdmin(session)
      projectsRes.fold(
        onSuccess = { adminList ->
          val stats = repository.fetchDashboardStats(session, adminList).getOrDefault(
            DashboardStats(
              totalProjects = adminList.size,
              publishedProjects = adminList.count { it.isPublished },
              totalDownloads = adminList.sumOf { it.downloadCount },
            ),
          )
          _uiState.update {
            it.copy(
              isAdminLoading = false,
              adminProjects = adminList,
              dashboardStats = stats,
            )
          }
        },
        onFailure = { err ->
          _uiState.update { it.copy(isAdminLoading = false) }
          _messages.emit(err.message ?: "Failed to load admin dashboard.")
        },
      )
    }
  }

  fun saveProject(draft: ProjectDraft, onSaved: () -> Unit) {
    val session = _uiState.value.adminSession
    if (session == null) {
      _messages.tryEmit("Please sign in as admin first.")
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isSavingProject = true) }
      val result = repository.saveProject(session, draft)
      result.fold(
        onSuccess = {
          _uiState.update { it.copy(isSavingProject = false) }
          _messages.emit(if (draft.id == null) "Project published!" else "Project updated!")
          refreshPublicCatalog(initial = false)
          refreshAdminDashboard()
          onSaved()
        },
        onFailure = { err ->
          _uiState.update { it.copy(isSavingProject = false) }
          _messages.emit(err.message ?: "Could not save project.")
        },
      )
    }
  }

  fun deleteProject(projectId: String) {
    val session = _uiState.value.adminSession ?: return
    viewModelScope.launch {
      val result = repository.deleteProject(session, projectId)
      result.fold(
        onSuccess = {
          _messages.emit("Project deleted.")
          refreshPublicCatalog(initial = false)
          refreshAdminDashboard()
        },
        onFailure = { err ->
          _messages.emit(err.message ?: "Failed to delete project.")
        },
      )
    }
  }

  fun uploadXml(uri: Uri, onUploaded: (url: String, fileName: String) -> Unit) {
    val session = _uiState.value.adminSession ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isUploadingMedia = true, uploadStatusLabel = "Uploading XML file…") }
      val result = repository.uploadXmlFile(session, uri)
      _uiState.update { it.copy(isUploadingMedia = false, uploadStatusLabel = null) }
      result.fold(
        onSuccess = { asset ->
          _messages.emit("XML uploaded: ${asset.fileName}")
          onUploaded(asset.publicUrl, asset.fileName)
        },
        onFailure = { err -> _messages.emit(err.message ?: "XML upload failed.") },
      )
    }
  }

  fun uploadThumbnail(uri: Uri, onUploaded: (url: String) -> Unit) {
    val session = _uiState.value.adminSession ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isUploadingMedia = true, uploadStatusLabel = "Uploading thumbnail…") }
      val result = repository.uploadThumbnail(session, uri)
      _uiState.update { it.copy(isUploadingMedia = false, uploadStatusLabel = null) }
      result.fold(
        onSuccess = { asset ->
          _messages.emit("Thumbnail uploaded!")
          onUploaded(asset.publicUrl)
        },
        onFailure = { err -> _messages.emit(err.message ?: "Thumbnail upload failed.") },
      )
    }
  }

  fun uploadVideo(uri: Uri, onUploaded: (url: String) -> Unit) {
    val session = _uiState.value.adminSession ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isUploadingMedia = true, uploadStatusLabel = "Uploading preview video…") }
      val result = repository.uploadPreviewVideo(session, uri)
      _uiState.update { it.copy(isUploadingMedia = false, uploadStatusLabel = null) }
      result.fold(
        onSuccess = { asset ->
          _messages.emit("Preview video uploaded!")
          onUploaded(asset.publicUrl)
        },
        onFailure = { err -> _messages.emit(err.message ?: "Video upload failed.") },
      )
    }
  }
}
