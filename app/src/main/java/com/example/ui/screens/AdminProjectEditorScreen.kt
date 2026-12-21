package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VideoFile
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ProjectDraft
import com.example.data.model.ProjectDto
import com.example.ui.components.CategoryFilterChip
import com.example.ui.components.GlassSurface
import com.example.ui.components.GradientActionButton
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.MajedifyGradients
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MajedifyUiState

@Composable
fun AdminProjectEditorScreen(
  existingProject: ProjectDto?,
  uiState: MajedifyUiState,
  onUploadXml: (android.net.Uri, (String, String) -> Unit) -> Unit,
  onUploadThumbnail: (android.net.Uri, (String) -> Unit) -> Unit,
  onUploadVideo: (android.net.Uri, (String) -> Unit) -> Unit,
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
  var previewVideoUrl by remember(existingProject?.id) { mutableStateOf(existingProject?.previewVideoUrl.orEmpty()) }
  var xmlFileUrl by remember(existingProject?.id) { mutableStateOf(existingProject?.xmlFileUrl.orEmpty()) }
  var xmlFileName by remember(existingProject?.id) { mutableStateOf(existingProject?.xmlFileName.orEmpty()) }
  var alightMotionUrl by remember(existingProject?.id) { mutableStateOf(existingProject?.alightMotionUrl.orEmpty()) }
  var isFeatured by remember(existingProject?.id) { mutableStateOf(existingProject?.isFeatured ?: false) }
  var isTrending by remember(existingProject?.id) { mutableStateOf(existingProject?.isTrending ?: false) }
  var isPublished by remember(existingProject?.id) { mutableStateOf(existingProject?.isPublished ?: true) }

  // Zero-permission SAF picker for XML files
  val xmlPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      onUploadXml(uri) { url, fileName ->
        xmlFileUrl = url
        xmlFileName = fileName
      }
    }
  }

  // Zero-permission Android Photo Picker for thumbnails
  val thumbPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onUploadThumbnail(uri) { url -> thumbnailUrl = url }
    }
  }

  // Zero-permission Android Photo Picker for preview videos
  val videoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onUploadVideo(uri) { url -> previewVideoUrl = url }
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

    if (uiState.isUploadingMedia) {
      item {
        GlassSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 16) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(
              text = uiState.uploadStatusLabel ?: strings.uploading,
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

    // Media & XML Uploads
    item {
      GlassSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 20) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          EditorField(xmlFileUrl, { xmlFileUrl = it }, strings.fieldXmlUrl, "editor_xml_input")
          OutlinedButton(
            onClick = { xmlPicker.launch(arrayOf("application/xml", "text/xml", "*/*")) },
            enabled = !uiState.isUploadingMedia,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("editor_upload_xml_button"),
          ) {
            Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = BrightCyan)
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.uploadXmlBtn, color = BrightCyan)
          }

          EditorField(thumbnailUrl, { thumbnailUrl = it }, strings.fieldThumbUrl, "editor_thumb_input")
          OutlinedButton(
            onClick = {
              thumbPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            enabled = !uiState.isUploadingMedia,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("editor_upload_thumb_button"),
          ) {
            Icon(Icons.Filled.Image, contentDescription = null, tint = SoftLavender)
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.uploadThumbBtn, color = SoftLavender)
          }

          EditorField(previewVideoUrl, { previewVideoUrl = it }, strings.fieldVideoUrl, "editor_video_input")
          OutlinedButton(
            onClick = {
              videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
            enabled = !uiState.isUploadingMedia,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("editor_upload_video_button"),
          ) {
            Icon(Icons.Filled.VideoFile, contentDescription = null, tint = SoftLavender)
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.uploadVideoBtn, color = SoftLavender)
          }

          EditorField(alightMotionUrl, { alightMotionUrl = it }, strings.fieldAlightUrl, "editor_am_input")
        }
      }
    }

    // Publishing Flags
    item {
      GlassSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 20) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          FlagRow(strings.switchPublished, isPublished) { isPublished = it }
          FlagRow(strings.switchFeatured, isFeatured) { isFeatured = it }
          FlagRow(strings.switchTrending, isTrending) { isTrending = it }
        }
      }
    }

    item {
      GradientActionButton(
        text = if (uiState.isSavingProject) strings.uploading else strings.save,
        icon = Icons.Filled.Save,
        brush = MajedifyGradients.primaryAccent,
        enabled = !uiState.isSavingProject && !uiState.isUploadingMedia && title.isNotBlank(),
        onClick = {
          onSave(
            ProjectDraft(
              id = existingProject?.id,
              title = title,
              description = description,
              categorySlug = categorySlug,
              thumbnailUrl = thumbnailUrl,
              previewVideoUrl = previewVideoUrl,
              xmlFileUrl = xmlFileUrl,
              xmlFileName = xmlFileName,
              alightMotionUrl = alightMotionUrl,
              isFeatured = isFeatured,
              isTrending = isTrending,
              isPublished = isPublished,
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
