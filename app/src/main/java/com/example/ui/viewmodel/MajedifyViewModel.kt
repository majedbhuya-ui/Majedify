package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesStore
import com.example.data.model.AppLanguage
import com.example.data.model.CategoryItem
import com.example.data.model.DashboardStats
import com.example.data.model.DefaultCategories
import com.example.data.model.DownloadEvent
import com.example.data.model.DownloadState
import com.example.data.model.Project
import com.example.data.model.ProjectDraft
import com.example.data.repository.MajedifyRepository
import com.example.ui.i18n.AppStrings
import com.example.util.XmlDownloader
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MajedifyUiState(
  val language: AppLanguage = AppLanguage.EN,
  val isLoading: Boolean = true,
  val errorMessage: String? = null,
  val userEmail: String = "",
  val isAdmin: Boolean = false,
  val categories: List<CategoryItem> = DefaultCategories.all,
  val projects: List<Project> = emptyList(),
  val adminProjects: List<Project> = emptyList(),
  val favouriteIds: Set<String> = emptySet(),
  val searchQuery: String = "",
  val selectedCategorySlug: String? = null,
  val downloadState: DownloadState = DownloadState.Idle,
  val dashboardStats: DashboardStats = DashboardStats(),
  val isProcessingMedia: Boolean = false,
  val mediaStatusLabel: String? = null,
  val isSavingProject: Boolean = false,
) {
  val filteredProjects: List<Project>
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

  val featuredProjects: List<Project>
    get() = projects.filter { it.featured }.ifEmpty { projects.take(3) }

  val trendingProjects: List<Project>
    get() = projects.filter { it.trending }.sortedByDescending { it.downloadCount }
      .ifEmpty { projects.sortedByDescending { it.downloadCount }.take(6) }

  val favouriteProjects: List<Project>
    get() = projects.filter { it.id in favouriteIds }

  fun categoryFor(slug: String): CategoryItem? = categories.firstOrNull { it.slug == slug }
}

private data class LocalControls(
  val language: AppLanguage = AppLanguage.EN,
  val searchQuery: String = "",
  val selectedCategorySlug: String? = null,
  val downloadState: DownloadState = DownloadState.Idle,
  val isProcessingMedia: Boolean = false,
  val mediaStatusLabel: String? = null,
  val isSavingProject: Boolean = false,
)

private sealed interface StreamState<out T> {
  data object Loading : StreamState<Nothing>
  data class Ready<T>(val data: T) : StreamState<T>
  data class Failed(val message: String) : StreamState<Nothing>
}

