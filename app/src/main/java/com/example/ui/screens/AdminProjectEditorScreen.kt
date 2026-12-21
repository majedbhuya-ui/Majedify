package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Project
import com.example.data.model.ProjectDraft
import com.example.ui.components.CategoryFilterChip
import com.example.ui.components.GlassSurface
import com.example.ui.components.GradientActionButton
import com.example.ui.components.ProjectThumbnailImage
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.MajedifyGradients
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MajedifyUiState

@Composable
fun AdminProjectEditorScreen(
  existingProject: Project?,
  uiState: MajedifyUiState,
  onPickXml: (android.net.Uri, (fileName: String, content: String, sizeBytes: Long) -> Unit) -> Unit,
  onPickThumbnail: (android.net.Uri, (base64: String) -> Unit) -> Unit,
  onSave: (ProjectDraft) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = AppStrings.forLanguage(uiState.language)

  var title by remember(existingProject?.id) { mutableStateOf(existingProject?.title.orEmpty()) }
  var description by remember(existingProject?.id) { mutableStateOf(existingProject?.description.orEmpty()) }
  var categorySlug by remember(existingProject?.id) {
    mutableStateOf(existingProject?.categorySlug ?: "shake-effect")
  }
  var thumbnailUrl by remember(existingProject?.id) { mutableStateOf(existingProject?.thumbnailUrl.orEmpty()) }
  var thumbnailBase64 by remember(existingProject?.id) { mutableStateOf(existingProject?.thumbnailBase64.orEmpty()) }
  var previewVideoUrl by remember(existingProject?.id) { mutableStateOf(existingProject?.previewVideoUrl.orEmpty()) }
  var xmlFileUrl by remember(existingProject?.id) { mutableStateOf(existingProject?.xmlFileUrl.orEmpty()) }
  var xmlFileName by remember(existingProject?.id) { mutableStateOf(existingProject?.xmlFileName.orEmpty()) }
  var hasEmbeddedXml by remember(existingProject?.id) { mutableStateOf(existingProject?.hasEmbeddedXml ?: false) }
  var pendingXmlContent by remember(existingProject?.id) { mutableStateOf<String?>(null) }
  var pendingXmlSize by remember(existingProject?.id) { mutableLongStateOf(0L) }
  var alightMotionUrl by remember(existingProject?.id) { mutableStateOf(existingProject?.alightMotionUrl.orEmpty()) }
  var featured by remember(existingProject?.id) { mutableStateOf(existingProject?.featured ?: false) }
  var trending by remember(existingProject?.id) { mutableStateOf(existingProject?.trending ?: false) }
  var published by remember(existingProject?.id) { mutableStateOf(existingProject?.published ?: true) }

  // Zero-permission SAF picker for real .xml preset files (stored directly in Firestore!)
  val xmlPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      onPickXml(uri) { fileName, content, sizeBytes ->
        xmlFileName = fileName
        pendingXmlContent = content
        pendingXmlSize = sizeBytes
        hasEmbeddedXml = true
      }
    }
  }

  // Zero-permission Android Photo Picker for thumbnails (compressed & stored in Firestore!)
  val thumbPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onPickThumbnail(uri) { base64 ->
        thumbnailBase64 = base64
      }
    }
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("admin_editor_screen"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (existingProject == null) strings.newProjectBtn else strings.editProjectTitle,
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
        )
      }
    }

    if (uiState.isProcessingMedia) {
      item {
        GlassSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 16) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(
              text = uiState.mediaStatusLabel ?: strings.uploading,
              style = MaterialTheme.typography.labelLarge,
              color = BrightCyan,
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
              color = BrightCyan,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }
    }

    item {
      GlassSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 20) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          EditorField(title, { title = it }, strings.fieldTitle, "editor_title_input")
          EditorField(description, { description = it }, strings.fieldDescription, "editor_desc_input", singleLine = false)

          Text(
            text = strings.fieldCategory,
            style = MaterialTheme.typography.labelLarge,
            color = SoftLavender,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(uiState.categories, key = { it.slug }) { category ->
              CategoryFilterChip(
                label = category.localizedName(uiState.language),
                selected = categorySlug == category.slug,
                onClick = { categorySlug = category.slug },
              )
            }
          }
        }
      }
    }

    // Real XML Upload & Thumbnail Picker
    item {
      GlassSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 20) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = { xmlPicker.launch(arrayOf("application/xml", "text/xml", "*/*")) },
            enabled = !uiState.isProcessingMedia,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("editor_upload_xml_button"),
          ) {
            Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = BrightCyan)
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.uploadXmlBtn, color = BrightCyan)
          }

          if (pendingXmlContent != null || (hasEmbeddedXml && xmlFileName.isNotBlank())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessEmerald)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (pendingXmlSize > 0) "$xmlFileName (${pendingXmlSize / 1024} KB)" else xmlFileName,
                style = MaterialTheme.typography.bodySmall,
                color = SuccessEmerald,
              )
            }
          }

          EditorField(xmlFileUrl, { xmlFileUrl = it }, strings.fieldXmlUrl, "editor_xml_input")

          OutlinedButton(
            onClick = {
              thumbPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            enabled = !uiState.isProcessingMedia,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("editor_upload_thumb_button"),
          ) {
            Icon(Icons.Filled.Image, contentDescription = null, tint = SoftLavender)
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.uploadThumbBtn, color = SoftLavender)
          }

          if (thumbnailBase64.isNotBlank() || thumbnailUrl.isNotBlank()) {
            ProjectThumbnailImage(
              thumbnailUrl = thumbnailUrl,
              thumbnailBase64 = thumbnailBase64,
              contentDescription = title,
              modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp)),
            )
          }

          EditorField(thumbnailUrl, { thumbnailUrl = it }, strings.fieldThumbUrl, "editor_thumb_input")
          EditorField(previewVideoUrl, { previewVideoUrl = it }, strings.fieldVideoUrl, "editor_video_input")
          EditorField(alightMotionUrl, { alightMotionUrl = it }, strings.fieldAlightUrl, "editor_am_input")
        }
      }
    }

    item {
      GlassSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 20) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          FlagRow(strings.switchPublished, published) { published = it }
          FlagRow(strings.switchFeatured, featured) { featured = it }
          FlagRow(strings.switchTrending, trending) { trending = it }
        }
      }
    }

    item {
      GradientActionButton(
        text = if (uiState.isSavingProject) strings.uploading else strings.save,
        icon = Icons.Filled.Save,
        brush = MajedifyGradients.primaryAccent,
        enabled = !uiState.isSavingProject && !uiState.isProcessingMedia && title.isNotBlank(),
        onClick = {
          onSave(
            ProjectDraft(
              id = existingProject?.id,
              title = title,
              description = description,
              categorySlug = categorySlug,
              thumbnailUrl = thumbnailUrl,
              thumbnailBase64 = thumbnailBase64,
              previewVideoUrl = previewVideoUrl,
              xmlFileUrl = xmlFileUrl,
              xmlFileName = xmlFileName,
              hasEmbeddedXml = hasEmbeddedXml,
              pendingXmlContent = pendingXmlContent,
              pendingXmlSizeBytes = pendingXmlSize,
              alightMotionUrl = alightMotionUrl,
              featured = featured,
              trending = trending,
              published = published,
            ),
          )
        },
        modifier = Modifier.testTag("editor_save_button"),
      )
      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Composable
private fun EditorField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  testTag: String,
  singleLine: Boolean = true,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    singleLine = singleLine,
    minLines = if (singleLine) 1 else 3,
    shape = RoundedCornerShape(14.dp),
    colors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = ElectricViolet,
      unfocusedBorderColor = GlassBorderSubtle,
      focusedTextColor = TextPrimary,
      unfocusedTextColor = TextPrimary,
      focusedLabelColor = SoftLavender,
      unfocusedLabelColor = TextMuted,
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag),
  )
}

@Composable
private fun FlagRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedTrackColor = ElectricViolet,
        checkedThumbColor = BrightCyan,
      ),
    )
  }
}
