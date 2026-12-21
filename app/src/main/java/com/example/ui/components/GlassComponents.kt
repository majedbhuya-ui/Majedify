package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.CategoryDto
import com.example.data.model.ProjectDto
import com.example.ui.i18n.Strings
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.FavouriteRose
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCardFill
import com.example.ui.theme.MajedifyGradients
import com.example.ui.theme.MidnightPurple
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrendingAmber

@Composable
fun GlassSurface(
  modifier: Modifier = Modifier,
  cornerRadius: Int = 20,
  borderBrush: Brush = MajedifyGradients.cardBorder,
  fillColor: Color = GlassCardFill,
  content: @Composable () -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius.dp)
  Box(
    modifier = modifier
      .clip(shape)
      .background(fillColor)
      .border(width = 1.dp, brush = borderBrush, shape = shape),
  ) {
    content()
  }
}

@Composable
fun BrandHeaderBar(
  strings: Strings,
  language: AppLanguage,
  isAdminSignedIn: Boolean,
  onToggleLanguage: () -> Unit,
  onAdminClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(MajedifyGradients.primaryAccent),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Code,
          contentDescription = strings.logoText,
          tint = Color.White,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column {
        Text(
          text = strings.logoText,
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
          ),
          color = TextPrimary,
          maxLines = 1,
        )
        Text(
          text = strings.appBrand,
          style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
          color = SoftLavender,
        )
      }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      Surface(
        onClick = onToggleLanguage,
        shape = RoundedCornerShape(50),
        color = DeepPlum,
        border = BorderStroke(1.dp, GlassBorderSubtle),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("language_toggle_button"),
      ) {
        Text(
          text = if (language == AppLanguage.EN) "বাংলা" else "EN",
          style = MaterialTheme.typography.labelLarge,
          color = BrightCyan,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
      }
      Spacer(modifier = Modifier.width(4.dp))
      IconButton(
        onClick = onAdminClick,
        modifier = Modifier.testTag("header_admin_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.AdminPanelSettings,
          contentDescription = strings.navAdmin,
          tint = if (isAdminSignedIn) BrightCyan else TextSecondary,
          modifier = Modifier.size(24.dp),
        )
      }
    }
  }
}

@Composable
fun GlassSearchBar(
  query: String,
  hint: String,
  onQueryChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  OutlinedTextField(
    value = query,
    onValueChange = onQueryChange,
    singleLine = true,
    placeholder = {
      Text(
        text = hint,
        style = MaterialTheme.typography.bodyMedium,
        color = TextMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    },
    leadingIcon = {
      Icon(
        imageVector = Icons.Filled.Search,
        contentDescription = null,
        tint = SoftLavender,
      )
    },
    trailingIcon = {
      if (query.isNotEmpty()) {
        IconButton(
          onClick = { onQueryChange("") },
          modifier = Modifier.testTag("clear_search_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Clear search",
            tint = TextSecondary,
          )
        }
      }
    },
    shape = RoundedCornerShape(18.dp),
    colors = OutlinedTextFieldDefaults.colors(
      focusedContainerColor = Color(0xCC18102C),
      unfocusedContainerColor = Color(0xAA130C24),
      focusedBorderColor = ElectricViolet,
      unfocusedBorderColor = GlassBorderSubtle,
      focusedTextColor = TextPrimary,
      unfocusedTextColor = TextPrimary,
      cursorColor = BrightCyan,
    ),
    modifier = modifier
      .fillMaxWidth()
      .testTag("search_input"),
  )
}

@Composable
fun CategoryFilterChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bgColor by animateColorAsState(
    targetValue = if (selected) ElectricViolet else Color(0xAA161028),
    label = "chip_bg",
  )
  val borderColor by animateColorAsState(
    targetValue = if (selected) NeonBlue else GlassBorderSubtle,
    label = "chip_border",
  )

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = bgColor,
    border = BorderStroke(1.dp, borderColor),
    modifier = modifier.minimumInteractiveComponentSize(),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = if (selected) Color.White else TextSecondary,
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      maxLines = 1,
    )
  }
}

