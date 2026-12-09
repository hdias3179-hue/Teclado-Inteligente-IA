package com.example.ui.companion

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiProviderMode
import com.example.ai.LocalInferenceBackend
import com.example.ai.LocalLlmCatalog
import com.example.ai.LocalLlmRuntimeState
import com.example.ai.LocalLlmSpec
import com.example.ai.LocalModelFamily
import com.example.ai.ModelDownloadState
import com.example.data.KeyboardSettings
import com.example.ui.i18n.LocalAppStrings

@Composable
fun AiModelsScreen(
  settings: KeyboardSettings,
  runtimeState: LocalLlmRuntimeState,
  onSelectProviderMode: (AiProviderMode) -> Unit,
  onSelectBackend: (LocalInferenceBackend) -> Unit,
  onDownloadModel: (LocalLlmSpec) -> Unit,
  onCancelDownload: (String) -> Unit,
  onActivateModel: (String) -> Unit,
  onDeleteModel: (String) -> Unit,
  onImportModelUri: (Uri) -> Unit,
  onSaveHfToken: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var tokenDraft by remember(settings.hfAccessToken) { mutableStateOf(settings.hfAccessToken) }
  var showToken by remember { mutableStateOf(false) }

  val importFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      onImportModelUri(uri)
    }
  }

  val hasAnyLocalModel = runtimeState.modelStates.values.any { it is ModelDownloadState.Downloaded } ||
    runtimeState.customModel != null

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 640.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Section 1: Active AI Engine Selector (Gemini Cloud vs Local Offline Qwen/Gemma)
      Text(
        text = strings.aiProviderSection,
        style = MaterialTheme.typography.titleLarge,
      )

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ProviderOptionCard(
          title = strings.aiProviderGeminiTitle,
          subtitle = strings.aiProviderGeminiSubtitle,
          icon = Icons.Filled.Cloud,
          selected = settings.aiProviderMode == AiProviderMode.GEMINI_CLOUD,
          testTag = "provider_gemini_cloud",
          onClick = { onSelectProviderMode(AiProviderMode.GEMINI_CLOUD) },
        )

        ProviderOptionCard(
          title = strings.aiProviderOfflineTitle,
          subtitle = strings.aiProviderOfflineSubtitle,
          icon = Icons.Filled.Memory,
          selected = settings.aiProviderMode == AiProviderMode.LOCAL_OFFLINE,
          testTag = "provider_local_offline",
          onClick = { onSelectProviderMode(AiProviderMode.LOCAL_OFFLINE) },
        )
      }

      // Active Engine / Backend Status Card
      if (settings.aiProviderMode == AiProviderMode.LOCAL_OFFLINE) {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (!hasAnyLocalModel) {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = strings.aiNoModelWarning,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.padding(12.dp),
                )
              }
            } else {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (runtimeState.isEngineLoading) {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                  Text(
                    text = strings.aiEngineLoadingBadge,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                  )
                } else if (runtimeState.loadedModelPath != null) {
                  Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = strings.aiEngineReadyBadge,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF10B981),
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }

            if (!runtimeState.lastEngineError.isNullOrBlank()) {
              Text(
                text = runtimeState.lastEngineError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }

            HorizontalDivider()

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = strings.aiBackendLabel,
                style = MaterialTheme.typography.titleSmall,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LocalInferenceBackend.entries.forEach { backend ->
                  FilterChip(
                    selected = settings.localInferenceBackend == backend,
                    onClick = { onSelectBackend(backend) },
                    label = { Text(backend.displayName) },
                    modifier = Modifier.testTag("backend_${backend.storageKey}"),
                  )
                }
              }
            }
          }
        }
      }

      // Section 2: Downloadable Qwen & Gemma Catalog
      Text(
        text = strings.aiOfflineCatalogTitle,
        style = MaterialTheme.typography.titleLarge,
      )

      LocalLlmCatalog.models.forEach { spec ->
        val dlState = runtimeState.modelStates[spec.id] ?: ModelDownloadState.NotDownloaded
        val isActive = settings.activeLocalModelId == spec.id
        ModelCatalogCard(
          spec = spec,
          downloadState = dlState,
          isActive = isActive,
          isOfflineMode = settings.aiProviderMode == AiProviderMode.LOCAL_OFFLINE,
          onDownload = { onDownloadModel(spec) },
          onCancel = { onCancelDownload(spec.id) },
          onActivate = { onActivateModel(spec.id) },
          onDelete = { onDeleteModel(spec.id) },
        )
      }

      // Section 3: Import Local .litertlm File
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.FolderOpen,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.aiImportTitle,
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = strings.aiImportSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          val custom = runtimeState.customModel
          if (custom != null) {
            val isCustomActive = settings.activeLocalModelId == LocalLlmCatalog.CUSTOM_IMPORTED_ID
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = custom.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = formatBytes(custom.sizeBytes),
                    style = MaterialTheme.typography.bodySmall,
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  if (isCustomActive) {
                    Surface(
                      color = MaterialTheme.colorScheme.primary,
                      shape = RoundedCornerShape(8.dp),
                    ) {
                      Text(
                        text = strings.activeBadge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                      )
                    }
                  } else {
                    FilledTonalButton(
                      onClick = { onActivateModel(LocalLlmCatalog.CUSTOM_IMPORTED_ID) },
                      modifier = Modifier.testTag("activate_custom_model"),
                    ) {
                      Text(strings.aiActivateBtn)
                    }
                  }
                  IconButton(
                    onClick = { onDeleteModel(LocalLlmCatalog.CUSTOM_IMPORTED_ID) },
                    modifier = Modifier.testTag("delete_custom_model"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.DeleteOutline,
                      contentDescription = strings.aiDeleteBtn,
                      tint = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              }
            }
          }

          OutlinedButton(
            onClick = { importFileLauncher.launch(arrayOf("*/*")) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("import_local_model_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.FolderOpen,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(strings.aiImportBtn)
          }
        }
      }

      // Section 4: Optional HuggingFace Token for Gemma
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Key,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = strings.aiHfTokenTitle,
              style = MaterialTheme.typography.titleMedium,
            )
          }
          Text(
            text = strings.aiHfTokenSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = tokenDraft,
            onValueChange = { tokenDraft = it },
            placeholder = { Text(strings.aiHfTokenPlaceholder) },
            singleLine = true,
            visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { showToken = !showToken }) {
                Icon(
                  imageVector = if (showToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                  contentDescription = null,
                )
              }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("hf_token_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            FilledTonalButton(
              onClick = { onSaveHfToken(tokenDraft) },
              modifier = Modifier.testTag("save_hf_token_button"),
            ) {
              Text(strings.aiHfTokenSaveBtn)
            }
          }
        }
      }

      Spacer(Modifier.height(12.dp))
    }
  }
}

