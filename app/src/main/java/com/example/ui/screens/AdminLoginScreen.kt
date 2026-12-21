package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassSurface
import com.example.ui.components.GradientActionButton
import com.example.ui.components.SupabaseSetupBanner
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.MajedifyGradients
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MajedifyUiState

@Composable
fun AdminLoginScreen(
  uiState: MajedifyUiState,
  authorizedAdminEmail: String,
  onSignIn: (String, String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = AppStrings.forLanguage(uiState.language)
  var email by remember { mutableStateOf(authorizedAdminEmail) }
  var password by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp)
      .testTag("admin_login_screen"),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_login_back")) {
      Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
    }

    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier
          .size(64.dp)
          .clip(CircleShape)
          .background(MajedifyGradients.primaryAccent),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Security,
          contentDescription = strings.adminTitle,
          tint = Color.White,
          modifier = Modifier.size(32.dp),
        )
      }
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = strings.adminTitle,
        style = MaterialTheme.typography.displaySmall,
        color = TextPrimary,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = strings.adminLoginSubtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
    }

    if (!uiState.isSupabaseConfigured) {
      SupabaseSetupBanner(strings = strings)
    }

    GlassSurface(
      modifier = Modifier.fillMaxWidth(),
      cornerRadius = 22,
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          label = { Text(strings.adminEmailLabel) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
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
            .testTag("admin_email_input"),
        )

        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text(strings.adminPasswordLabel) },
          singleLine = true,
          visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          trailingIcon = {
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
              Icon(
                imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = "Toggle password visibility",
                tint = TextSecondary,
              )
            }
          },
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
            .testTag("admin_password_input"),
        )

        if (!uiState.adminAuthError.isNullOrBlank()) {
          Text(
            text = uiState.adminAuthError,
            style = MaterialTheme.typography.bodySmall,
            color = DangerRed,
          )
        }

        if (uiState.isAdminAuthenticating) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(color = BrightCyan)
          }
        } else {
          GradientActionButton(
            text = strings.signInBtn,
            icon = Icons.Filled.Lock,
            brush = MajedifyGradients.primaryAccent,
            enabled = uiState.isSupabaseConfigured && email.isNotBlank() && password.isNotBlank(),
            onClick = { onSignIn(email, password) },
            modifier = Modifier.testTag("admin_sign_in_button"),
          )
        }

        Text(
          text = strings.authorizedOnlyNote,
          style = MaterialTheme.typography.bodySmall,
          color = TextMuted,
        )
      }
    }
  }
}
