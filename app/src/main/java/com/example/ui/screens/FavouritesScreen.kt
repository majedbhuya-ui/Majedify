package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ProjectDto
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ProjectCard
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MajedifyUiState

@Composable
fun FavouritesScreen(
  uiState: MajedifyUiState,
  onProjectClick: (ProjectDto) -> Unit,
  onToggleFavourite: (String) -> Unit,
  onBrowseClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = AppStrings.forLanguage(uiState.language)
  val savedProjects = uiState.favouriteProjects

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("favourites_screen"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = strings.navFavourites,
        style = MaterialTheme.typography.displaySmall,
        color = TextPrimary,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "${savedProjects.size} ${strings.navFavourites.lowercase()}",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
    }

    if (savedProjects.isEmpty()) {
      item {
        EmptyStatePanel(
          title = strings.noFavouritesTitle,
          body = strings.noFavouritesBody,
          actionText = strings.navHome,
          onAction = onBrowseClick,
        )
      }
    } else {
      items(savedProjects, key = { it.id }) { project ->
        ProjectCard(
          project = project,
          category = uiState.categoryFor(project.categorySlug),
          language = uiState.language,
          isFavourite = true,
          strings = strings,
          onClick = { onProjectClick(project) },
          onToggleFavourite = { onToggleFavourite(project.id) },
        )
      }
    }
  }
}