@Composable
private fun ProviderOptionCard(
  title: String,
  subtitle: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  val shape = RoundedCornerShape(16.dp)
  val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

  Card(
    shape = shape,
    colors = CardDefaults.cardColors(
      containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
      } else {
        MaterialTheme.colorScheme.surface
      }
    ),
    modifier = Modifier
      .fillMaxWidth()
      .clip(shape)
      .border(if (selected) 2.dp else 1.dp, borderColor, shape)
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.size(42.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (selected) {
        Spacer(Modifier.width(8.dp))
        Box(
          modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(15.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun ModelCatalogCard(
  spec: LocalLlmSpec,
  downloadState: ModelDownloadState,
  isActive: Boolean,
  isOfflineMode: Boolean,
  onDownload: () -> Unit,
  onCancel: () -> Unit,
  onActivate: () -> Unit,
  onDelete: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val familyColor = if (spec.family == LocalModelFamily.QWEN) Color(0xFF6366F1) else Color(0xFF0EA5E9)
  val cardShape = RoundedCornerShape(18.dp)

  Card(
    shape = cardShape,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    modifier = Modifier
      .fillMaxWidth()
      .then(
        if (isActive && downloadState is ModelDownloadState.Downloaded) {
          Modifier.border(1.8.dp, MaterialTheme.colorScheme.primary, cardShape)
        } else {
          Modifier
        }
      )
      .testTag("model_card_${spec.id}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            color = familyColor.copy(alpha = 0.15f),
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = spec.family.label,
              color = familyColor,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = spec.parameterBadge,
              style = MaterialTheme.typography.labelMedium,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            )
          }
          if (spec.isRecommended) {
            Surface(
              color = Color(0xFF10B981).copy(alpha = 0.15f),
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = strings.aiRecommendedBadge,
                color = Color(0xFF059669),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              )
            }
          }
        }

        Text(
          text = if (spec.approxSizeMb >= 1000) {
            String.format("%.1f GB", spec.approxSizeMb / 1000f)
          } else {
            "${spec.approxSizeMb} MB"
          },
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.SemiBold,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = spec.displayName,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${spec.minRamGb} GB+ RAM • ${if (spec.requiresLicenseToken) strings.aiTokenRequiredBadge else strings.aiOpenAccessBadge}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontSize = 12.sp,
        )
      }

      when (downloadState) {
        ModelDownloadState.NotDownloaded -> {
          Button(
            onClick = onDownload,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("download_model_${spec.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.Download,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(strings.aiDownloadBtn)
          }
        }

        is ModelDownloadState.Downloading -> {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "${formatBytes(downloadState.bytesRead)} / ${formatBytes(downloadState.totalBytes)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "${(downloadState.progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            LinearProgressIndicator(
              progress = { downloadState.progress },
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
            ) {
              OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.testTag("cancel_model_${spec.id}"),
              ) {
                Text(strings.aiCancelBtn)
              }
            }
          }
        }

        is ModelDownloadState.Downloaded -> {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (isActive && isOfflineMode) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "${strings.activeBadge} (${formatBytes(downloadState.sizeBytes)})",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            } else {
              FilledTonalButton(
                onClick = onActivate,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("activate_model_${spec.id}"),
              ) {
                Text(strings.aiActivateBtn)
              }
            }

            OutlinedButton(
              onClick = onDelete,
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
              modifier = Modifier
                .height(48.dp)
                .testTag("delete_model_${spec.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = strings.aiDeleteBtn,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }

        is ModelDownloadState.Error -> {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = downloadState.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(10.dp),
            )
          }
          Button(
            onClick = onDownload,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("retry_model_${spec.id}"),
          ) {
            Text(strings.aiRetryBtn)
          }
        }
      }
    }
  }
}

private fun formatBytes(bytes: Long): String {
  val mb = bytes / (1024f * 1024f)
  return if (mb >= 1024f) {
    String.format("%.2f GB", mb / 1024f)
  } else {
    String.format("%.0f MB", mb)
  }
}
