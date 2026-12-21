package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.auth.GoogleSignInButton
import com.example.data.auth.attemptAutoSignIn
import com.example.data.model.AppLanguage
import com.example.ui.components.GlassSurface
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.MajedifyGradients
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AuthScreen(
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  onAuthSuccess: () -> Unit,
) {
  val strings = AppStrings.forLanguage(language)
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var errorText by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = onAuthSuccess,
      onUnauthenticated = {},
      scope = scope,
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MajedifyGradients.background)
      .testTag("auth_screen"),
  ) {
    // Background hero art
    Image(
      painter = painterResource(id = R.drawable.img_hero_preset_hub_1797857434950),
      contentDescription = strings.logoText,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(Color(0xBB05030A), Color(0xEE080414), Color(0xFF05030A)),
          ),
        ),
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        Surface(
          onClick = onToggleLanguage,
          shape = RoundedCornerShape(50),
          color = DeepPlum,
          border = BorderStroke(1.dp, GlassBorderSubtle),
        ) {
          Text(
            text = if (language == AppLanguage.EN) "বাংলা" else "EN",
            style = MaterialTheme.typography.labelLarge,
            color = BrightCyan,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
          )
        }
      }

      Spacer(modifier = Modifier.weight(1f))

      Column(
        modifier = Modifier.widthIn(max = 420.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MajedifyGradients.primaryAccent),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Code,
            contentDescription = strings.logoText,
            tint = Color.White,
            modifier = Modifier.size(38.dp),
          )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
          text = strings.logoText,
          style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
          ),
          color = BrightCyan,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = strings.appBrand,
          style = MaterialTheme.typography.displaySmall,
          color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = strings.heroSubtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = SoftLavender,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(28.dp))

        GlassSurface(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 24,
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            GoogleSignInButton(
              label = if (language == AppLanguage.EN) "Continue with Google" else "Google দিয়ে প্রবেশ করুন",
              onAuthSuccess = onAuthSuccess,
              onAuthError = { msg -> errorText = msg },
            )

            if (!errorText.isNullOrBlank()) {
              Text(
                text = errorText.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = DangerRed,
                textAlign = TextAlign.Center,
              )
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Security,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (language == AppLanguage.EN) {
                  "One-tap sign in. Admin access is locked to majedbhuya@gmail.com."
                } else {
                  "এক-ট্যাপ লগইন। অ্যাডমিন অ্যাক্সেস শুধু majedbhuya@gmail.com-এর জন্য।"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.weight(1.2f))
    }
  }
}
