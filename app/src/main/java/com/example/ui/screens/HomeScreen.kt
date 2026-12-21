package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ProjectDto
import com.example.ui.components.BrandHeaderBar
import com.example.ui.components.CategoryFilterChip
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassSearchBar
import com.example.ui.components.GlassSurface
import com.example.ui.components.ProjectCard
import com.example.ui.components.SupabaseSetupBanner
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MajedifyGradients
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrendingAmber
import com.example.ui.viewmodel.MajedifyUiState

@Composable
fun HomeScreen(
  uiState: MajedifyUiState,
  onToggleLanguage: () -> Unit,
  onAdminClick: () -> Unit,
  onSearchChange: (String) -> Unit,
  onSelectCategory: (String?) -> Unit,
  onSeeAllCategories: () -> Unit,
  onProjectClick: (ProjectDto) -> Unit,
  onToggleFavourite: (String) -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = AppStrings.forLanguage(uiState.language)
  val isFiltering = uiState.searchQuery.isNotBlank() || uiState.selectedCategorySlug != null

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("home_screen"),
    contentPadding = PaddingValues(bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      BrandHeaderBar(
        strings = strings,
        language = uiState.language,
        isAdminSignedIn = uiState.isAdminSignedIn,
        onToggleLanguage = onToggleLanguage,
        onAdminClick = onAdminClick,
      )
    }

    // Hero Showcase Banner
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .height(176.dp)
          .clip(RoundedCornerShape(24.dp))
          .background(MajedifyGradients.featuredGlow),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_hero_preset_hub_1797857434950),
          contentDescription = strings.heroTagline,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.horizontalGradient(
                colors = listOf(Color(0xEE080314), Color(0xAA0C061A), Color(0x2205030A)),
              ),
            ),
        )
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = strings.logoText,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = BrightCyan,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = strings.heroTagline,
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = strings.heroSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = SoftLavender,
            modifier = Modifier.fillMaxWidth(0.76f),
          )
        }
      }
    }

    // Search bar
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        GlassSearchBar(
          query = uiState.searchQuery,
          hint = strings.searchHint,
          onQueryChange = onSearchChange,
          modifier = Modifier.weight(1f),
        )
        if (uiState.isSupabaseConfigured) {
          Spacer(modifier = Modifier.width(4.dp))
          IconButton(
            onClick = onRefresh,
            modifier = Modifier.testTag("refresh_projects_button"),
          ) {
            if (uiState.isRefreshing) {
              CircularProgressIndicator(
                color = BrightCyan,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp),
              )
            } else {
              Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = strings.retry,
                tint = SoftLavender,
              )
            }
          }
        }
      }
    }

    // Category Quick Strip
    item {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item {
          CategoryFilterChip(
            label = strings.allCategories,
            selected = uiState.selectedCategorySlug == null,
            onClick = { onSelectCategory(null) },
            modifier = Modifier.testTag("chip_cat_all"),
          )
        }
        items(uiState.categories, key = { it.slug }) { category ->
          CategoryFilterChip(
            label = category.localizedName(uiState.language),
            selected = uiState.selectedCategorySlug == category.slug,
            onClick = {
              onSelectCategory(if (uiState.selectedCategorySlug == category.slug) null else category.slug)
            },
            modifier = Modifier.testTag("chip_cat_${category.slug}"),
          )
        }
      }
    }

    // Honest Supabase setup banner if credentials are missing
    if (!uiState.isSupabaseConfigured) {
      item {
        SupabaseSetupBanner(
          strings = strings,
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }
    }

    // Loading State
    if (uiState.isLoading) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(color = ElectricViolet)
        }
      }
    } else if (uiState.errorMessage != null && uiState.projects.isEmpty()) {
      item {
        EmptyStatePanel(
          title = strings.retry,
          body = uiState.errorMessage,
          actionText = strings.retry,
          onAction = onRefresh,
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }
    } else if (uiState.projects.isEmpty()) {
      item {
        EmptyStatePanel(
          title = strings.noProjectsTitle,
          body = strings.noProjectsBody,
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }
    } else if (isFiltering) {
      // Filtered Search / Category view
      if (uiState.filteredProjects.isEmpty()) {
        item {
          EmptyStatePanel(
            title = strings.noSearchMatches,
            body = strings.searchHint,
            actionText = strings.allCategories,
            onAction = {
              onSearchChange("")
              onSelectCategory(null)
            },
            modifier = Modifier.padding(horizontal = 16.dp),
          )
        }
      } else {
        items(uiState.filteredProjects, key = { it.id }) { project ->
          AnimatedVisibility(visible = true, enter = fadeIn()) {
            ProjectCard(
              project = project,
              category = uiState.categoryFor(project.categorySlug),
              language = uiState.language,
              isFavourite = project.id in uiState.favouriteIds,
              strings = strings,
              onClick = { onProjectClick(project) },
              onToggleFavourite = { onToggleFavourite(project.id) },
              modifier = Modifier.padding(horizontal = 16.dp),
            )
          }
        }
      }
    } else {
      // Featured Projects Rail
      item {
        SectionHeader(
          title = strings.featuredTitle,
          icon = Icons.Filled.Star,
          iconTint = ElectricViolet,
          actionLabel = strings.seeAll,
          onAction = onSeeAllCategories,
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(uiState.featuredProjects, key = { "feat_${it.id}" }) { project ->
            ProjectCard(
              project = project,
              category = uiState.categoryFor(project.categorySlug),
              language = uiState.language,
              isFavourite = project.id in uiState.favouriteIds,
              strings = strings,
              compact = true,
              onClick = { onProjectClick(project) },
              onToggleFavourite = { onToggleFavourite(project.id) },
              modifier = Modifier.width(272.dp),
            )
          }
        }
      }

      // Trending Projects Row
      if (uiState.trendingProjects.isNotEmpty()) {
        item {
          SectionHeader(
            title = strings.trendingTitle,
            icon = Icons.Filled.LocalFireDepartment,
            iconTint = TrendingAmber,
            actionLabel = null,
            onAction = null,
          )
          Spacer(modifier = Modifier.height(10.dp))
          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(uiState.trendingProjects, key = { "trend_${it.id}" }) { project ->
              GlassSurface(
                modifier = Modifier
                  .width(204.dp)
                  .clickable { onProjectClick(project) },
                cornerRadius = 16,
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Text(
                    text = uiState.categoryFor(project.categorySlug)?.localizedName(uiState.language)
                      ?: project.categorySlug,
                    style = MaterialTheme.typography.labelSmall,
                    color = BrightCyan,
                    maxLines = 1,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = "${project.downloadCount} ${strings.downloadsLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                  )
                }
              }
            }
          }
        }
      }

      // Latest Uploads Section
      item {
        SectionHeader(
          title = strings.latestTitle,
          icon = null,
          iconTint = BrightCyan,
          actionLabel = null,
          onAction = null,
        )
      }

      items(uiState.projects, key = { "latest_${it.id}" }) { project ->
        ProjectCard(
          project = project,
          category = uiState.categoryFor(project.categorySlug),
          language = uiState.language,
          isFavourite = project.id in uiState.favouriteIds,
          strings = strings,
          onClick = { onProjectClick(project) },
          onToggleFavourite = { onToggleFavourite(project.id) },
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }
    }
  }
}

@Composable
private fun SectionHeader(
  title: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector?,
  iconTint: Color,
  actionLabel: String?,
  onAction: (() -> Unit)?,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
      }
      Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        color = TextPrimary,
      )
    }
    if (!actionLabel.isNullOrBlank() && onAction != null) {
      TextButton(onClick = onAction) {
        Text(
          text = actionLabel,
          style = MaterialTheme.typography.labelLarge,
          color = BrightCyan,
        )
      }
    }
  }
}
