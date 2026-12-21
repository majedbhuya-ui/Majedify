package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ProjectDto
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ProjectCard
import com.example.ui.components.SupabaseSetupBanner
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.MajedifyGradients
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MajedifyUiState

@Composable
fun CategoriesScreen(
  uiState: MajedifyUiState,
  onSelectCategory: (String?) -> Unit,
  onProjectClick: (ProjectDto) -> Unit,
  onToggleFavourite: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = AppStrings.forLanguage(uiState.language)
  val selectedSlug = uiState.selectedCategorySlug
  val categoryProjects = if (selectedSlug == null) {
    uiState.projects
  } else {
    uiState.projects.filter { it.categorySlug == selectedSlug }
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("categories_screen"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = strings.navCategories,
        style = MaterialTheme.typography.displaySmall,
        color = TextPrimary,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = strings.heroSubtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
    }

    // 2-column vibrant glass category grid
    item {
      val rows = uiState.categories.chunked(2)
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEachIndexed { rowIdx, pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            pair.forEachIndexed { colIdx, category ->
              val index = rowIdx * 2 + colIdx
              val accent = MajedifyGradients.categoryAccents[index % MajedifyGradients.categoryAccents.size]
              val count = uiState.projects.count { it.categorySlug == category.slug }
              val isSelected = selectedSlug == category.slug

              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(92.dp)
                  .clip(RoundedCornerShape(18.dp))
                  .background(
                    Brush.linearGradient(
                      colors = if (isSelected) {
                        listOf(accent.first.copy(alpha = 0.55f), accent.second.copy(alpha = 0.4f))
                      } else {
                        listOf(Color(0xCC19112E), Color(0xAA100B1E))
                      },
                    ),
                  )
                  .border(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) accent.second else accent.first.copy(alpha = 0.38f),
                    shape = RoundedCornerShape(18.dp),
                  )
                  .clickable {
                    onSelectCategory(if (isSelected) null else category.slug)
                  }
                  .padding(14.dp)
                  .testTag("category_card_${category.slug}"),
              ) {
                Column(
                  modifier = Modifier.fillMaxSize(),
                  verticalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = iconForCategory(category.slug),
                      contentDescription = category.localizedName(uiState.language),
                      tint = accent.second,
                      modifier = Modifier.size(22.dp),
                    )
                    Text(
                      text = count.toString(),
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = TextSecondary,
                    )
                  }
                  Text(
                    text = category.localizedName(uiState.language),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                  )
                }
              }
            }
            if (pair.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }
    }

    if (!uiState.isSupabaseConfigured) {
      item {
        SupabaseSetupBanner(strings = strings)
      }
    } else if (categoryProjects.isEmpty()) {
      item {
        EmptyStatePanel(
          title = strings.noProjectsTitle,
          body = strings.noProjectsBody,
          actionText = if (selectedSlug != null) strings.allCategories else null,
          onAction = if (selectedSlug != null) { { onSelectCategory(null) } } else null,
        )
      }
    } else {
      item {
        val headerLabel = selectedSlug?.let { uiState.categoryFor(it)?.localizedName(uiState.language) }
          ?: strings.allCategories
        Text(
          text = headerLabel,
          style = MaterialTheme.typography.headlineSmall,
          color = TextPrimary,
          modifier = Modifier.padding(top = 6.dp),
        )
      }
      items(categoryProjects, key = { it.id }) { project ->
        ProjectCard(
          project = project,
          category = uiState.categoryFor(project.categorySlug),
          language = uiState.language,
          isFavourite = project.id in uiState.favouriteIds,
          strings = strings,
          onClick = { onProjectClick(project) },
          onToggleFavourite = { onToggleFavourite(project.id) },
        )
      }
    }
  }
}

private fun iconForCategory(slug: String): ImageVector = when (slug) {
  "shake-effect" -> Icons.Filled.BlurOn
  "velocity" -> Icons.Filled.Speed
  "lyrics" -> Icons.Filled.GraphicEq
  "trending" -> Icons.Filled.LocalFireDepartment
  "presets" -> Icons.Filled.Tune
  "transitions" -> Icons.Filled.SwapHoriz
  else -> Icons.Filled.AutoAwesome
}