@Composable
fun GradientActionButton(
  text: String,
  icon: ImageVector,
  brush: Brush,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(52.dp)
      .clip(RoundedCornerShape(16.dp))
      .background(if (enabled) brush else Brush.linearGradient(listOf(Color(0xFF2B243D), Color(0xFF2B243D))))
      .clickable(enabled = enabled, onClick = onClick)
      .padding(horizontal = 16.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (enabled) Color.White else TextMuted,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
        color = if (enabled) Color.White else TextMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun ProjectCard(
  project: ProjectDto,
  category: CategoryDto?,
  language: AppLanguage,
  isFavourite: Boolean,
  strings: Strings,
  onClick: () -> Unit,
  onToggleFavourite: () -> Unit,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
) {
  GlassSurface(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("project_card_${project.id}"),
    cornerRadius = 20,
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(if (compact) 16f / 10f else 16f / 9f)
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

        // Scrim gradient for legibility
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(Color(0x22000000), Color.Transparent, Color(0xCC0D0818)),
              ),
            ),
        )

        // Badges top-left
        Row(
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(10.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (project.isFeatured) {
            BadgePill(text = strings.featuredBadge, color = ElectricViolet, icon = Icons.Filled.Star)
          }
          if (project.isTrending) {
            BadgePill(text = strings.trendingBadge, color = TrendingAmber, icon = Icons.Filled.LocalFireDepartment)
          }
        }

        // Favourite icon button top-right (48dp touch target)
        IconButton(
          onClick = onToggleFavourite,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(4.dp)
            .testTag("fav_button_${project.id}"),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(Color(0x99080412)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
              contentDescription = "Favourite",
              tint = if (isFavourite) FavouriteRose else Color.White,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        // Play indicator if preview video present
        if (project.previewVideoUrl.isNotBlank()) {
          Box(
            modifier = Modifier
              .align(Alignment.Center)
              .size(44.dp)
              .clip(CircleShape)
              .background(Color(0xAA0D0818))
              .border(1.dp, BrightCyan.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = "Preview video",
              tint = BrightCyan,
              modifier = Modifier.size(26.dp),
            )
          }
        }

        // Category badge bottom-left
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = Color(0xCC0B0617),
          border = BorderStroke(1.dp, GlassBorderSubtle),
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(10.dp),
        ) {
          Text(
            text = category?.localizedName(language) ?: project.categorySlug,
            style = MaterialTheme.typography.labelSmall,
            color = SoftLavender,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1,
          )
        }
      }

      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = project.title,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!compact && project.description.isNotBlank()) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = project.description,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Download,
              contentDescription = null,
              tint = BrightCyan,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "${project.downloadCount} ${strings.downloadsLabel}",
              style = MaterialTheme.typography.labelMedium,
              color = TextSecondary,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (project.xmlFileUrl.isNotBlank()) {
              MiniTag("XML", ElectricViolet)
            }
            if (project.alightMotionUrl.isNotBlank()) {
              MiniTag("AM", NeonBlue)
            }
          }
        }
      }
    }
  }
}

@Composable
fun BadgePill(
  text: String,
  color: Color,
  icon: ImageVector? = null,
) {
  Row(
    modifier = Modifier
      .clip(RoundedCornerShape(50))
      .background(color.copy(alpha = 0.88f))
      .padding(horizontal = 8.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(12.dp),
      )
      Spacer(modifier = Modifier.width(3.dp))
    }
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      color = Color.White,
      maxLines = 1,
    )
  }
}

@Composable
fun MiniTag(text: String, color: Color) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(6.dp))
      .background(color.copy(alpha = 0.2f))
      .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
      .padding(horizontal = 7.dp, vertical = 3.dp),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      color = TextPrimary,
    )
  }
}

@Composable
fun EmptyStatePanel(
  title: String,
  body: String,
  modifier: Modifier = Modifier,
  actionText: String? = null,
  onAction: (() -> Unit)? = null,
) {
  GlassSurface(
    modifier = modifier.fillMaxWidth(),
    cornerRadius = 24,
    fillColor = MidnightPurple.copy(alpha = 0.88f),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_empty_presets_1797857435476),
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(132.dp)
          .clip(RoundedCornerShape(20.dp)),
      )
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        color = TextPrimary,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = body,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
      if (!actionText.isNullOrBlank() && onAction != null) {
        Spacer(modifier = Modifier.height(16.dp))
        Button(
          onClick = onAction,
          colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
          shape = RoundedCornerShape(14.dp),
          contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        ) {
          Text(text = actionText, color = Color.White, style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
fun SupabaseSetupBanner(
  strings: Strings,
  modifier: Modifier = Modifier,
) {
  GlassSurface(
    modifier = modifier.fillMaxWidth(),
    cornerRadius = 20,
    borderBrush = Brush.linearGradient(listOf(TrendingAmber.copy(alpha = 0.7f), ElectricViolet.copy(alpha = 0.5f))),
    fillColor = Color(0xCC1C1229),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(TrendingAmber.copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.CloudOff,
          contentDescription = null,
          tint = TrendingAmber,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column {
        Text(
          text = strings.setupRequiredTitle,
          style = MaterialTheme.typography.titleSmall,
          color = TrendingAmber,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = strings.setupRequiredBody,
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
        )
      }
    }
  }
}
