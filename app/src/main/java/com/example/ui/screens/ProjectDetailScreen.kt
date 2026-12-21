package com.example.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DownloadState
import com.example.data.model.ProjectDto
import com.example.ui.components.BadgePill
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassSurface
import com.example.ui.components.GradientActionButton
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.FavouriteRose
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.MajedifyGradients
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrendingAmber
import com.example.ui.viewmodel.MajedifyUiState
import com.example.util.XmlDownloader

@Composable
fun ProjectDetailScreen(
  project: ProjectDto?,
  uiState: MajedifyUiState,
  onBack: () -> Unit,
  onToggleFavourite: (String) -> Unit,
  onDownloadXml: (ProjectDto) -> Unit,
  onOpenAlightMotion: (ProjectDto) -> Unit,
  onOpenExternalVideo: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = AppStrings.forLanguage(uiState.language)
  val context = LocalContext.current

  if (project == null) {
    Column(
      modifier = modifier
        .fillMaxSize()
        .padding(16.dp),
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
      }
      Spacer(modifier = Modifier.height(24.dp))
      EmptyStatePanel(
        title = strings.projectNotFound,
        body = strings.noProjectsBody,
        actionText = strings.back,
        onAction = onBack,
      )
    }
    return
  }

  val isFav = project.id in uiState.favouriteIds
  val category = uiState.categoryFor(project.categorySlug)
  val downloadState = uiState.downloadState
  val isDownloadingThis = downloadState is DownloadState.Downloading && downloadState.projectId == project.id
  val isCompletedThis = downloadState is DownloadState.Completed && downloadState.projectId == project.id
  var showInlineVideo by remember(project.id) { mutableStateOf(false) }
  var isVideoBuffering by remember(project.id) { mutableStateOf(false) }
  val isDirectVideo = XmlDownloader.isDirectPlayableVideoUrl(project.previewVideoUrl)

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("project_detail_screen"),
    contentPadding = PaddingValues(bottom = 36.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Top bar overlay + Thumbnail hero
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(16f / 10f)
          .background(DeepPlum),
      ) {
        if (project.thumbnailUrl.isNotBlank()) {
          AsyncImage(
            model = project.thumbnailUrl,
            contentDescription = project.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Image(
            painter = painterResource(id = R.drawable.img_hero_preset_hub_1797857434950),
            contentDescription = project.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }

        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(Color(0x9905030A), Color.Transparent, Color(0xEE05030A)),
              ),
            ),
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onBack,
            modifier = Modifier
              .clip(CircleShape)
              .background(Color(0x880B0617))
              .testTag("detail_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = strings.back,
              tint = Color.White,
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(
              onClick = {
                XmlDownloader.shareProject(
                  context = context,
                  title = project.title,
                  alightMotionUrl = project.alightMotionUrl,
                  xmlUrl = project.xmlFileUrl,
                )
              },
              modifier = Modifier
                .clip(CircleShape)
                .background(Color(0x880B0617))
                .testTag("detail_share_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = strings.shareBtn,
                tint = Color.White,
              )
            }
            IconButton(
              onClick = { onToggleFavourite(project.id) },
              modifier = Modifier
                .clip(CircleShape)
                .background(Color(0x880B0617))
                .testTag("detail_fav_button"),
            ) {
              Icon(
                imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = strings.navFavourites,
                tint = if (isFav) FavouriteRose else Color.White,
              )
            }
          }
        }

        Row(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          BadgePill(
            text = category?.localizedName(uiState.language) ?: project.categorySlug,
            color = ElectricViolet,
          )
          if (project.isFeatured) {
            BadgePill(text = strings.featuredBadge, color = NeonBlue)
          }
          if (project.isTrending) {
            BadgePill(text = strings.trendingBadge, color = TrendingAmber)
          }
        }
      }
    }

    // Title & Download count
    item {
      Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
          text = project.title,
          style = MaterialTheme.typography.displaySmall,
          color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Download,
              contentDescription = null,
              tint = BrightCyan,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "${project.downloadCount} ${strings.downloadsLabel}",
              style = MaterialTheme.typography.labelLarge,
              color = BrightCyan,
            )
          }
          if (project.xmlFileName.isNotBlank()) {
            Text(
              text = project.xmlFileName,
              style = MaterialTheme.typography.labelSmall,
              color = SoftLavender,
              maxLines = 1,
            )
          }
        }
      }
    }

    // Primary Actions: SEPARATE XML Download & Alight Motion Import Link
    item {
      GlassSurface(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        cornerRadius = 22,
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          val hasXml = project.xmlFileUrl.isNotBlank()
          val hasAm = project.alightMotionUrl.isNotBlank()

          GradientActionButton(
            text = when {
              isDownloadingThis -> "${strings.downloadingXml} ${downloadState.progressPercent}%"
              hasXml -> strings.downloadXmlBtn
              else -> strings.xmlUnavailable
            },
            icon = if (hasXml) Icons.Filled.Download else Icons.Filled.LinkOff,
            brush = MajedifyGradients.xmlButton,
            enabled = hasXml && !isDownloadingThis,
            onClick = { onDownloadXml(project) },
            modifier = Modifier.testTag("download_xml_button"),
          )

          if (isDownloadingThis) {
            LinearProgressIndicator(
              progress = { (downloadState.progressPercent / 100f).coerceIn(0f, 1f) },
              color = BrightCyan,
              trackColor = DeepPlum,
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            )
          }
          if (isCompletedThis) {
            Text(
              text = "${strings.xmlDownloadedMsg} ${downloadState.savedFileName}",
              style = MaterialTheme.typography.labelMedium,
              color = SuccessEmerald,
            )
          }

          GradientActionButton(
            text = if (hasAm) strings.openAlightMotionBtn else strings.alightMotionUnavailable,
            icon = if (hasAm) Icons.AutoMirrored.Filled.OpenInNew else Icons.Filled.LinkOff,
            brush = MajedifyGradients.alightMotionButton,
            enabled = hasAm,
            onClick = { onOpenAlightMotion(project) },
            modifier = Modifier.testTag("open_alight_motion_button"),
          )

          Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(top = 2.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Info,
              contentDescription = null,
              tint = TextMuted,
              modifier = Modifier
                .size(16.dp)
                .padding(top = 2.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = strings.linkSeparationNote,
              style = MaterialTheme.typography.bodySmall,
              color = TextMuted,
            )
          }
        }
      }
    }

    // Preview Video Section
    item {
      Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
          text = strings.previewVideoTitle,
          style = MaterialTheme.typography.headlineSmall,
          color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(10.dp))
        GlassSurface(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 20,
        ) {
          when {
            project.previewVideoUrl.isBlank() -> {
              Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = TextMuted)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                  text = strings.noPreviewVideo,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                )
              }
            }
            isDirectVideo && showInlineVideo -> {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .aspectRatio(16f / 9f)
                  .background(Color.Black),
                contentAlignment = Alignment.Center,
              ) {
                AndroidView(
                  factory = { ctx ->
                    VideoView(ctx).apply {
                      val controller = MediaController(ctx)
                      controller.setAnchorView(this)
                      setMediaController(controller)
                      setVideoURI(Uri.parse(project.previewVideoUrl))
                      isVideoBuffering = true
                      setOnPreparedListener { mp ->
                        isVideoBuffering = false
                        mp.isLooping = true
                        start()
                      }
                      setOnErrorListener { _, _, _ ->
                        isVideoBuffering = false
                        false
                      }
                    }
                  },
                  modifier = Modifier.fillMaxSize(),
                )
                if (isVideoBuffering) {
                  CircularProgressIndicator(color = BrightCyan)
                }
              }
            }
            isDirectVideo -> {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .aspectRatio(16f / 9f)
                  .background(DeepPlum)
                  .clickable { showInlineVideo = true }
                  .testTag("play_preview_video_button"),
                contentAlignment = Alignment.Center,
              ) {
                if (project.thumbnailUrl.isNotBlank()) {
                  AsyncImage(
                    model = project.thumbnailUrl,
                    contentDescription = strings.previewVideoTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                  Box(modifier = Modifier.fillMaxSize().background(Color(0x6605030A)))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Box(
                    modifier = Modifier
                      .size(64.dp)
                      .clip(CircleShape)
                      .background(MajedifyGradients.primaryAccent),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.PlayArrow,
                      contentDescription = strings.openExternalVideo,
                      tint = Color.White,
                      modifier = Modifier.size(36.dp),
                    )
                  }
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = strings.openExternalVideo,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                  )
                }
              }
            }
            else -> {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = BrightCyan)
                  Spacer(modifier = Modifier.width(10.dp))
                  Text(
                    text = project.previewVideoUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                  onClick = { onOpenExternalVideo(project.previewVideoUrl) },
                  border = BorderStroke(1.dp, GlassBorderSubtle),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.testTag("open_external_video_button"),
                ) {
                  Text(
                    text = strings.openExternalVideo,
                    color = BrightCyan,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                  )
                }
              }
            }
          }
        }
      }
    }

    // Description Section
    item {
      Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
          text = strings.descriptionTitle,
          style = MaterialTheme.typography.headlineSmall,
          color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        GlassSurface(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 18,
        ) {
          Text(
            text = project.description.ifBlank { strings.descriptionTitle },
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    }
  }
}
