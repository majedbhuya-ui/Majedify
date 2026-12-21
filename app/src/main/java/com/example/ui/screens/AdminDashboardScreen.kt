package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ProjectDto
import com.example.ui.components.BadgePill
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassSurface
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrendingAmber
import com.example.ui.viewmodel.MajedifyUiState

@Composable
fun AdminDashboardScreen(
  uiState: MajedifyUiState,
  onNewProject: () -> Unit,
  onEditProject: (ProjectDto) -> Unit,
  onDeleteProject: (String) -> Unit,
  onRefresh: () -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = AppStrings.forLanguage(uiState.language)
  var pendingDelete by remember { mutableStateOf<ProjectDto?>(null) }
  val stats = uiState.dashboardStats

  Scaffold(
    modifier = modifier
      .fillMaxSize()
      .testTag("admin_dashboard_screen"),
    containerColor = Color.Transparent,
    floatingActionButton = {
      FloatingActionButton(
        onClick = onNewProject,
        containerColor = ElectricViolet,
        contentColor = Color.White,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.testTag("admin_new_project_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = strings.newProjectBtn)
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.dashboardTitle,
              style = MaterialTheme.typography.displaySmall,
              color = TextPrimary,
            )
            Text(
              text = uiState.adminSession?.email.orEmpty(),
              style = MaterialTheme.typography.labelSmall,
              color = BrightCyan,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Row {
            IconButton(onClick = onRefresh, modifier = Modifier.testTag("admin_refresh_button")) {
              Icon(Icons.Filled.Refresh, contentDescription = strings.retry, tint = SoftLavender)
            }
            IconButton(onClick = onSignOut, modifier = Modifier.testTag("admin_sign_out_button")) {
              Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.signOutBtn, tint = DangerRed)
            }
          }
        }
      }

      // Stats Overview Grid
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            StatTile(strings.statTotalProjects, stats.totalProjects.toString(), ElectricViolet, Modifier.weight(1f))
            StatTile(strings.statPublished, stats.publishedProjects.toString(), SuccessEmerald, Modifier.weight(1f))
            StatTile(strings.statTotalDownloads, stats.totalDownloads.toString(), BrightCyan, Modifier.weight(1f))
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            StatTile(strings.statXmlDownloads, stats.xmlDownloads.toString(), NeonBlue, Modifier.weight(1f))
            StatTile(strings.statAmOpens, stats.alightMotionOpens.toString(), TrendingAmber, Modifier.weight(1f))
          }
        }
      }

      // Downloads by Category Bar Chart (Canvas)
      item {
        GlassSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 20) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = strings.categoryStatsTitle,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            val maxVal = (stats.downloadsByCategory.values.maxOrNull() ?: 1L).coerceAtLeast(1L)
            uiState.categories.forEach { cat ->
              val value = stats.downloadsByCategory[cat.slug] ?: 0L
              val fraction = (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
              Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = cat.localizedName(uiState.language),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                  )
                  Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                  )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Canvas(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                ) {
                  drawRoundRect(
                    color = DeepPlum,
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                  )
                  if (fraction > 0f) {
                    drawRoundRect(
                      brush = Brush.horizontalGradient(listOf(ElectricViolet, BrightCyan)),
                      topLeft = Offset.Zero,
                      size = Size(size.width * fraction, size.height),
                      cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                  }
                }
              }
            }
          }
        }
      }

      if (uiState.isAdminLoading) {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 32.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(color = BrightCyan)
          }
        }
      } else if (uiState.adminProjects.isEmpty()) {
        item {
          EmptyStatePanel(
            title = strings.noProjectsTitle,
            body = strings.authorizedOnlyNote,
            actionText = strings.newProjectBtn,
            onAction = onNewProject,
          )
        }
      } else {
        items(uiState.adminProjects, key = { it.id }) { project ->
          GlassSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 18) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  BadgePill(
                    text = if (project.isPublished) strings.publishedBadge else strings.draftBadge,
                    color = if (project.isPublished) SuccessEmerald else TrendingAmber,
                  )
                  Text(
                    text = uiState.categoryFor(project.categorySlug)?.localizedName(uiState.language)
                      ?: project.categorySlug,
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftLavender,
                  )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = project.title,
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "${project.downloadCount} ${strings.downloadsLabel}",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextMuted,
                )
              }
              Spacer(modifier = Modifier.width(4.dp))
              IconButton(
                onClick = { onEditProject(project) },
                modifier = Modifier.testTag("admin_edit_${project.id}"),
              ) {
                Icon(Icons.Filled.Edit, contentDescription = strings.editProjectTitle, tint = BrightCyan)
              }
              IconButton(
                onClick = { pendingDelete = project },
                modifier = Modifier.testTag("admin_delete_${project.id}"),
              ) {
                Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = DangerRed)
              }
            }
          }
        }
      }
    }
  }

  pendingDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      title = { Text(strings.deleteConfirmTitle) },
      text = { Text("${strings.deleteConfirmBody}\n\n${target.title}") },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteProject(target.id)
            pendingDelete = null
          },
        ) {
          Text(strings.delete, color = DangerRed)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDelete = null }) {
          Text(strings.cancel, color = SoftLavender)
        }
      },
    )
  }
}

@Composable
private fun StatTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  GlassSurface(
    modifier = modifier,
    cornerRadius = 16,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Box(
        modifier = Modifier
          .size(width = 24.dp, height = 4.dp)
          .clip(RoundedCornerShape(50))
          .background(accent),
      )
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium,
        color = TextPrimary,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
        maxLines = 1,
      )
    }
  }
}