class MajedifyViewModel(
  private val appContext: Context,
  private val repository: MajedifyRepository,
  private val preferencesStore: PreferencesStore,
  private val currentUserId: String,
  private val userEmail: String,
  private val isAdmin: Boolean,
) : ViewModel() {

  private val controls = MutableStateFlow(LocalControls())

  private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 6)
  val messages: SharedFlow<String> = _messages.asSharedFlow()

  private val publishedProjectsFlow: StateFlow<StreamState<List<Project>>> =
    repository.observePublishedProjects()
      .map<List<Project>, StreamState<List<Project>>> { StreamState.Ready(it) }
      .catch { error ->
        val fsError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing published projects", fsError ?: error)
        emit(StreamState.Failed((fsError ?: error).message ?: "Failed to load projects"))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamState.Loading)

  private val adminProjectsFlow: StateFlow<List<Project>> =
    if (isAdmin) {
      repository.observeAllProjectsAdmin()
        .catch { error ->
          val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (fsError == null && error is CancellationException) throw error
          Log.w(TAG, "Error observing admin projects", fsError ?: error)
          emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
      MutableStateFlow(emptyList())
    }

  private val adminEventsFlow: StateFlow<List<DownloadEvent>> =
    if (isAdmin) {
      repository.observeDownloadEventsAdmin()
        .catch { error ->
          val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (fsError == null && error is CancellationException) throw error
          Log.w(TAG, "Error observing download events", fsError ?: error)
          emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
      MutableStateFlow(emptyList())
    }

  private val favouritesFlow: StateFlow<Set<String>> =
    repository.observeFavourites(currentUserId)
      .catch { error ->
        val fsError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing favourites", fsError ?: error)
        emit(emptySet())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

  val uiState: StateFlow<MajedifyUiState> =
    combine(
      controls,
      publishedProjectsFlow,
      favouritesFlow,
      adminProjectsFlow,
      adminEventsFlow,
    ) { ctrl, projectsState, favs, adminList, events ->
      val projects = (projectsState as? StreamState.Ready)?.data.orEmpty()
      val isLoading = projectsState is StreamState.Loading
      val errorMsg = (projectsState as? StreamState.Failed)?.message

      val stats = DashboardStats(
        totalProjects = adminList.size,
        publishedProjects = adminList.count { it.published },
        totalDownloads = adminList.sumOf { it.downloadCount },
        xmlDownloads = events.count { it.downloadType == "xml" },
        alightMotionOpens = events.count { it.downloadType == "alight_motion" },
        downloadsByCategory = adminList.groupBy { it.categorySlug }
          .mapValues { (_, items) -> items.sumOf { it.downloadCount } },
      )

      MajedifyUiState(
        language = ctrl.language,
        isLoading = isLoading,
        errorMessage = errorMsg,
        userEmail = userEmail,
        isAdmin = isAdmin,
        categories = DefaultCategories.all,
        projects = projects,
        adminProjects = adminList,
        favouriteIds = favs,
        searchQuery = ctrl.searchQuery,
        selectedCategorySlug = ctrl.selectedCategorySlug,
        downloadState = ctrl.downloadState,
        dashboardStats = stats,
        isProcessingMedia = ctrl.isProcessingMedia,
        mediaStatusLabel = ctrl.mediaStatusLabel,
        isSavingProject = ctrl.isSavingProject,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = MajedifyUiState(userEmail = userEmail, isAdmin = isAdmin),
    )

  init {
    viewModelScope.launch {
      preferencesStore.languageFlow.collect { lang ->
        controls.update { it.copy(language = lang) }
      }
    }
  }

  fun toggleLanguage() {
    val next = controls.value.language.toggle()
    viewModelScope.launch {
      preferencesStore.setLanguage(next)
    }
  }

  fun updateSearchQuery(query: String) {
    controls.update { it.copy(searchQuery = query) }
  }

  fun selectCategory(slug: String?) {
    controls.update { it.copy(selectedCategorySlug = slug) }
  }

  fun findProject(projectId: String): Project? =
    uiState.value.projects.firstOrNull { it.id == projectId }
      ?: uiState.value.adminProjects.firstOrNull { it.id == projectId }

  fun toggleFavourite(projectId: String) {
    val strings = AppStrings.forLanguage(controls.value.language)
    val nextFav = projectId !in uiState.value.favouriteIds
    viewModelScope.launch {
      repository.setFavourite(currentUserId, projectId, nextFav).fold(
        onSuccess = {
          _messages.emit(if (nextFav) strings.favouriteAdded else strings.favouriteRemoved)
        },
        onFailure = { err ->
          _messages.emit(err.message ?: "Unable to update saved presets.")
        },
      )
    }
  }

  fun downloadXmlFile(project: Project) {
    val strings = AppStrings.forLanguage(controls.value.language)
    if (!project.hasAnyXml) {
      _messages.tryEmit(strings.xmlUnavailable)
      return
    }

    viewModelScope.launch {
      controls.update { it.copy(downloadState = DownloadState.Downloading(project.id, 15)) }
      val result: Result<String> = if (project.hasEmbeddedXml) {
        val xmlRes = repository.fetchEmbeddedXml(project.id)
        val xmlDoc = xmlRes.getOrNull()
        if (xmlRes.isFailure) {
          Result.failure(xmlRes.exceptionOrNull() ?: IllegalStateException(strings.xmlUnavailable))
        } else if (xmlDoc == null || xmlDoc.xmlContent.isBlank()) {
          Result.failure(IllegalStateException(strings.xmlUnavailable))
        } else {
          XmlDownloader.saveXmlContentToDevice(
            context = appContext,
            xmlContent = xmlDoc.xmlContent,
            preferredFileName = xmlDoc.fileName.ifBlank { project.xmlFileName.ifBlank { "${project.title}.xml" } },
            onProgress = { pct ->
              controls.update { it.copy(downloadState = DownloadState.Downloading(project.id, pct)) }
            },
          )
        }
      } else {
        XmlDownloader.downloadXmlToDevice(
          context = appContext,
          okHttpClient = repository.okHttpClient,
          url = project.xmlFileUrl,
          preferredFileName = project.xmlFileName.ifBlank { "${project.title}.xml" },
          onProgress = { pct ->
            controls.update { it.copy(downloadState = DownloadState.Downloading(project.id, pct)) }
          },
        )
      }

      result.fold(
        onSuccess = { savedName ->
          controls.update { it.copy(downloadState = DownloadState.Completed(project.id, savedName)) }
          _messages.emit("${strings.xmlDownloadedMsg} $savedName")
          repository.recordDownload(currentUserId, project, "xml")
        },
        onFailure = { err ->
          val msg = err.message ?: strings.xmlUnavailable
          controls.update { it.copy(downloadState = DownloadState.Failed(project.id, msg)) }
          _messages.emit(msg)
        },
      )
    }
  }

  fun openAlightMotionProject(project: Project) {
    val strings = AppStrings.forLanguage(controls.value.language)
    if (project.alightMotionUrl.isBlank()) {
      _messages.tryEmit(strings.alightMotionUnavailable)
      return
    }
    XmlDownloader.openExternalLink(appContext, project.alightMotionUrl).fold(
      onSuccess = {
        viewModelScope.launch {
          repository.recordDownload(currentUserId, project, "alight_motion")
        }
      },
      onFailure = { err ->
        _messages.tryEmit(err.message ?: strings.alightMotionUnavailable)
      },
    )
  }

  fun openPreviewVideoExternal(url: String) {
    XmlDownloader.openExternalLink(appContext, url).onFailure { err ->
      _messages.tryEmit(err.message ?: "Unable to open preview video.")
    }
  }

  // ---------------- Admin Operations ----------------

  fun pickXmlFile(uri: Uri, onLoaded: (fileName: String, xmlContent: String, sizeBytes: Long) -> Unit) {
    viewModelScope.launch {
      controls.update { it.copy(isProcessingMedia = true, mediaStatusLabel = "Reading XML file…") }
      val result = repository.readXmlFromUri(uri)
      controls.update { it.copy(isProcessingMedia = false, mediaStatusLabel = null) }
      result.fold(
        onSuccess = { picked ->
          _messages.emit("XML ready: ${picked.fileName} (${picked.sizeBytes / 1024} KB)")
          onLoaded(picked.fileName, picked.xmlContent, picked.sizeBytes)
        },
        onFailure = { err ->
          _messages.emit(err.message ?: "Could not load XML file.")
        },
      )
    }
  }

  fun pickThumbnailImage(uri: Uri, onCompressed: (base64: String) -> Unit) {
    viewModelScope.launch {
      controls.update { it.copy(isProcessingMedia = true, mediaStatusLabel = "Compressing thumbnail…") }
      val result = repository.compressThumbnailToBase64(uri)
      controls.update { it.copy(isProcessingMedia = false, mediaStatusLabel = null) }
      result.fold(
        onSuccess = { base64 ->
          _messages.emit("Thumbnail attached!")
          onCompressed(base64)
        },
        onFailure = { err ->
          _messages.emit(err.message ?: "Could not process image.")
        },
      )
    }
  }

  fun saveProject(draft: ProjectDraft, onSaved: () -> Unit) {
    viewModelScope.launch {
      controls.update { it.copy(isSavingProject = true) }
      val result = repository.saveProject(currentUserId, draft)
      controls.update { it.copy(isSavingProject = false) }
      result.fold(
        onSuccess = {
          _messages.emit(if (draft.id == null) "Project published!" else "Project updated!")
          onSaved()
        },
        onFailure = { err ->
          _messages.emit(err.message ?: "Failed to save project.")
        },
      )
    }
  }

  fun deleteProject(projectId: String) {
    viewModelScope.launch {
      repository.deleteProject(projectId).fold(
        onSuccess = { _messages.emit("Project deleted.") },
        onFailure = { err -> _messages.emit(err.message ?: "Failed to delete project.") },
      )
    }
  }

  private companion object {
    const val TAG = "MajedifyVM"
  }
}
